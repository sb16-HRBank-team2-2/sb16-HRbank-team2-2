package com.codeit.hrbank.repository;

import com.codeit.hrbank.entity.Employee;
import com.codeit.hrbank.entity.type.EmployeeStatus;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

public interface EmployeeRepository
        extends JpaRepository<Employee, Long>, EmployeeRepositoryCustom {

    boolean existsByEmail(String email);

    boolean existsByDepartmentId(Long departmentId);

    // 직원 행에서 연결된 부서를 조회하므로 비어 있는 부서는 백업을 유발하지 않는다.
    boolean existsByDepartment_UpdatedAtGreaterThanEqual(Instant since);

    long countByDepartmentId(Long departmentId);

    // 해당 날짜에 입사했고 아직 퇴사하지 않은 직원 수를 집계한다.
    @Query("""
            SELECT COUNT(employee)
            FROM Employee employee
            WHERE employee.hireDate <= :date
              AND (employee.resignedAt IS NULL OR employee.resignedAt > :date)
            """)
    long countEmployeesOn(@Param("date") LocalDate date);

    // 마지막으로 내보낸 직원 ID 다음부터 조회해 페이지 사이의 중복을 피한다.
    // CSV에 필요한 값만 조회하고 부서명도 같은 쿼리에서 가져온다.
    @Query("""
            select e.id as id, e.employeeNumber as employeeNumber, e.name as name,
                e.email as email, d.name as departmentName, e.position as position,
                e.hireDate as hireDate, e.status as status
            from Employee e
            join e.department d
            where e.id > :lastId
            order by e.id
            """)
    List<EmployeeCsvRow> findCsvRowsAfter(@Param("lastId") long lastId, Pageable pageable);

    // CSV에 필요한 컬럼만 조회해 직원 엔티티 전체를 로딩하지 않는다.
    interface EmployeeCsvRow {

        Long getId();

        String getEmployeeNumber();

        String getName();

        String getEmail();

        String getDepartmentName();

        String getPosition();

        LocalDate getHireDate();

        EmployeeStatus getStatus();
    }

    interface DistributionCount {
        String getGroupKey();

        Long getCount();
    }

    // 부서별로 부서명, 인원 수 집계
    @Query("""
            select d.name as groupKey, count(e) as count
            from Employee e
            join e.department d
            where (:status is null or e.status = :status)
            group by d.name
            order by count(e) desc, d.name asc
            """)
    List<DistributionCount> countGroupedByDepartment(
            @Param("status") EmployeeStatus status
    );

    // 직별로 부서명, 인원 수 집계
    @Query("""
            select e.position as groupKey, count(e) as count
            from Employee e
            where (:status is null or e.status = :status)
            group by e.position
            order by count(e) desc, e.position asc
            """)
    List<DistributionCount> countGroupedByPosition(
            @Param("status") EmployeeStatus status
    );

    // 사원번호 자동 생성
    @Query(
            // nextval : 시퀸스에서 다음 순번을 발급하고 시퀸스 상태를 갱신하는 PostgresSQL() 함수
            value = "SELECT nextval('employee_number_seq')",
            // nativeQuery = true : SQL로 Query 실행 (false : JPQL)
            nativeQuery = true
    )
    Long nextEmployeeNumber();

    // 수정·삭제 시 동시 요청이 서로의 변경을 덮어쓰지 않도록 직원 행을 잠그고 조회한다.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Employee e where e.id = :id")
    Optional<Employee> findByIdForUpdate(@Param("id") Long id);

    // 변경 이력 상세에서 해당 사번 직원의 현재 프로필 이미지 id만 조회한다. 직원이 없거나 프로필이 없으면 빈 값이다.
    @Query("select f.id from Employee e join e.storedFile f where e.employeeNumber = :employeeNumber")
    Optional<Long> findProfileImageIdByEmployeeNumber(@Param("employeeNumber") String employeeNumber);
}
          
