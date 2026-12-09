package com.codeit.hrbank.repository;

import com.codeit.hrbank.entity.Backup;
import com.codeit.hrbank.entity.type.BackupStatus;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BackupRepository extends JpaRepository<Backup, Long> {

  // 같은 상태의 이력 중 시작 시각이 가장 최근인 한 건을 조회한다.
  // 시작 시각이 같으면 더 큰 ID를 우선해 조회 결과를 일정하게 유지한다.
  Optional<Backup> findFirstByStatusOrderByStartedAtDescIdDesc(BackupStatus status);
}
