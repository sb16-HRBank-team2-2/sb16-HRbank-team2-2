package com.codeit.hrbank.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.codeit.hrbank.dto.request.EmployeePageRequest;
import com.codeit.hrbank.dto.request.EmployeeSearchRequest;
import com.codeit.hrbank.entity.Department;
import com.codeit.hrbank.entity.Employee;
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
class EmployeeNumberPartialMatchTest {

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private TestEntityManager entityManager;

    @BeforeEach
    void setUp() {
        LocalDate hireDate = LocalDate.of(2026, 1, 2);
        Department department = entityManager.persist(
                new Department("개발팀", "백엔드 개발", hireDate));

        entityManager.persist(new Employee(
                "김민수", "minsu@example.com", "EMP-260001", department, "개발자", hireDate, null));
        entityManager.persist(new Employee(
                "이영희", "younghee@example.com", "EMP-260002", department, "개발자", hireDate, null));
        entityManager.persist(new Employee(
                "박철수", "chulsoo@example.com", "EMP-250010", department, "개발자", hireDate, null));

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    @DisplayName("사번 전체를 입력하면 해당 직원만 조회된다")
    void fullEmployeeNumber() {
        // when & then
        assertSearchResult("EMP-260002", "EMP-260002");
    }

    @Test
    @DisplayName("사번 일부만 입력해도 해당 직원이 조회된다")
    void partialEmployeeNumber() {
        // when & then
        assertSearchResult("260002", "EMP-260002");
    }

    @Test
    @DisplayName("사번 접두어로 검색하면 일치하는 직원이 모두 조회된다")
    void prefixEmployeeNumber() {
        // when & then
        assertSearchResult("EMP", "EMP-260001", "EMP-260002", "EMP-250010");
        assertSearchResult("EMP-26", "EMP-260001", "EMP-260002");
    }

    @Test
    @DisplayName("앞뒤 공백이 있어도 사번 일부로 조회된다")
    void trimmedEmployeeNumber() {
        // when & then
        assertSearchResult(" 260002 ", "EMP-260002");
    }

    @Test
    @DisplayName("일치하는 사번이 없으면 목록과 건수 모두 0이다")
    void noMatch() {
        // when & then
        assertSearchResult("999999");
    }

    private void assertSearchResult(String keyword, String... expectedEmployeeNumbers) {
        EmployeeSearchRequest searchRequest = new EmployeeSearchRequest(
                null, keyword, null, null, null, null, null);
        EmployeePageRequest pageRequest = new EmployeePageRequest("employeeNumber", "asc", 10, null, null);

        List<Employee> rows = employeeRepository.searchPage(searchRequest, pageRequest);
        long count = employeeRepository.countBySearchConditions(searchRequest);

        assertThat(rows)
                .extracting(Employee::getEmployeeNumber)
                .containsExactlyInAnyOrder(expectedEmployeeNumbers);
        assertThat(count).isEqualTo(expectedEmployeeNumbers.length);
    }
}
