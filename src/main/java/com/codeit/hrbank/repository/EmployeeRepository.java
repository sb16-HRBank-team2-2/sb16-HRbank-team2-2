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
}
