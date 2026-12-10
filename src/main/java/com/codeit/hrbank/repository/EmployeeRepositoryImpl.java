package com.codeit.hrbank.repository;

import com.codeit.hrbank.dto.request.EmployeeSearchRequest;
import com.codeit.hrbank.entity.Employee;
import com.codeit.hrbank.entity.QEmployee;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.jpa.impl.JPAQueryFactory;

import org.springframework.util.StringUtils;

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
            // .eq : employeeNumber = request.employeeNumber()
            conditions.and(employee.employeeNumber.eq(request.employeeNumber()));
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

        return queryFactory.selectFrom(employee)
                .where(conditions)
                .fetch();
    }
}
