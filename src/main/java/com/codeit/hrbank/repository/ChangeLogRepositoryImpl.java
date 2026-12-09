package com.codeit.hrbank.repository;

import static com.codeit.hrbank.entity.QChangeLog.changeLog;

import com.codeit.hrbank.dto.request.ChangeLogSearchRequest;
import com.codeit.hrbank.entity.type.ChangeLogType;
import com.querydsl.core.types.Predicate;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import jakarta.persistence.EntityManager;
import java.time.Instant;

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
