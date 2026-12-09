package com.codeit.hrbank.repository;

import com.codeit.hrbank.entity.Employee;
import com.codeit.hrbank.entity.type.EmployeeStatus;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

  boolean existsByEmail(String email);

  boolean existsByDepartmentId(Long departmentId);

  long countByDepartmentId(Long departmentId);

  // 해당 날짜에 입사했고 아직 퇴사하지 않은 직원 수를 집계한다.
  @Query("""
      SELECT COUNT(employee)
      FROM Employee employee
      WHERE employee.hire_date <= :date
        AND (employee.resigned_at IS NULL OR employee.resigned_at > :date)
      """)
  long countEmployeesOn(@Param("date") LocalDate date);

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

  @Query(
          // nextval : 시퀸스에서 다음 순번을 발급하고 시퀸스 상태를 갱신하는 PostgresSQL() 함수
          value = "SELECT nextval('employee_number_seq')",
          // nativeQuery = true : SQL로 Query 실행 (false : JPQL)
          nativeQuery = true
  )
  Long nextEmployeeNumber();
}
