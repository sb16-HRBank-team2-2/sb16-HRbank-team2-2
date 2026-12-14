package com.codeit.hrbank.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.codeit.hrbank.dto.request.EmployeeSearchRequest;
import com.codeit.hrbank.entity.Department;
import com.codeit.hrbank.entity.Employee;
import com.codeit.hrbank.entity.type.EmployeeStatus;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.test.util.ReflectionTestUtils;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=never"
})
class EmployeeRepositorySearchTest {

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    @DisplayName("재직 상태로 검색하면 재직 직원만 조회된다")
    void searchesOnlyActiveEmployeesByStatus() {
        // given
        // 재직 직원과 퇴사 직원을 DB에 준비한다.
        LocalDate hireDate = LocalDate.of(2026, 12, 8);
        Department department = entityManager.persist(
                new Department("개발팀", "백엔드 개발", hireDate)
        );

        // Employee의 기본 상태는 ACTIVE다.
        Employee active = new Employee(
                "홍길동", "active@example.com", "EMP-260001",
                department, "개발자", hireDate, null
        );
        Employee resigned = new Employee(
                "김하늘", "resigned@example.com", "EMP-260002",
                department, "개발자", hireDate, null
        );
        ReflectionTestUtils.setField(resigned, "status", EmployeeStatus.RESIGNED);

        entityManager.persist(active);
        entityManager.persist(resigned);
        entityManager.flush();
        entityManager.clear();

        // when
        // 검색 조건 일곱 개 중 상태만 지정한다.
        EmployeeSearchRequest request = new EmployeeSearchRequest(
                null, null, null, null, null, null, EmployeeStatus.ACTIVE
        );

        List<Employee> result = employeeRepository.search(request);

        // then
        // 조회 결과에 재직 직원의 사번만 있는지 확인한다.
        assertThat(result)
                .extracting(Employee::getEmployeeNumber)
                .containsExactly("EMP-260001");
    }

    @Test
    @DisplayName("이름이나 이메일이 일치하는 재직 직원만 조회된다")
    void searchesActiveEmployeesMatchingNameOrEmail() {
        // given
        LocalDate hireDate = LocalDate.of(2026, 12, 8);
        Department department = entityManager.persist(
                new Department("개발팀", null, hireDate)
        );

        // 이름이 일치하는 재직자
        persistEmployee(department, "Dev Kim", "kim@example.com", "EMP-260001", hireDate);
        // 이메일이 일치하는 재직자
        persistEmployee(department, "이하늘", "dev.lee@example.com", "EMP-260002", hireDate);
        // 이름이 일치하지만 퇴사한 직원
        Employee resigned = persistEmployee(
                department, "DEV Park", "park@example.com", "EMP-260003", hireDate
        );
        ReflectionTestUtils.setField(resigned, "status", EmployeeStatus.RESIGNED);
        // 재직 중이지만 이름과 이메일이 모두 일치하지 않는 직원
        persistEmployee(department, "최민수", "choi@example.com", "EMP-260004", hireDate);

        entityManager.flush();
        entityManager.clear();

        EmployeeSearchRequest request = new EmployeeSearchRequest(
                "dev", null, null, null, null, null, EmployeeStatus.ACTIVE
        );

        // when & then
        assertThat(employeeRepository.search(request))
                .extracting(Employee::getEmployeeNumber)
                .containsExactlyInAnyOrder("EMP-260001", "EMP-260002");
    }

    @Test
    @DisplayName("검색 조건이 없으면 모든 직원을 조회한다")
    void searchesAllEmployeesWithoutConditions() {
        // given
        LocalDate hireDate = LocalDate.of(2026, 12, 8);
        Department department = entityManager.persist(
                new Department("개발팀", null, hireDate)
        );

        persistEmployee(department, "홍길동", "hong@example.com", "EMP-260001", hireDate);
        Employee resigned = persistEmployee(
                department, "김하늘", "kim@example.com", "EMP-260002", hireDate
        );
        ReflectionTestUtils.setField(resigned, "status", EmployeeStatus.RESIGNED);

        entityManager.flush();
        entityManager.clear();

        EmployeeSearchRequest request = new EmployeeSearchRequest(
                null, null, null, null, null, null, null
        );

        // when & then
        assertThat(employeeRepository.search(request))
                .extracting(Employee::getEmployeeNumber)
                .containsExactlyInAnyOrder("EMP-260001", "EMP-260002");
    }

    @Test
    @DisplayName("입사일 범위로 검색하면 시작일과 종료일이 포함된다")
    void searchesByHireDateRangeInclusive() {
        // given
        LocalDate from = LocalDate.of(2026, 12, 1);
        LocalDate to = LocalDate.of(2026, 12, 31);
        Department department = entityManager.persist(
                new Department("개발팀", null, from)
        );

        persistEmployee(department, "시작일 입사자", "from@example.com", "EMP-260001", from);
        persistEmployee(department, "종료일 입사자", "to@example.com", "EMP-260002", to);
        persistEmployee(department, "범위 이전", "before@example.com", "EMP-260003", from.minusDays(1));
        persistEmployee(department, "범위 이후", "after@example.com", "EMP-260004", to.plusDays(1));

        entityManager.flush();
        entityManager.clear();

        EmployeeSearchRequest request = new EmployeeSearchRequest(
                null, null, null, null, from, to, null
        );

        // when & then
        assertThat(employeeRepository.search(request))
                .extracting(Employee::getEmployeeNumber)
                .containsExactlyInAnyOrder("EMP-260001", "EMP-260002");
    }

    private Employee persistEmployee(
            Department department, String name, String email, String employeeNumber, LocalDate hireDate
    ) {
        return entityManager.persist(new Employee(
                name, email, employeeNumber, department, "개발자", hireDate, null
        ));
    }
}