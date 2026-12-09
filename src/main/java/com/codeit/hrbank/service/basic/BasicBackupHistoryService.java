package com.codeit.hrbank.service.basic;

import com.codeit.hrbank.entity.Backup;
import com.codeit.hrbank.repository.BackupRepository;
import com.codeit.hrbank.service.BackupHistoryService;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BasicBackupHistoryService implements BackupHistoryService {

    private final BackupRepository backupRepository;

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
}
