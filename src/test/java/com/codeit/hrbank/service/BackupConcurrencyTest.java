package com.codeit.hrbank.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import com.codeit.hrbank.entity.Backup;
import com.codeit.hrbank.entity.type.BackupStatus;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.repository.BackupRepository;
import com.codeit.hrbank.service.basic.BasicBackupService;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BackupConcurrencyTest {

    @ParameterizedTest
    @DisplayName("백업 실행 중 겹친 요청은 BACKUP_ALREADY_IN_PROGRESS로 거부하고 실패 후에는 실행권을 반환한다")
    @CsvSource({"192.0.2.10, system", "system, 192.0.2.10", "192.0.2.10, 192.0.2.11", "system, system"})
    void rejectsOverlappingRunAndReleasesPermitAfterFailure(
            String activeWorker, String overlappingWorker) throws Exception {
        // given
        BackupSkipService skipService = mock(BackupSkipService.class);
        BackupHistoryService historyService = mock(BackupHistoryService.class);
        BackupCsvStorageService csvService = mock(BackupCsvStorageService.class);
        BackupRepository repository = mock(BackupRepository.class);
        BackupService service = new BasicBackupService(
                skipService, historyService, csvService, mock(BackupFailureService.class),
                repository, mock(StoredFileService.class));

        CountDownLatch firstStarted = new CountDownLatch(1);
        CountDownLatch allowFirstToFinish = new CountDownLatch(1);

        // 첫 호출이 변경 여부를 판단하는 동안 두 번째 호출을 겹치게 한다.
        given(skipService.skipIfNotRequired(any(), any()))
                .willAnswer(invocation -> {
                    firstStarted.countDown();
                    if (!allowFirstToFinish.await(5, TimeUnit.SECONDS)) {
                        throw new AssertionError("첫 백업 종료 신호를 받지 못했습니다.");
                    }
                    throw new IllegalStateException("변경 확인 실패");
                })
                .willReturn(Optional.of(10L));

        Instant startedAt = Instant.parse("2026-12-10T01:00:00Z");
        given(repository.findById(10L)).willReturn(Optional.of(
                Backup.createSkipped(overlappingWorker, startedAt, startedAt.plusSeconds(1))));

        // when & then
        try (var executor = Executors.newSingleThreadExecutor()) {
            var first = executor.submit(() -> service.runBackup(activeWorker));
            try {
                assertThat(firstStarted.await(5, TimeUnit.SECONDS)).isTrue();
                assertThatThrownBy(() -> service.runBackup(overlappingWorker))
                        .isInstanceOfSatisfying(
                                BusinessException.class,
                                exception -> assertThat(exception.getErrorCode())
                                        .isEqualTo(ErrorCode.BACKUP_ALREADY_IN_PROGRESS));
                verifyNoInteractions(repository, historyService, csvService);
            } finally {
                allowFirstToFinish.countDown();
            }

            assertThatThrownBy(() -> first.get(5, TimeUnit.SECONDS))
                    .hasCauseInstanceOf(IllegalStateException.class);

            // 첫 호출이 예외로 끝나도 실행권이 반환되어 다음 백업은 진행한다.
            assertThat(service.runBackup(overlappingWorker).status()).isEqualTo(BackupStatus.SKIPPED);
        }
    }
}
