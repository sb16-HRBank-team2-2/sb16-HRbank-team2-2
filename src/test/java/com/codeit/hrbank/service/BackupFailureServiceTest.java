package com.codeit.hrbank.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codeit.hrbank.dto.response.BackupDto;
import com.codeit.hrbank.entity.StoredFile;
import com.codeit.hrbank.entity.type.BackupStatus;
import com.codeit.hrbank.exception.BackupFailureTransitionException;
import com.codeit.hrbank.service.basic.BasicBackupFailureService;
import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BackupFailureServiceTest {

    private static final Long BACKUP_ID = 10L;
    private static final Long LOG_FILE_ID = 30L;
    private static final Instant STARTED_AT = Instant.parse("2026-12-09T03:00:00Z");
    private static final Instant ENDED_AT = STARTED_AT.plusSeconds(5);

    @Mock private StoredFileService storedFileService;
    @Mock private BackupHistoryService backupHistoryService;
    @InjectMocks private BasicBackupFailureService backupFailureService;

    // 파일 저장 서비스가 반환한 ID가 실패 이력과 응답까지 전달되는지 확인한다.
    @Test
    @DisplayName("실패 로그를 저장하면 반환된 파일 ID를 실패 이력에 전달한다")
    void passesSavedLogIdToHistory() throws IOException {
        when(storedFileService.save(
                eq("backup-10-failure.log"),
                eq("text/plain"),
                anyLong(),
                eq(StoredFile.Purpose.BACKUP_LOG),
                any(InputStream.class)))
                .thenReturn(LOG_FILE_ID);

        BackupDto expected =
                new BackupDto(BACKUP_ID, "system", STARTED_AT, ENDED_AT, BackupStatus.FAILED, LOG_FILE_ID);
        when(backupHistoryService.failBackup(BACKUP_ID, LOG_FILE_ID, ENDED_AT)).thenReturn(expected);

        BackupDto result =
                backupFailureService.recordFailure(BACKUP_ID, ENDED_AT, new IOException("CSV 생성 실패"));

        verify(backupHistoryService).failBackup(BACKUP_ID, LOG_FILE_ID, ENDED_AT);
        verify(storedFileService, never()).delete(any());
        assertThat(result).isEqualTo(expected);
    }

    // 로그 쓰기 오류가 발생해도 원래 백업의 실패 상태와 종료 시각을 기록하도록 요청한다.
    @Test
    @DisplayName("실패 로그 저장에 실패하면 파일 ID 없이 실패 이력을 요청한다")
    void passesNullFileIdWhenLogStorageFails() throws IOException {
        when(storedFileService.save(
                eq("backup-10-failure.log"),
                eq("text/plain"),
                anyLong(),
                eq(StoredFile.Purpose.BACKUP_LOG),
                any(InputStream.class)))
                .thenThrow(new IOException("로그 저장 실패"));

        BackupDto expected =
                new BackupDto(BACKUP_ID, "system", STARTED_AT, ENDED_AT, BackupStatus.FAILED, null);
        when(backupHistoryService.failBackup(BACKUP_ID, null, ENDED_AT)).thenReturn(expected);

        BackupDto result =
                backupFailureService.recordFailure(BACKUP_ID, ENDED_AT, new IOException("CSV 생성 실패"));

        verify(backupHistoryService).failBackup(BACKUP_ID, null, ENDED_AT);
        assertThat(result).isEqualTo(expected);
    }

    // 전이가 거부돼 이력에 연결되지 않은 새 로그는 삭제한다.
    @Test
    void deletesNewLogWhenFailureTransitionIsRejected() throws IOException {
        stubSavedLog();
        var rejection = new BackupFailureTransitionException();
        when(backupHistoryService.failBackup(BACKUP_ID, LOG_FILE_ID, ENDED_AT)).thenThrow(rejection);

        assertThat(recordFailureError()).isSameAs(rejection);
        verify(storedFileService).delete(LOG_FILE_ID);
    }

    // 삭제도 실패하면 정리 예외를 보존하면서 원래 전이 거부를 전달한다.
    @Test
    void preservesTransitionRejectionWhenLogDeletionFails() throws IOException {
        stubSavedLog();
        var rejection = new BackupFailureTransitionException();
        var cleanupFailure = new IllegalStateException("로그 삭제 실패");
        when(backupHistoryService.failBackup(BACKUP_ID, LOG_FILE_ID, ENDED_AT)).thenThrow(rejection);
        doThrow(cleanupFailure).when(storedFileService).delete(LOG_FILE_ID);

        Throwable thrown = recordFailureError();

        assertThat(thrown).isSameAs(rejection);
        assertThat(thrown.getSuppressed()).containsExactly(cleanupFailure);
    }

    // 갱신 결과를 확정할 수 없는 오류에서는 파일을 보존한다.
    @Test
    void keepsLogWhenHistoryUpdateOutcomeIsUnknown() throws IOException {
        stubSavedLog();
        var updateFailure = new IllegalStateException("이력 갱신 결과 확인 실패");
        when(backupHistoryService.failBackup(BACKUP_ID, LOG_FILE_ID, ENDED_AT))
                .thenThrow(updateFailure);

        assertThat(recordFailureError()).isSameAs(updateFailure);
        verify(storedFileService, never()).delete(any());
    }

    private void stubSavedLog() throws IOException {
        when(storedFileService.save(
                eq("backup-10-failure.log"),
                eq("text/plain"),
                anyLong(),
                eq(StoredFile.Purpose.BACKUP_LOG),
                any(InputStream.class)))
                .thenReturn(LOG_FILE_ID);
    }

    private Throwable recordFailureError() {
        return catchThrowable(() ->
                backupFailureService.recordFailure(BACKUP_ID, ENDED_AT, new IOException("CSV 생성 실패")));
    }
}
