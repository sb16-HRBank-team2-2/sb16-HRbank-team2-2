package com.codeit.hrbank.repository;

import com.codeit.hrbank.entity.Employee;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    boolean existsByEmail(String email);

    boolean existsByDepartmentId(Long departmentId);

    long countByDepartmentId(Long departmentId);
}
