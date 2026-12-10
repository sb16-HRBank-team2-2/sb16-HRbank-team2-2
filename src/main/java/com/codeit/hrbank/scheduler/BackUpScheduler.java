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

    // #49의 구현사항이 .yml 설정 파일 지정이라서 일단 default값 설정으로 빼놓음
    @Scheduled(cron = "${hrbank.backup.cron:0 0 * * * *}")
    public void runScheduledBackUp() {
        backupService.runBackup(SYSTEM_WORKER);
    }
}
