package com.codeit.hrbank.repository;

import com.codeit.hrbank.entity.Backup;
import com.codeit.hrbank.entity.type.BackupStatus;
import java.time.Instant;
import java.util.List;

public interface BackupRepositoryCustom {

    // 전달된 조건을 모두 만족하는 백업 이력을 조회한다.
    List<Backup> searchByCondition(
            String worker, Instant startedAtFrom, Instant startedAtTo, BackupStatus status);
}