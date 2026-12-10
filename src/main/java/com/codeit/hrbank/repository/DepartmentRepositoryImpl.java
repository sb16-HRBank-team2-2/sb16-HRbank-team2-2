package com.codeit.hrbank.repository;

import com.codeit.hrbank.dto.response.DepartmentDto;
import com.codeit.hrbank.entity.QDepartment;
import com.codeit.hrbank.entity.QEmployee;
import com.codeit.hrbank.entity.type.DepartmentSortField;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.ComparableExpression;
import com.querydsl.core.util.StringUtils;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.impl.JPAQueryFactory;

import java.time.LocalDate;
import java.util.List;

import jakarta.persistence.EntityManager;

import static com.codeit.hrbank.entity.QDepartment.department;
import static com.codeit.hrbank.entity.QEmployee.employee;

public class DepartmentRepositoryImpl implements DepartmentRepositoryCustom {

    private final JPAQueryFactory queryFactory;
    private static final QDepartment d = department;
    private static final QEmployee e = employee;

    public DepartmentRepositoryImpl(EntityManager entityManager) {
        this.queryFactory = new JPAQueryFactory(entityManager);
    }

    @Override
    public List<DepartmentDto> searchByCursor(String keyword, DepartmentSortField sortField, boolean ascending, Object cursor, Long idAfter, long limit) {
        return queryFactory
                .select(Projections.constructor(DepartmentDto.class,
                        d.id, d.name, d.description, d.establishedDate,
                        JPAExpressions.select(e.count())
                                .from(e)
                                .where(e.department.eq(d))
                ))
                .from(d)
                .where(keywordContains(keyword), cursorCondition(sortField, ascending, cursor, idAfter))
                .orderBy(ordering(sortField, ascending))
                .limit(limit)
                .fetch();
    }

    private OrderSpecifier<?>[] ordering(DepartmentSortField sortField, boolean ascending) {

        OrderSpecifier<?> primary = switch (sortField) {
            case NAME -> ascending ? d.name.asc() : d.name.desc();
            case ESTABLISHED_DATE -> ascending ? d.establishedDate.asc() : d.establishedDate.desc();
        };

        OrderSpecifier<?> secondary = ascending ? d.id.asc() : d.id.desc();
        return new OrderSpecifier<?>[]{primary, secondary};
    }

    private BooleanExpression keywordContains(String keyword) {
        if (StringUtils.isNullOrEmpty(keyword)) {
            return null;
        }
        return d.name.contains(keyword).or(d.description.contains(keyword));
    }

    private BooleanExpression cursorCondition(DepartmentSortField sortField, boolean ascending,
                                              Object cursor, Long idAfter) {
        if (cursor == null || idAfter == null) {
            return null;
        }

        return switch (sortField) {
            case NAME -> afterCursor(d.name, (String) cursor, idAfter, ascending);
            case ESTABLISHED_DATE -> afterCursor(d.establishedDate, (LocalDate) cursor, idAfter, ascending);
        };
    }

    private <T extends Comparable<?>> BooleanExpression afterCursor(ComparableExpression<T> path,
                                                                    T cursor, Long idAfter,
                                                                    boolean ascending) {
        BooleanExpression beyond = ascending ? path.gt(cursor) : path.lt(cursor);
        BooleanExpression sameValueNextId =
                path.eq(cursor).and(ascending ? d.id.gt(idAfter) : d.id.lt(idAfter));
        return beyond.or(sameValueNextId);
    }

    @Override
    public long countByKeyword(String keyword) {
        Long count = queryFactory.select(d.count())
                .from(d)
                .where(keywordContains(keyword))
                .fetchOne();
        return count == null ? 0L : count;
    }
}
