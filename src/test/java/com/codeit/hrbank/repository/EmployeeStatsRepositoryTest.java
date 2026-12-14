package com.codeit.hrbank.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.codeit.hrbank.dto.request.EmployeeSearchRequest;
import com.codeit.hrbank.entity.Department;
import com.codeit.hrbank.entity.Employee;
import com.codeit.hrbank.entity.type.EmployeeStatus;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=never"
})
class EmployeeStatsRepositoryTest {

    private static final LocalDate FROM_DATE = LocalDate.of(2026, 12, 1);
    private static final LocalDate TO_DATE = LocalDate.of(2026, 12, 10);

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private TestEntityManager entityManager;

    @BeforeEach
    void setUp() {
        LocalDate establishedDate = LocalDate.of(2026, 1, 1);
        Department development = entityManager.persist(
                new Department("개발팀", null, establishedDate)
        );
        Department operations = entityManager.persist(
                new Department("운영팀", null, establishedDate)
        );

        // 기간의 시작일과 종료일에 입사한 재직 직원
        entityManager.persist(employee(1, development, "백엔드 개발자", FROM_DATE));
        entityManager.persist(employee(2, development, "프론트엔드 개발자", TO_DATE));

        // 검색 기간 밖에 입사한 재직 직원
        entityManager.persist(employee(3, development, "백엔드 개발자", FROM_DATE.minusDays(1)));
        entityManager.persist(employee(4, operations, "백엔드 개발자", TO_DATE.plusDays(1)));

        // 기간 안에 입사했지만 현재 휴직 중인 직원
        Employee onLeave = employee(5, operations, "디자이너", FROM_DATE.plusDays(4));
        onLeave.update(null, null, null, null, null, EmployeeStatus.ON_LEAVE);
        entityManager.persist(onLeave);

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    @DisplayName("직원 수는 입사일 양쪽 경계를 포함하고 상태로 필터링한다")
    void countsByHireDateRangeInclusiveAndStatus() {
        // given
        EmployeeSearchRequest request = new EmployeeSearchRequest(
                null, null, null, null, FROM_DATE, TO_DATE, EmployeeStatus.ACTIVE
        );

        // when
        long count = employeeRepository.countBySearchConditions(request);

        // then
        assertThat(count).isEqualTo(2L);
    }

    @Test
    @DisplayName("재직 직원을 부서별로 집계한다")
    void countsActiveEmployeesByDepartment() {
        // when
        List<EmployeeRepository.DistributionCount> result =
                employeeRepository.countGroupedByDepartment(EmployeeStatus.ACTIVE);

        // then
        assertThat(result)
                .extracting(
                        EmployeeRepository.DistributionCount::getGroupKey,
                        EmployeeRepository.DistributionCount::getCount
                )
                .containsExactly(
                        tuple("개발팀", 3L),
                        tuple("운영팀", 1L)
                );
    }

    @Test
    @DisplayName("재직 직원을 직함별로 집계한다")
    void countsActiveEmployeesByPosition() {
        // when
        List<EmployeeRepository.DistributionCount> result =
                employeeRepository.countGroupedByPosition(EmployeeStatus.ACTIVE);

        // then
        assertThat(result)
                .extracting(
                        EmployeeRepository.DistributionCount::getGroupKey,
                        EmployeeRepository.DistributionCount::getCount
                )
                .containsExactly(
                        tuple("백엔드 개발자", 3L),
                        tuple("프론트엔드 개발자", 1L)
                );
    }

    @Test
    @DisplayName("상태를 지정하지 않으면 휴직 직원도 부서별 집계에 포함한다")
    void countsByDepartmentIncludingOnLeaveWhenStatusIsNull() {
        // when
        List<EmployeeRepository.DistributionCount> result =
                employeeRepository.countGroupedByDepartment(null);

        // then
        assertThat(result)
                .extracting(
                        EmployeeRepository.DistributionCount::getGroupKey,
                        EmployeeRepository.DistributionCount::getCount
                )
                .containsExactly(
                        tuple("개발팀", 3L),
                        tuple("운영팀", 2L)
                );
    }

    private Employee employee(
            int number,
            Department department,
            String position,
            LocalDate hireDate
    ) {
        return new Employee(
                "테스트 직원 " + number,
                "employee" + number + "@example.com",
                "EMP-26000" + number,
                department,
                position,
                hireDate,
                null
        );
    }
}