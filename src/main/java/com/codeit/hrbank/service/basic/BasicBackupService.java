package com.codeit.hrbank.service.basic;

import com.codeit.hrbank.dto.response.BackupDto;
import com.codeit.hrbank.entity.Backup;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.repository.BackupRepository;
import com.codeit.hrbank.service.BackupCsvStorageService;
import com.codeit.hrbank.service.BackupFailureService;
import com.codeit.hrbank.service.BackupHistoryService;
import com.codeit.hrbank.service.BackupService;
import com.codeit.hrbank.service.BackupSkipService;
import com.codeit.hrbank.service.StoredFileService;
import java.io.IOException;
import java.time.Instant;
import java.util.concurrent.Semaphore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class BasicBackupService implements BackupService {

  // 수동 요청과 스케줄러가 같은 서비스에서 하나의 실행권을 공유한다.
  private final Semaphore backupPermit = new Semaphore(1);

  private final BackupSkipService backupSkipService;
  private final BackupHistoryService backupHistoryService;
  private final BackupCsvStorageService backupCsvStorageService;
  private final BackupFailureService backupFailureService;
  private final BackupRepository backupRepository;
  private final StoredFileService storedFileService;

  // 전체 흐름에 트랜잭션을 유지하지 않아 이력과 파일 저장이 각 서비스에서 커밋된다.
  @Override
  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  public BackupDto runBackup(String worker) {
    if (!backupPermit.tryAcquire()) {
      throw new BusinessException(ErrorCode.BACKUP_ALREADY_IN_PROGRESS);
    }
    try {
      return executeBackup(worker);
    } finally {
      // 최종 이력 처리까지 실행권을 유지하고, 예외가 발생해도 반환한다.
      backupPermit.release();
    }
  }

  private BackupDto executeBackup(String worker) {
    Instant startedAt = Instant.now();
    var skippedId = backupSkipService.skipIfNotRequired(worker, startedAt);
    if (skippedId.isPresent()) {
      return readSkippedHistory(skippedId.get());
    }

    // 진행 이력을 먼저 커밋해 CSV 처리 중에도 다른 요청에서 조회할 수 있게 한다.
    Long backupId = backupHistoryService.createInProgress(worker, startedAt);
    Long csvFileId = null;
    try {
      var employeeChangeIds = backupHistoryService.findPendingEmployeeChangeIds();
      csvFileId = backupCsvStorageService.saveEmployeeCsv("backup-" + backupId + ".csv");
      return backupHistoryService.completeBackup(
          backupId, csvFileId, Instant.now(), employeeChangeIds);
    } catch (IOException | RuntimeException failure) {
      Instant endedAt = Instant.now();
      if (csvFileId != null) {
        deleteUnlinkedCsv(csvFileId, failure);
      }
      return backupFailureService.recordFailure(backupId, endedAt, failure);
    }
  }

  // 생략 응답에는 서비스가 실제 저장한 종료 시각을 사용한다.
  private BackupDto readSkippedHistory(Long backupId) {
    Backup backup =
        backupRepository
            .findById(backupId)
            .orElseThrow(() -> new BusinessException(ErrorCode.BACKUP_NOT_FOUND));
    return new BackupDto(
        backup.getId(), backup.getWorker(), backup.getStartedAt(), backup.getEndedAt(),
        backup.getStatus(), null);
  }

  // 공통 삭제는 메타데이터 삭제를 먼저 커밋한다. 연결된 CSV는 FK가 보호한다.
  private void deleteUnlinkedCsv(Long fileId, Exception failure) {
    try {
      storedFileService.delete(fileId);
    } catch (RuntimeException cleanupFailure) {
      failure.addSuppressed(cleanupFailure);
      log.warn("백업 CSV 정리 실패. fileId={}", fileId, cleanupFailure);
    }
  }
}
