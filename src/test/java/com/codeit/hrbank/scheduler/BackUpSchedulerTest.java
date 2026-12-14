package com.codeit.hrbank.scheduler;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.service.BackupService;
import org.junit.jupiter.api.Test;

class BackUpSchedulerTest {

    private final BackupService backupService = mock(BackupService.class);
    private final BackUpScheduler scheduler = new BackUpScheduler(backupService);

    // 충돌이면 재시도 없이 이번 회차를 종료한다.
    @Test
    void skipsScheduledRunWhenBackupIsAlreadyRunning() {
        given(backupService.runBackup("system"))
                .willThrow(new BusinessException(ErrorCode.BACKUP_ALREADY_IN_PROGRESS));

        assertThatCode(scheduler::runScheduledBackUp).doesNotThrowAnyException();
        verify(backupService).runBackup("system");
    }

    @Test
    void propagatesOtherBackupErrors() {
        var failure = new BusinessException(ErrorCode.BACKUP_FAILED);
        given(backupService.runBackup("system")).willThrow(failure);

        assertThatThrownBy(scheduler::runScheduledBackUp).isSameAs(failure);
    }
}
