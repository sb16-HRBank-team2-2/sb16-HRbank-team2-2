package com.codeit.hrbank.service.basic;

import com.codeit.hrbank.dto.response.BackupDto;
import com.codeit.hrbank.entity.StoredFile;
import com.codeit.hrbank.exception.BackupFailureTransitionException;
import com.codeit.hrbank.service.BackupFailureService;
import com.codeit.hrbank.service.BackupHistoryService;
import com.codeit.hrbank.service.StoredFileService;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class BasicBackupFailureService implements BackupFailureService {

    private final StoredFileService storedFileService;
    private final BackupHistoryService backupHistoryService;

    // 호출자 트랜잭션을 잠시 중단해 파일 메타데이터 저장이 그 트랜잭션에 묶이지 않게 한다.
    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public BackupDto recordFailure(Long backupId, Instant endedAt, Exception cause) {
        log.error("직원 백업 실패. backupId={}", backupId, cause);

        Long logFileId = saveFailureLog(backupId, endedAt, cause);
        try {
            return backupHistoryService.failBackup(backupId, logFileId, endedAt);
        } catch (BackupFailureTransitionException rejection) {
            // 상태 전이가 거부된 경우에만 이번에 생성한 로그를 삭제한다.
            if (logFileId != null) {
                deleteUnlinkedLog(logFileId, rejection);
            }
            throw rejection;
        }
    }

    // 삭제 오류를 함께 남겨도 호출자가 받는 상태 전이 예외는 유지한다.
    private void deleteUnlinkedLog(Long logFileId, BackupFailureTransitionException rejection) {
        try {
            storedFileService.delete(logFileId);
        } catch (RuntimeException cleanupFailure) {
            rejection.addSuppressed(cleanupFailure);
            log.warn("연결되지 않은 백업 실패 로그 삭제 실패. fileId={}", logFileId, cleanupFailure);
        }
    }

    // 다운로드용 로그에는 백업 식별 정보와 예외 종류를 기록한다.
    // 예외 메시지와 스택 트레이스는 서버 로그에서 확인한다.
    private Long saveFailureLog(Long backupId, Instant endedAt, Exception cause) {
        String content =
                """
                백업 ID: %s
                종료 시각: %s
                오류 유형: %s
                """
                        .formatted(backupId, endedAt, cause.getClass().getSimpleName());
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);

        try {
            return storedFileService.save(
                    "backup-" + backupId + "-failure.log",
                    "text/plain",
                    bytes.length,
                    StoredFile.Purpose.BACKUP_LOG,
                    new ByteArrayInputStream(bytes));
        } catch (IOException | RuntimeException logFailure) {
            // 로그 저장 오류가 발생해도 파일 ID 없이 실패 상태를 기록한다.
            log.warn("백업 실패 로그 저장 실패. backupId={}", backupId, logFailure);
            return null;
        }
    }
}
