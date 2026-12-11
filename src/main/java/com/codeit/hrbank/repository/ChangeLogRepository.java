package com.codeit.hrbank.repository;

import com.codeit.hrbank.entity.ChangeLog;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChangeLogRepository extends JpaRepository<ChangeLog, Long>,
        ChangeLogRepositoryCustom {

    // 백업 시작 시각과 같은 변경도 포함해 이전 CSV에 빠졌을 수 있는 변경을 감지한다.
    boolean existsByAtGreaterThanEqual(Instant at);

    // 대시보드의 최근 변경 건수: 기간(양 끝 포함) 안의 이력 수를 센다.
    long countByAtBetween(Instant from, Instant to);
}
