package com.codeit.hrbank.repository;

import com.codeit.hrbank.entity.Backup;
import com.codeit.hrbank.entity.type.BackupStatus;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// 기존 JPA 조회와 QueryDSL 검색을 같은 저장소에서 사용할 수 있게 연결한다.
public interface BackupRepository extends JpaRepository<Backup, Long>, BackupRepositoryCustom {

  // 같은 상태의 이력 중 시작 시각이 가장 최근인 한 건을 조회한다.
  // 시작 시각이 같으면 더 큰 ID를 우선해 조회 결과를 일정하게 유지한다.
  Optional<Backup> findFirstByStatusOrderByStartedAtDescIdDesc(BackupStatus status);

  // 상태 확인부터 결과 저장까지 같은 백업 행을 잠가 완료 요청이 서로 덮어쓰지 않게 한다.
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select backup from Backup backup where backup.id = :id")
  Optional<Backup> findByIdForUpdate(@Param("id") Long id);

}
