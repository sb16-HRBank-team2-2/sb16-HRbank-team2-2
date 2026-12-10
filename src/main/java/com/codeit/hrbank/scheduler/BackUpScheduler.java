package com.codeit.hrbank.scheduler;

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
        backupService.runBackup(SYSTEM_WORKER);
    }
}
