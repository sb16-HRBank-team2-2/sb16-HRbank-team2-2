package com.codeit.hrbank.scheduler;

import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.service.BackupService;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class BackUpScheduler {

    private static final String SYSTEM_WORKER = "system";

    private final BackupService backupService;

    @Scheduled(cron = "${hrbank.backup.cron:0 0 * * * *}")
    public void runScheduledBackUp() {
        try {
            backupService.runBackup(SYSTEM_WORKER);
        } catch (BusinessException exception) {
            // 중복 실행일 때만 이번 회차를 끝낸다.
            if (exception.getErrorCode() != ErrorCode.BACKUP_ALREADY_IN_PROGRESS) {
                throw exception;
            }
            log.info("이미 실행 중인 백업이 있어 이번 자동 백업 회차를 건너뜁니다.");
        }
    }
}
