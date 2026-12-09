package com.codeit.hrbank.entity;

import com.codeit.hrbank.entity.type.BackupStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "backup")
public class Backup {

  // PostgreSQL에서 백업 이력 ID를 생성한다.
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 45)
  private String worker;

  // 백업이 시작된 시점을 타임존 해석 없이 기록한다.
  @Column(name = "started_at", nullable = false)
  private Instant startedAt;

  // 진행 중인 백업은 종료 시각이 확정될 때까지 비워 둔다.
  @Column(name = "ended_at")
  private Instant endedAt;

  // Enum 선언 순서가 바뀌어도 저장된 상태 이름은 유지된다.
  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private BackupStatus status;

  // 결과 파일이 없는 이력은 file_id를 비워 두고, 같은 파일은 한 이력에서만 참조한다.
  @OneToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "file_id", unique = true)
  private StoredFile storedFile;

  protected Backup() {}

  // 새 백업은 작업자와 시작 시각을 기록하고 IN_PROGRESS 상태로 시작한다.
  // 종료 시각은 백업이 끝난 뒤에 기록하므로 생성 시에는 비워 둔다.
  private Backup(String worker, Instant startedAt) {
    this.worker = worker;
    this.startedAt = startedAt;
    this.status = BackupStatus.IN_PROGRESS;
  }

  // 호출부에서 새 백업을 시작한다는 의도가 드러나도록 생성 경로에 이름을 붙인다.
  // 시각을 인자로 받으면 테스트에서 고정된 시작 시각을 사용할 수 있다.
  public static Backup createInProgress(String worker, Instant startedAt) {
    return new Backup(worker, startedAt);
  }

  // 다음 백업에서 직원 변경 이력을 확인할 기준 시각을 제공한다.
  public Instant getStartedAt() {
    return startedAt;
  }

  // 백업 작업이 끝나면 이 ID로 같은 이력의 성공 또는 실패 상태를 갱신한다.
  public Long getId() {
    return id;
  }
}
