package com.codeit.hrbank.repository;

import com.codeit.hrbank.dto.request.EmployeePageRequest;
import com.codeit.hrbank.dto.request.EmployeeSearchRequest;
import com.codeit.hrbank.entity.Employee;
import com.codeit.hrbank.entity.QEmployee;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.ComparableExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;

import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import jakarta.persistence.EntityManager;

public class EmployeeRepositoryImpl implements EmployeeRepositoryCustom {

    private final JPAQueryFactory queryFactory;

    public EmployeeRepositoryImpl(EntityManager entityManager) {
        this.queryFactory = new JPAQueryFactory(entityManager);
    }

    @Override
    public List<Employee> search(EmployeeSearchRequest request) {
        QEmployee employee = QEmployee.employee;

        return queryFactory.selectFrom(employee)
                .where(conditions(request))
                .fetch();
    }

    @Override
    public List<Employee> searchPage(
            EmployeeSearchRequest searchRequest, // 검색 조건
            EmployeePageRequest pageRequest  // 정렬, 커서, 페이지 크기
    ) {
        QEmployee employee = QEmployee.employee;
        boolean ascending = "asc".equals(pageRequest.sortDirection());

        // 사용자가 선택한 필드(sortBy)의 정렬 규칙 만들기
        // OrderSpecifier : 정렬할 대상(필드나 표현식)과 정렬 방향을 담는 클래스
        OrderSpecifier<?> sort = switch (pageRequest.sortField()) {
            case "name" ->
                    ascending ? employee.name.asc() : employee.name.desc();
            case "employeeNumber" ->
                    ascending ? employee.employeeNumber.asc() : employee.employeeNumber.desc();
            case "hireDate" ->
                    ascending ? employee.hireDate.asc() : employee.hireDate.desc();
            default -> throw new IllegalArgumentException("지원하지 않는 정렬 기준입니다.");
        };

        // 위에서 정렬값이 같은 직원들은 ID로 다시 순서 정하기
        OrderSpecifier<Long> idSort = ascending ? employee.id.asc() : employee.id.desc();

        BooleanBuilder where = conditions(searchRequest); // 검색 시 조건
        String cursor = pageRequest.cursor(); // 이전 페이지 마지막 직원의 정렬값
        Long idAfter = pageRequest.idAfter(); // 이전 페이지 마지막 직원의 ID

        boolean hasCursor = StringUtils.hasText(cursor); // null, 공백 = false
        boolean hasIdAfter = idAfter != null; // ID가 들어왔으면 true

        if (hasCursor != hasIdAfter) { // 정렬값이나 ID 둘 중 하나라도 없으면 안됨
            throw new BusinessException(ErrorCode.INVALID_CURSOR,
                    "cursor와 idAfter는 함께 전달해야 합니다.");
        }

        if (hasCursor) {
            BooleanExpression idAfterCondition = ascending
                    ? employee.id.gt(idAfter) // 오름차순
                    : employee.id.lt(idAfter); // 내림차순

            // 실제 정렬에 사용한 필드를 기준으로 커서 조건 생성
            BooleanExpression cursorCondition = switch (pageRequest.sortField()) {
                case "name" ->
                        afterCursor(employee.name, cursor, ascending, idAfterCondition);
                case "employeeNumber" ->
                        afterCursor(employee.employeeNumber, cursor, ascending, idAfterCondition);
                case "hireDate" ->
                        afterCursor(employee.hireDate, parseHireDateCursor(cursor),
                                ascending, idAfterCondition);
                default -> throw new IllegalArgumentException("지원하지 않는 정렬 기준입니다.");
            };

            where.and(cursorCondition); // 검색 조건도 맞고 커서 뒤에 있는 직원만 조회
        }

        return queryFactory.selectFrom(employee)
                .join(employee.department).fetchJoin() // N+1 문제 해결을 위한 join
                .where(where) // 검색 조건과 커서 조건 적용
                .orderBy(sort, idSort) // 선택한 필드가 1순위, Id가 2순위 정렬
                .limit(pageRequest.size() + 1L) // 다음 페이지 확인영 +1건 조회
                .fetch();
    }

    @Override
    public long countBySearchConditions(EmployeeSearchRequest request) {
        QEmployee employee = QEmployee.employee;

        Long count = queryFactory.select(employee.id.count())
                .from(employee)
                .where(conditions(request))
                .fetchOne();

        return count == null ? 0L : count;
    }

    private BooleanBuilder conditions (EmployeeSearchRequest request) {

        QEmployee employee = QEmployee.employee;
        // BooleanBuilder : WHERE 절에 조건을 하나씩 모으는 객체
        BooleanBuilder conditions = new BooleanBuilder();

        // StringUtils.hasText : 공백 이외의 글자가 있으면 true
        if (StringUtils.hasText(request.nameOrEmail())) {
            String keyword = request.nameOrEmail();
            // containsIgnoreCase : 공백, 대소문자, 단어위치 상관없이 "keyword"가 존재한다면 true
            conditions.and(
                    employee.name.containsIgnoreCase(keyword)
                            .or(employee.email.containsIgnoreCase(keyword))
            );
        }

        if (StringUtils.hasText(request.employeeNumber())) {
            // .contains : employeeNumber LIKE %값% (부분 일치, 수정 이력 사번 검색과 동일)
            conditions.and(employee.employeeNumber.contains(request.employeeNumber().trim()));
        }

        if (StringUtils.hasText(request.departmentName())) {
            conditions.and(employee.department.name.containsIgnoreCase(request.departmentName()));
        }

        if (StringUtils.hasText(request.position())) {
            conditions.and(employee.position.containsIgnoreCase(request.position()));
        }

        if (request.hireDateFrom() != null) {
            // .goe : greater or equal
            conditions.and(employee.hireDate.goe(request.hireDateFrom()));
        }

        if (request.hireDateTo() != null) {
            // .loe : less or equal
            conditions.and(employee.hireDate.loe(request.hireDateTo()));
        }

        if (request.status() != null) {
            conditions.and(employee.status.eq(request.status()));
        }

        return conditions;
    }

    // Comparable<T> : 순서 비교를 위한 인터페이스
    // BooleanExpression : DB의 각 행이 조건을 만족하는지 판단하는 식
    private <T extends Comparable<?>> BooleanExpression afterCursor(
            ComparableExpression<T> field, // 비교할 직원 필드, ex) employee.name
            T cursorValue, // 이전 페이지 마지막 직원의 해당 필드 값
            boolean ascending, // 정렬 기준(오름, 내림)
            BooleanExpression idAfterCondition // 정렬값이 같을 때 ID 조건
    ) {
        BooleanExpression afterValue = ascending
                ? field.gt(cursorValue)     // field보다 큰값
                : field.lt(cursorValue);    // field보다 작은값

        // 정렬값이 뒤에 있는 행을 고름 (정렬값, ID 정렬기준)
        return afterValue.or(field.eq(cursorValue).and(idAfterCondition));
    }

    // 입사일 String -> LocalDate 변환
    private LocalDate parseHireDateCursor(String cursor) {
        try {
            return LocalDate.parse(cursor);
        } catch (DateTimeParseException e) {
            throw new BusinessException(ErrorCode.INVALID_CURSOR,
                    "입사일 cursor는 yyyy-MM-dd 형식이어야 합니다.");
        }
    }
}
