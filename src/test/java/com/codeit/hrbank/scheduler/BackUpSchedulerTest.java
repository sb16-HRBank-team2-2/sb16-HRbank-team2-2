package com.codeit.hrbank.scheduler;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.service.BackupService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BackUpSchedulerTest {

    private final BackupService backupService = mock(BackupService.class);
    private final BackUpScheduler scheduler = new BackUpScheduler(backupService);

    // 충돌이면 재시도 없이 이번 회차를 종료한다.
    @Test
    @DisplayName("백업이 이미 진행 중이면 예외 없이 이번 스케줄 실행을 건너뛴다")
    void skipsScheduledRunWhenBackupIsAlreadyRunning() {
        // given
        given(backupService.runBackup("system"))
                .willThrow(new BusinessException(ErrorCode.BACKUP_ALREADY_IN_PROGRESS));

        // when & then
        assertThatCode(scheduler::runScheduledBackUp).doesNotThrowAnyException();
        verify(backupService).runBackup("system");
    }

    @Test
    @DisplayName("진행 중 충돌 외의 백업 예외는 그대로 전파한다")
    void propagatesOtherBackupErrors() {
        // given
        var failure = new BusinessException(ErrorCode.BACKUP_FAILED);
        given(backupService.runBackup("system")).willThrow(failure);

        // when & then
        assertThatThrownBy(scheduler::runScheduledBackUp).isSameAs(failure);
    }
}
