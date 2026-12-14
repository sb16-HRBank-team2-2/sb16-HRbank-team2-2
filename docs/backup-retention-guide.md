# 오래된 백업 파일 정리 구현 가이드

매시간 만들어지는 백업 CSV와 실패 로그가 Railway Volume에 계속 쌓이는 문제를 해결하기 위한 구현 가이드다. 2026-12-11 `develop` 기준 코드(`Backup`, `StoredFile`, `BasicStoredFileService`, `BackUpScheduler`)에 맞춰 정리했다.

## 목차

1. [결론 요약](#1-결론-요약)
2. [보관 정책 고르기](#2-보관-정책-고르기)
3. [DB 이력은 남기고 파일만 지운다](#3-db-이력은-남기고-파일만-지운다)
4. [실행 위치와 설정값](#4-실행-위치와-설정값)
5. [트랜잭션과 실패 처리](#5-트랜잭션과-실패-처리)
6. [코드 스케치](#6-코드-스케치)
7. [작성할 테스트](#7-작성할-테스트)
8. [함께 확인할 점](#8-함께-확인할-점)

---

## 1. 결론 요약

- **정책:** 기간 기준으로 지운다. 기본 7일이 지난 백업의 파일을 지우되, **가장 최근 `COMPLETED` 백업의 CSV는 기간과 관계없이 남긴다.**
- **삭제 대상:** 파일(`file_metadata` 행과 디스크 파일)만 지운다. `backup` 이력 행은 남기고 `file_id`만 비운다.
- **실행:** 백업과 별도의 스케줄로 하루 한 번 돈다. 보관 기간과 주기는 환경변수로 바꿀 수 있게 한다.
- **실패 처리:** 백업 한 건씩 따로 커밋한다. 한 건이 실패해도 나머지는 계속 정리한다.

---

## 2. 보관 정책 고르기

| 방식 | 장점 | 단점 |
|---|---|---|
| **기간 기준** (예: 7일 지난 파일 삭제) | "며칠 전까지 복구할 수 있는지"가 분명하다. 설명하기 쉽다 | 백업이 몰리면 개수가 늘어난다 |
| **개수 기준** (예: 최근 168개만 보관) | 디스크 사용량을 예측하기 쉽다 | 변경이 없으면 `SKIPPED`만 쌓여 남은 CSV가 아주 오래된 것일 수 있다. 보관 기간이 들쭉날쭉하다 |

**기간 기준을 권한다.** 우리 백업은 변경이 없으면 `SKIPPED`로 건너뛰기 때문에 CSV 개수가 시간에 비례하지 않는다. 그래서 개수 기준은 "얼마나 과거까지 남는지"가 상황마다 달라진다.

단, 기간만 보면 오랫동안 변경이 없을 때 마지막 성공 CSV까지 지워질 수 있다. 그래서 **가장 최근 `COMPLETED` 백업 한 건은 항상 제외**한다. 이 백업은 백업 필요 여부 판단의 기준이기도 하다 (`BasicBackupRequirementService`).

---

## 3. DB 이력은 남기고 파일만 지운다

`backup.file_id`는 `file_metadata`를 `ON DELETE RESTRICT`로 참조한다. 그래서 파일 메타데이터만 바로 지우면 FK 오류가 난다. 순서는 아래와 같다.

1. 백업 행에서 파일 연결을 끊는다 (`file_id = NULL`). 상태(`COMPLETED`, `FAILED`)와 시각은 그대로 둔다.
2. 같은 트랜잭션에서 `StoredFileService.delete(fileId)`로 파일 메타데이터를 지운다.
3. 커밋된 뒤 디스크 파일이 지워진다. 기존 `BasicStoredFileService.delete`가 이미 `afterCommit`에서 디스크 파일을 지우므로 그대로 쓰면 된다.

Hibernate는 한 트랜잭션 안에서 UPDATE를 DELETE보다 먼저 실행한다. 그래서 1번(UPDATE)과 2번(DELETE)을 한 트랜잭션에 넣어도 FK 순서가 맞는다.

**이력 행을 지우지 않는 이유:** 백업 목록 화면에서 "언제 누가 백업했는지"는 계속 보여야 한다. 행을 지우면 이력 자체가 사라지고 커서 페이지네이션의 `totalElements`도 바뀐다. `SKIPPED` 행처럼 파일이 없는 이력은 용량이 작아서 정리할 필요가 크지 않다.

---

## 4. 실행 위치와 설정값

정리는 백업과 다른 일이므로 스케줄을 따로 둔다. `BackUpScheduler`에 메서드를 하나 더 두거나, `BackupCleanupScheduler`를 새로 만든다.

`application.yml`에 추가할 설정:

```yaml
hrbank:
  backup:
    cron: "${HRBANK_BACKUP_CRON:0 0 * * * *}"
    retention:
      days: ${HRBANK_BACKUP_RETENTION_DAYS:7}
      cron: "${HRBANK_BACKUP_CLEANUP_CRON:0 30 3 * * *}"
```

| 환경변수 | 기본값 | 설명 |
|---|---|---|
| `HRBANK_BACKUP_RETENTION_DAYS` | `7` | 이 기간이 지난 백업의 파일을 지운다 |
| `HRBANK_BACKUP_CLEANUP_CRON` | `0 30 3 * * *` | 매일 03:30에 정리. 정각 백업과 겹치지 않게 30분에 둔다 |

정리 대상은 이미 끝난 오래된 백업뿐이라 진행 중인 백업과 충돌하지 않는다. 그래서 백업 실행권(`Semaphore`)은 쓰지 않아도 된다. 서버가 UTC로 돌면 03:30은 한국 시간 12:30이다. `TZ=Asia/Seoul`을 넣었다면 한국 시간 기준이다.

---

## 5. 트랜잭션과 실패 처리

- **한 건씩 커밋:** 대상 ID 목록을 먼저 조회하고, 백업 한 건마다 새 트랜잭션(`REQUIRES_NEW`)으로 정리한다. 백업 실행 코드가 단계마다 따로 커밋하는 방식(ADR-010)과 같다.
- **실패는 로그만:** 한 건이 실패하면 `log.warn`을 남기고 다음 건으로 넘어간다. 실패한 건은 다음 날 다시 대상이 된다.
- **디스크 삭제 실패:** DB는 이미 커밋된 뒤라 메타데이터는 지워지고 디스크에 파일만 남을 수 있다. 기존 `afterCommit` 처리가 로그를 남기므로 그대로 둔다.
- **한 번에 너무 많이 지우지 않기:** 처음 배포할 때 쌓인 파일이 많을 수 있으니, 대상 조회에 `Pageable`로 한 번에 500건 정도만 가져온다.

---

## 6. 코드 스케치

아래는 방향을 보여 주는 스케치다. 이름과 패키지는 팀 컨벤션에 맞춰 바꾼다.

**Backup 엔티티에 파일 연결 해제 메서드 추가**

```java
// 보관 기간이 지난 결과 파일만 떼어 내고 이력은 그대로 남긴다.
public void detachFile() {
  if (status == BackupStatus.IN_PROGRESS) {
    throw new IllegalStateException("진행 중인 백업의 파일은 정리할 수 없습니다.");
  }
  this.storedFile = null;
}
```

**BackupRepository에 대상 조회 추가**

```java
@Query("""
    select b.id from Backup b
    where b.storedFile is not null
      and b.startedAt < :cutoff
      and b.status <> com.codeit.hrbank.entity.type.BackupStatus.IN_PROGRESS
      and (:keepId is null or b.id <> :keepId)
    order by b.id asc
    """)
List<Long> findExpiredFileBackupIds(
    @Param("cutoff") Instant cutoff, @Param("keepId") Long keepId, Pageable pageable);
```

**정리 서비스**

```java
@Service
@RequiredArgsConstructor
public class BasicBackupCleanupService implements BackupCleanupService {

  private static final int BATCH_SIZE = 500;

  private final BackupRepository backupRepository;
  private final BackupFileExpireService backupFileExpireService; // 한 건 정리 (REQUIRES_NEW)

  @Override
  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  public int cleanUp(Instant cutoff) {
    Long keepId = backupRepository
        .findFirstByStatusOrderByStartedAtDescIdDesc(BackupStatus.COMPLETED)
        .map(Backup::getId)
        .orElse(null);

    List<Long> ids = backupRepository.findExpiredFileBackupIds(
        cutoff, keepId, PageRequest.of(0, BATCH_SIZE));

    int cleaned = 0;
    for (Long id : ids) {
      try {
        backupFileExpireService.expire(id);
        cleaned++;
      } catch (RuntimeException exception) {
        log.warn("백업 파일 정리 실패. backupId={}", id, exception);
      }
    }
    return cleaned;
  }
}
```

**한 건 정리 (별도 빈이어야 `REQUIRES_NEW`가 적용된다)**

```java
@Transactional(propagation = Propagation.REQUIRES_NEW)
public void expire(Long backupId) {
  Backup backup = backupRepository.findByIdForUpdate(backupId)
      .orElseThrow(() -> new BusinessException(ErrorCode.BACKUP_NOT_FOUND));
  StoredFile file = backup.getStoredFile();
  if (file == null) {
    return; // 다른 실행에서 이미 정리됨
  }
  backup.detachFile();
  storedFileService.delete(file.getId()); // 커밋 후 디스크 파일 삭제
}
```

**스케줄러**

```java
@Scheduled(cron = "${hrbank.backup.retention.cron:0 30 3 * * *}")
public void cleanUpExpiredBackupFiles() {
  Instant cutoff = Instant.now().minus(retentionDays, ChronoUnit.DAYS);
  int cleaned = backupCleanupService.cleanUp(cutoff);
  log.info("보관 기간이 지난 백업 파일 {}건을 정리했습니다.", cleaned);
}
```

`cutoff`를 스케줄러에서 계산해 넘기면, 서비스 테스트에서 현재 시각에 기대지 않고 원하는 기준 시각을 줄 수 있다.

---

## 7. 작성할 테스트

| 대상 | 확인할 것 |
|---|---|
| `Backup.detachFile` | `COMPLETED`·`FAILED`는 파일이 `null`이 되고 상태는 그대로다. `IN_PROGRESS`는 예외 |
| `BackupRepository.findExpiredFileBackupIds` (`@DataJpaTest` + H2) | 기준 시각 이전 + 파일 있음만 조회된다. `keepId`, `IN_PROGRESS`, 파일 없는 행은 빠진다 |
| `BasicBackupCleanupService` (Mockito) | 최근 `COMPLETED` ID를 `keepId`로 넘긴다. 한 건이 예외를 던져도 다음 건을 계속 처리하고, 성공 건수를 반환한다 |
| 한 건 정리 서비스 (Mockito) | 파일 연결을 끊은 뒤 `storedFileService.delete`를 호출한다. 이미 파일이 없으면 아무것도 하지 않는다 |

---

## 8. 함께 확인할 점

- **프론트엔드 표시:** 정리된 `COMPLETED` 이력은 `fileId`가 `null`이 된다. 백업 목록에서 다운로드 버튼이 어떻게 보이는지 확인해야 한다. API 명세상 `fileId`는 비어 있을 수 있는 값이다.
- **보관 기간 결정:** 7일은 예시다. 복구에 필요한 기간과 Volume 용량을 보고 팀에서 정한다. 단, 1일 이상이어야 한다. 0일이면 정리 도중에 완료된 최신 백업의 CSV까지 지울 수 있다.
- **#157(백업 커밋 경합) 이후에 작업:** 백업 필요 여부 판단 로직이 PR #186에서 바뀌는 중이다. 정리 기능은 "최근 `COMPLETED` 백업"을 기준으로 쓰므로, 그 PR이 머지된 뒤 기준이 같은지 확인한다.
