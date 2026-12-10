package com.codeit.hrbank.repository;

import static com.codeit.hrbank.entity.QChangeLog.changeLog;

import com.codeit.hrbank.dto.request.ChangeLogSearchRequest;
import com.codeit.hrbank.dto.request.ChangeLogSearchRequest.SortField;
import com.codeit.hrbank.entity.ChangeLog;
import com.codeit.hrbank.entity.type.ChangeLogType;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.querydsl.core.types.Expression;
import com.querydsl.core.types.Order;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.Predicate;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.ComparableExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;

import org.springframework.util.StringUtils;

public class ChangeLogRepositoryImpl implements ChangeLogRepositoryCustom {

    private final JPAQueryFactory queryFactory;

    // @DataJpaTest 등 QuerydslConfig가 없는 환경에서도 동작하도록 EntityManager로 직접 생성한다.
    public ChangeLogRepositoryImpl(EntityManager entityManager) {
        this.queryFactory = new JPAQueryFactory(entityManager);
    }

    @Override
    public long countByCondition(ChangeLogSearchRequest condition) {
        Long count = queryFactory
                .select(changeLog.count())
                .from(changeLog)
                .where(searchConditions(condition))
                .fetchOne();
        return count == null ? 0L : count;
    }

    @Override
    public List<ChangeLog> searchByCursor(ChangeLogSearchRequest condition) {
        SortField sortField = condition.resolveSortField();
        boolean ascending = condition.isAscending();

        return queryFactory
                .selectFrom(changeLog)
                .where(searchConditions(condition))
                .where(cursorCondition(condition, sortField, ascending))
                .orderBy(orderSpecifiers(sortField, ascending))
                .limit(condition.size() + 1L)
                .fetch();
    }

    /**
     * 값이 있는 검색 조건만 만든다. QueryDSL의 where는 null 조건을 무시하고 나머지를 AND로 묶는다.
     */
    Predicate[] searchConditions(ChangeLogSearchRequest condition) {
        return new Predicate[] {
                employeeNumberContains(condition.employeeNumber()),
                typeEq(condition.type()),
                memoContains(condition.memo()),
                ipAddressContains(condition.ipAddress()),
                atGoe(condition.atFrom()),
                atLoe(condition.atTo())
        };
    }

    /**
     * 이전 페이지의 마지막 항목(정렬 필드 값 = cursor, id = idAfter) 다음부터 조회하는 조건.
     * 정렬 필드 값이 같은 항목이 페이지 경계에서 빠지거나 겹치지 않도록 id를 보조 키로 함께 비교한다.
     * - cursor + idAfter: 그대로 사용한다.
     * - idAfter만: 해당 이력의 정렬 필드 값을 조회해 cursor로 사용한다.
     * - cursor만: 동률 이력이 누락될 수 있으므로 거부한다.
     */
    private BooleanExpression cursorCondition(ChangeLogSearchRequest condition,
                                              SortField sortField, boolean ascending) {
        Long idAfter = condition.idAfter();
        boolean hasCursor = condition.hasCursor();

        if (!hasCursor && idAfter == null) {
            return null;
        }
        if (idAfter == null) {
            throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE,
                    "cursor는 idAfter와 함께 전달해야 합니다.");
        }

        String cursor = condition.cursor();
        return switch (sortField) {
            case AT -> afterCursor(changeLog.at,
                    hasCursor ? parseInstantCursor(cursor) : sortValueOf(changeLog.at, idAfter),
                    idAfter, ascending);
            case IP_ADDRESS -> afterCursor(changeLog.ipAddress,
                    hasCursor ? cursor : sortValueOf(changeLog.ipAddress, idAfter),
                    idAfter, ascending);
        };
    }

    private <T extends Comparable<?>> BooleanExpression afterCursor(
            ComparableExpression<T> path, T cursorValue, long idAfter, boolean ascending) {
        BooleanExpression beyond = ascending ? path.gt(cursorValue) : path.lt(cursorValue);
        BooleanExpression sameValueNextId = path.eq(cursorValue)
                .and(ascending ? changeLog.id.gt(idAfter) : changeLog.id.lt(idAfter));
        return beyond.or(sameValueNextId);
    }

    /** idAfter에 해당하는 이력의 정렬 필드 값을 조회한다. 이력이 없으면 잘못된 커서로 본다. */
    private <T> T sortValueOf(Expression<T> path, Long id) {
        T value = queryFactory
                .select(path)
                .from(changeLog)
                .where(changeLog.id.eq(id))
                .fetchOne();
        if (value == null) {
            throw new BusinessException(ErrorCode.INVALID_CURSOR, "idAfter: " + id);
        }
        return value;
    }

    private Instant parseInstantCursor(String cursor) {
        try {
            return Instant.parse(cursor);
        } catch (DateTimeParseException e) {
            throw new BusinessException(ErrorCode.INVALID_CURSOR, "cursor: " + cursor);
        }
    }

    private OrderSpecifier<?>[] orderSpecifiers(SortField sortField, boolean ascending) {
        Order order = ascending ? Order.ASC : Order.DESC;
        OrderSpecifier<?> primary = switch (sortField) {
            case AT -> new OrderSpecifier<>(order, changeLog.at);
            case IP_ADDRESS -> new OrderSpecifier<>(order, changeLog.ipAddress);
        };
        return new OrderSpecifier<?>[] {primary, new OrderSpecifier<>(order, changeLog.id)};
    }

    private BooleanExpression employeeNumberContains(String employeeNumber) {
        return StringUtils.hasText(employeeNumber)
                ? changeLog.employeeNumber.contains(employeeNumber.trim()) : null;
    }

    private BooleanExpression typeEq(ChangeLogType type) {
        return type != null ? changeLog.type.eq(type) : null;
    }

    private BooleanExpression memoContains(String memo) {
        return StringUtils.hasText(memo) ? changeLog.memo.contains(memo.trim()) : null;
    }

    private BooleanExpression ipAddressContains(String ipAddress) {
        return StringUtils.hasText(ipAddress)
                ? changeLog.ipAddress.contains(ipAddress.trim()) : null;
    }

    private BooleanExpression atGoe(Instant atFrom) {
        return atFrom != null ? changeLog.at.goe(atFrom) : null;
    }

    private BooleanExpression atLoe(Instant atTo) {
        return atTo != null ? changeLog.at.loe(atTo) : null;
    }
}
