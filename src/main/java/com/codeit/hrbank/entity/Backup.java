package com.codeit.hrbank.entity;

import com.codeit.hrbank.entity.type.BackupStatus;
import com.codeit.hrbank.exception.BackupFailureTransitionException;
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
import lombok.Getter;

import java.time.Instant;
import java.util.Objects;

@Getter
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

  // 백업 이력의 공통 필드를 초기화한다. 결과 파일은 백업 실행 결과가 나온 뒤 연결한다.
  private Backup(String worker, Instant startedAt, Instant endedAt, BackupStatus status) {
    this.worker = worker;
    this.startedAt = startedAt;
    this.endedAt = endedAt;
    this.status = status;
  }

  // 진행 중인 이력은 아직 종료 시각이 없으므로 비워 둔다.
  public static Backup createInProgress(String worker, Instant startedAt) {
    return new Backup(worker, startedAt, null, BackupStatus.IN_PROGRESS);
  }

  // 변경이 없어 건너뛴 백업도 종료된 작업이므로 종료 시각을 기록한다.
  // CSV를 생성하지 않는 상태이므로 결과 파일은 비워 둔다.
  public static Backup createSkipped(String worker, Instant startedAt, Instant endedAt) {
    return new Backup(
        worker, startedAt, Objects.requireNonNull(endedAt, "endedAt"), BackupStatus.SKIPPED);
  }

  // 다음 백업에서 직원 변경 이력을 확인할 기준 시각을 제공한다.
  public Instant getStartedAt() {
    return startedAt;
  }

  // 백업 작업이 끝나면 이 ID로 같은 이력의 성공 또는 실패 상태를 갱신한다.
  public Long getId() {
    return id;
  }

  // 저장이 끝난 CSV와 종료 시각을 기존 진행 이력에 함께 연결한다.
  public void complete(StoredFile csvFile, Instant endedAt) {
    if (status != BackupStatus.IN_PROGRESS) {
      throw new IllegalStateException("진행 중인 백업만 완료할 수 있습니다.");
    }

    Objects.requireNonNull(csvFile, "csvFile");
    Objects.requireNonNull(endedAt, "endedAt");
    if (csvFile.getPurpose() != StoredFile.Purpose.BACKUP_CSV) {
      throw new IllegalArgumentException("백업 결과 파일은 CSV여야 합니다.");
    }

    this.storedFile = csvFile;
    this.endedAt = endedAt;
    this.status = BackupStatus.COMPLETED;
  }

  // 진행 중인 백업만 실패로 전환한다. 로그를 저장하지 못해도 종료 시각은 기록한다.
  public void fail(StoredFile logFile, Instant endedAt) {
    if (status != BackupStatus.IN_PROGRESS) {
      throw new BackupFailureTransitionException();
    }

    Objects.requireNonNull(endedAt, "endedAt");
    if (logFile != null && logFile.getPurpose() != StoredFile.Purpose.BACKUP_LOG) {
      throw new IllegalArgumentException("백업 실패 결과 파일은 로그여야 합니다.");
    }

    this.storedFile = logFile;
    this.endedAt = endedAt;
    this.status = BackupStatus.FAILED;
  }
}
