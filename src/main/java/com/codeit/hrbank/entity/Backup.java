package com.codeit.hrbank.entity.entity;

import com.codeit.hrbank.entity.type.BackupStatus;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "backup")
public class Backup {
  @Id
  // Long과 IDENTITY는 ERD의 BIGINT 자동 생성 ID에 맞춘 것입니다.
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 45)
  private String worker;

  // `Instant`는 PostgreSQL의 TIMESTAMPTZ에 대응시키기 위해
  // 제안한 Java 타입입니다. 백업 시작·종료는 특정 시점을 기록하므로
  // 타임존 해석이 필요한 LocalDateTime보다 의도가 분명합니다.
  @Column(name = "started_at", nullable = false)
  private Instant startedAt;

  // `endedAt`은 IN_PROGRESS일 때 비어 있으므로
  // nullable = false를 붙이지 않습니다.
  // 종료 상태에서 시각을 필수로 만드는 규칙은
  // 상태를 바꾸는 메서드를 작성할 때 반영합니다.
  @Column(name = "ended_at")
  private Instant endedAt;

  // `EnumType.STRING`으로 IN_PROGRESS 같은 상태 이름을 저장합니다.
  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private BackupStatus status;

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
}
