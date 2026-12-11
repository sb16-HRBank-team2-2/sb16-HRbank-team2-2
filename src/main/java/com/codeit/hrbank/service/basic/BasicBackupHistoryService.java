package com.codeit.hrbank.service.basic;

import com.codeit.hrbank.dto.response.BackupDto;
import com.codeit.hrbank.entity.Backup;
import com.codeit.hrbank.entity.StoredFile;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.repository.BackupRepository;
import com.codeit.hrbank.repository.ChangeLogRepository;
import com.codeit.hrbank.repository.DepartmentRepository;
import com.codeit.hrbank.repository.StoredFileRepository;
import com.codeit.hrbank.service.BackupHistoryService;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BasicBackupHistoryService implements BackupHistoryService {

    private static final int CHANGE_UPDATE_BATCH_SIZE = 500;

    private final BackupRepository backupRepository;

    private final StoredFileRepository storedFileRepository;

    private final ChangeLogRepository changeLogRepository;
    private final DepartmentRepository departmentRepository;

    @Override
    @Transactional(readOnly = true)
    public PendingBackupChanges findPendingChanges() {
        return new PendingBackupChanges(
            changeLogRepository.findPendingBackupIds(),
            departmentRepository.findPendingBackupRevisions());
    }

    @Override
    // 파일 작업보다 이력을 먼저 커밋해 다른 요청에서도 IN_PROGRESS를 조회할 수 있게 한다.
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Long createInProgress(String worker, Instant startedAt) {
        Backup backup = Backup.createInProgress(worker, startedAt);
        return backupRepository.save(backup).getId();
    }

    // 생략된 백업은 파일 작업 없이 끝나므로 한 번의 저장으로 종료 상태를 기록한다.
    @Override
    @Transactional
    public Long createSkipped(String worker, Instant startedAt, Instant endedAt) {
        Backup backup = Backup.createSkipped(worker, startedAt, endedAt);
        return backupRepository.save(backup).getId();
    }

    // 백업 행을 잠근 상태에서 확인하고 갱신해 같은 이력의 동시 완료를 직렬화한다.
    @Override
    @Transactional
    public BackupDto completeBackup(Long backupId, Long fileId, Instant endedAt) {
        return completeBackup(
            backupId, fileId, endedAt, new PendingBackupChanges(List.of(), List.of()));
    }

    @Override
    @Transactional
    public BackupDto completeBackup(
            Long backupId, Long fileId, Instant endedAt, PendingBackupChanges changes) {
        Backup backup =
                backupRepository
                        .findByIdForUpdate(backupId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.BACKUP_NOT_FOUND));

        StoredFile csvFile =
                storedFileRepository
                        .findById(fileId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.FILE_NOT_FOUND));

        backup.complete(csvFile, endedAt);

        // CSV를 읽기 전에 확인한 직원 이력과 부서 버전만 함께 완료 처리한다.
        var employeeChangeIds = changes.employeeChangeIds();
        for (int start = 0; start < employeeChangeIds.size(); start += CHANGE_UPDATE_BATCH_SIZE) {
            int end = Math.min(start + CHANGE_UPDATE_BATCH_SIZE, employeeChangeIds.size());
            changeLogRepository.markBackupProcessed(employeeChangeIds.subList(start, end));
        }
        var departmentRevisions = changes.departmentRevisions();
        for (int start = 0; start < departmentRevisions.size(); start += CHANGE_UPDATE_BATCH_SIZE) {
            int end = Math.min(start + CHANGE_UPDATE_BATCH_SIZE, departmentRevisions.size());
            departmentRepository.markBackupProcessed(departmentRevisions.subList(start, end));
        }

        // 트랜잭션이 끝날 때 JPA가 조회한 백업의 변경을 저장한다.
        return new BackupDto(
                backup.getId(),
                backup.getWorker(),
                backup.getStartedAt(),
                backup.getEndedAt(),
                backup.getStatus(),
                csvFile.getId());
    }

    // 기존 백업 작업이 롤백돼도 실패 이력이 남도록 별도 트랜잭션에서 갱신한다.
    // 완료 처리와 같은 행 잠금을 사용해 먼저 확정된 상태를 덮어쓰지 않게 한다.
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public BackupDto failBackup(Long backupId, Long fileId, Instant endedAt) {
        Backup backup =
                backupRepository
                        .findByIdForUpdate(backupId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.BACKUP_NOT_FOUND));

        // 로그 저장에 성공한 경우에만 파일 메타데이터를 조회해 연결한다.
        StoredFile logFile = null;
        if (fileId != null) {
            logFile =
                    storedFileRepository
                            .findById(fileId)
                            .orElseThrow(() -> new BusinessException(ErrorCode.FILE_NOT_FOUND));
        }

        backup.fail(logFile, endedAt);

        return new BackupDto(
                backup.getId(),
                backup.getWorker(),
                backup.getStartedAt(),
                backup.getEndedAt(),
                backup.getStatus(),
                fileId);
    }
}
