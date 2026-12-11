package com.codeit.hrbank.repository;

import com.codeit.hrbank.entity.ChangeLog;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ChangeLogRepository extends JpaRepository<ChangeLog, Long>,
        ChangeLogRepositoryCustom {

    boolean existsByBackupProcessedFalse();

    @Query("select log.id from ChangeLog log where log.backupProcessed = false")
    List<Long> findPendingBackupIds();

    @Modifying
    @Query("update ChangeLog log set log.backupProcessed = true where log.id in :ids")
    void markBackupProcessed(@Param("ids") List<Long> ids);

    // 대시보드의 최근 변경 건수: 기간(양 끝 포함) 안의 이력 수를 센다.
    long countByAtBetween(Instant from, Instant to);
}
