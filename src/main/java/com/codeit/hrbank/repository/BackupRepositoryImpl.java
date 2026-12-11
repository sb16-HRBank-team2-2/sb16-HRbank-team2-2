package com.codeit.hrbank.repository;

import static com.codeit.hrbank.entity.QBackup.backup;

import com.codeit.hrbank.dto.response.CursorPageResponse;
import com.codeit.hrbank.entity.Backup;
import com.codeit.hrbank.entity.type.BackupStatus;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.ComparableExpression;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.Predicate;
import com.querydsl.jpa.impl.JPAQueryFactory;
import jakarta.persistence.EntityManager;
import java.time.format.DateTimeParseException;
import java.time.Instant;
import java.util.List;
import org.springframework.util.StringUtils;

public class BackupRepositoryImpl implements BackupRepositoryCustom {

  private static final String NULL_ENDED_AT_CURSOR = "null";

  private final JPAQueryFactory queryFactory;

  // 변경 이력 저장소와 같은 방식으로 생성해 JPA 슬라이스 테스트에서도 사용할 수 있게 한다.
  public BackupRepositoryImpl(EntityManager entityManager) {
    this.queryFactory = new JPAQueryFactory(entityManager);
  }

  @Override
  public List<Backup> searchByCondition(
      String worker,
      Instant startedAtFrom,
      Instant startedAtTo,
      BackupStatus status,
      SortField sortField,
      SortDirection sortDirection) {
    // 검색 조건을 AND로 묶고, 정렬을 적용한 뒤 조회한다.
    return queryFactory
        .selectFrom(backup)
        .where(searchConditions(worker, startedAtFrom, startedAtTo, status))
        .orderBy(orderSpecifiers(sortField, sortDirection))
        .fetch();
  }

  // 정렬값이 같아도 결과 순서가 일정하도록 ID를 보조 정렬 키로 사용한다.
  // 종료 시각이 없는 진행 중 이력은 정렬 방향에 관계없이 마지막에 배치한다.
  private OrderSpecifier<?>[] orderSpecifiers(SortField sortField, SortDirection sortDirection) {
    boolean ascending = sortDirection == SortDirection.ASC;

    OrderSpecifier<?> primary =
        switch (sortField) {
          case STARTED_AT -> ascending ? backup.startedAt.asc() : backup.startedAt.desc();
          case ENDED_AT -> (ascending ? backup.endedAt.asc() : backup.endedAt.desc()).nullsLast();
          case STATUS -> ascending ? backup.status.stringValue().asc() : backup.status.stringValue().desc();
        };

    return new OrderSpecifier<?>[] {primary, ascending ? backup.id.asc() : backup.id.desc()};
  }

  @Override
  public CursorPageResponse<Backup> searchByCursor(
      String worker,
      Instant startedAtFrom,
      Instant startedAtTo,
      BackupStatus status,
      SortField sortField,
      SortDirection sortDirection,
      String cursor,
      Long idAfter,
      int size) {
    if (size < 1) {
      throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE, "size는 1 이상이어야 합니다.");
    }

    Predicate[] filters = searchConditions(worker, startedAtFrom, startedAtTo, status);
    BooleanExpression after = cursorCondition(sortField, sortDirection, cursor, idAfter);

    // 한 건을 더 조회하면 다음 페이지가 있는지 확인할 수 있다.
    List<Backup> rows =
        queryFactory
            .selectFrom(backup)
            .where(filters)
            .where(after)
            .orderBy(orderSpecifiers(sortField, sortDirection))
            .limit(size + 1L)
            .fetch();

    boolean hasNext = rows.size() > size;
    List<Backup> content = hasNext ? List.copyOf(rows.subList(0, size)) : rows;
    Backup last = hasNext ? content.getLast() : null;

    // 전체 건수는 검색 조건으로만 계산해 페이지를 넘겨도 같은 기준을 유지한다.
    Long count = queryFactory.select(backup.count()).from(backup).where(filters).fetchOne();

    return new CursorPageResponse<>(
        content,
        last == null ? null : cursorValue(sortField, last),
        last == null ? null : last.getId(),
        content.size(),
        count == null ? 0L : count,
        hasNext);
  }

  // 목록 조회와 전체 건수 계산이 동일한 검색 조건을 사용한다.
  private Predicate[] searchConditions(
      String worker, Instant startedAtFrom, Instant startedAtTo, BackupStatus status) {
    return new Predicate[] {
      StringUtils.hasText(worker) ? backup.worker.contains(worker.trim()) : null,
      startedAtFrom != null ? backup.startedAt.goe(startedAtFrom) : null,
      startedAtTo != null ? backup.startedAt.loe(startedAtTo) : null,
      status != null ? backup.status.eq(status) : null
    };
  }

  // idAfter만 전달된 경우 이전 행에서 정렬값을 읽어 커서를 복원한다.
  private BooleanExpression cursorCondition(
      SortField sortField, SortDirection sortDirection, String cursor, Long idAfter) {
    if (idAfter == null) {
      if (cursor != null) {
        throw new BusinessException(ErrorCode.INVALID_CURSOR, "cursor에는 idAfter가 필요합니다.");
      }
      return null;
    }
    if (idAfter <= 0) {
      throw new BusinessException(ErrorCode.INVALID_CURSOR, "idAfter는 1 이상이어야 합니다.");
    }

    if (cursor == null) {
      Backup previous = queryFactory.selectFrom(backup).where(backup.id.eq(idAfter)).fetchOne();
      if (previous == null) {
        throw new BusinessException(ErrorCode.INVALID_CURSOR, "idAfter에 해당하는 이력이 없습니다.");
      }
      cursor = cursorValue(sortField, previous);
    }

    boolean ascending = sortDirection == SortDirection.ASC;
    BooleanExpression nextId = ascending ? backup.id.gt(idAfter) : backup.id.lt(idAfter);

    return switch (sortField) {
      case STARTED_AT -> afterValue(backup.startedAt, parseInstant(cursor), nextId, ascending);
      case ENDED_AT -> {
        // null이 마지막이므로 일반 시각 구간 뒤에 null 구간을 포함한다.
        // 이미 null 구간에 들어왔다면 같은 구간에서 ID로만 다음 행을 찾는다.
        if (NULL_ENDED_AT_CURSOR.equals(cursor)) {
          yield backup.endedAt.isNull().and(nextId);
        }
        yield afterValue(backup.endedAt, parseInstant(cursor), nextId, ascending)
            .or(backup.endedAt.isNull());
      }
      case STATUS -> afterValue(backup.status.stringValue(), parseStatus(cursor), nextId, ascending);
    };
  }

  // 정렬값이 앞쪽이면 제외하고, 값이 같으면 ID로 페이지 경계를 결정한다.
  private <T extends Comparable<?>> BooleanExpression afterValue(
      ComparableExpression<T> path, T value, BooleanExpression nextId, boolean ascending) {
    BooleanExpression nextValue = ascending ? path.gt(value) : path.lt(value);
    return nextValue.or(path.eq(value).and(nextId));
  }

  // 응답의 커서와 idAfter로 복원한 커서가 같은 형식을 사용한다.
  private String cursorValue(SortField sortField, Backup row) {
    return switch (sortField) {
      case STARTED_AT -> row.getStartedAt().toString();
      case ENDED_AT ->
          row.getEndedAt() == null ? NULL_ENDED_AT_CURSOR : row.getEndedAt().toString();
      case STATUS -> row.getStatus().name();
    };
  }

  private Instant parseInstant(String value) {
    try {
      return Instant.parse(value);
    } catch (DateTimeParseException exception) {
      throw new BusinessException(ErrorCode.INVALID_CURSOR, "유효하지 않은 시간 커서입니다.");
    }
  }

  private String parseStatus(String value) {
    try {
      return BackupStatus.valueOf(value).name();
    } catch (IllegalArgumentException exception) {
      throw new BusinessException(ErrorCode.INVALID_CURSOR, "유효하지 않은 상태 커서입니다.");
    }
  }
}
