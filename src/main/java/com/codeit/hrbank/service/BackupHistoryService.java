package com.codeit.hrbank.service;

import com.codeit.hrbank.dto.response.BackupDto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface BackupHistoryService {

    // 진행 중 이력을 먼저 저장하고 이후 결과 갱신에 사용할 ID를 반환한다.
    Long createInProgress(String worker, Instant startedAt);

    // 변경이 없어 건너뛴 백업도 이력에 남기고, 저장된 이력의 ID를 반환한다.
    Long createSkipped(String worker, Instant startedAt, Instant endedAt);

    // CSV 저장 후 받은 파일 ID로 기존 백업 이력을 완료 처리한다.
    BackupDto completeBackup(Long backupId, Long fileId, Instant endedAt);

    record PendingBackupChanges(List<Long> employeeChangeIds, List<UUID> departmentRevisions) {}

    PendingBackupChanges findPendingChanges();

    BackupDto completeBackup(
        Long backupId, Long fileId, Instant endedAt, PendingBackupChanges changes);

    // 실패 로그를 저장하지 못한 경우에도 fileId를 null로 전달해 실패 이력을 남긴다.
    BackupDto failBackup(Long backupId, Long fileId, Instant endedAt);
}
