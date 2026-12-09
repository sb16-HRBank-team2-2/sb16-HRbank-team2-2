package com.codeit.hrbank.repository;

import com.codeit.hrbank.entity.Employee;

import com.codeit.hrbank.entity.type.EmployeeStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    
    boolean existsByEmail(String email);

    boolean existsByDepartmentId(Long departmentId);

    long countByDepartmentId(Long departmentId);

    // 이 아래에 기존 CSV 조회 쿼리와 EmployeeCsvRow 인터페이스를 유지한다.

    // 마지막으로 내보낸 직원 ID 다음부터 조회해 페이지 사이의 중복을 피한다.
    // CSV에 필요한 값만 조회하고 부서명도 같은 쿼리에서 가져온다.
    @Query("""
            select e.id as id, e.employee_number as employeeNumber, e.name as name,
                   e.email as email, d.name as departmentName, e.position as position,
                   e.hire_date as hireDate, e.status as status
            from Employee e
            join e.department d
            where e.id > :lastId
            order by e.id
            """)
    List<EmployeeCsvRow> findCsvRowsAfter(@Param("lastId") long lastId, Pageable pageable);

    // 사번은 CSV에서 문자열로 출력하므로 현재 UUID 타입에 출력 코드가 의존하지 않는다.
    interface EmployeeCsvRow {

        Long getId();

        Object getEmployeeNumber();

        String getName();

        String getEmail();

        String getDepartmentName();

        String getPosition();

        LocalDate getHireDate();

        EmployeeStatus getStatus();
    }

}
