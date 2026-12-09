package com.codeit.hrbank.repository;

import com.codeit.hrbank.entity.Employee;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    boolean existsByEmail(String email);

    boolean existsByDepartmentId(Long departmentId);

    long countByDepartmentId(Long departmentId);

    @Query("""
    SELECT COUNT(employee)
    FROM Employee employee
    WHERE employee.hire_date <= :date
      AND (employee.resigned_at IS NULL OR employee.resigned_at > :date)
    """)
    long countEmployeesOn(@Param("date") LocalDate date);
    // 기간별 직원 수 집계 기능입니다

    @Query(
            // nextval : 시퀸스에서 다음 순번을 발급하고 시퀸스 상태를 갱신하는 PostgresSQL() 함수
            value = "SELECT nextval('employee_number_seq')",
            // nativeQuery = true : SQL로 Query 실행 (false : JPQL)
            nativeQuery = true
    )
    Long nextEmployeeNumber();
}
