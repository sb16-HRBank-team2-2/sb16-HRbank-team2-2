package com.codeit.hrbank.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.codeit.hrbank.dto.request.EmployeePageRequest;
import com.codeit.hrbank.dto.request.EmployeeSearchRequest;
import com.codeit.hrbank.entity.Department;
import com.codeit.hrbank.entity.Employee;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=never"
})
class EmployeeRepositoryPaginationTest {

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void 이름이_같은_직원이_페이지_경계에_걸려도_다음_페이지에서_이어진다() {
        LocalDate hireDate = LocalDate.of(2026, 12, 8);
        Department department = entityManager.persist(
                new Department("개발팀", "백엔드 개발", hireDate)
        );

        Long firstId = entityManager.persistAndGetId(new Employee(
                "김민수", "minsu1@example.com", "EMP-260001",
                department, "개발자", hireDate, null
        ), Long.class);

        Long secondId = entityManager.persistAndGetId(new Employee(
                "김민수", "minsu2@example.com", "EMP-260002",
                department, "개발자", hireDate, null
        ), Long.class);

        entityManager.flush();
        entityManager.clear();

        EmployeeSearchRequest searchRequest = new EmployeeSearchRequest(
                null, null, null, null, null, null, null
        );

        // size가 1이면 Repository는 다음 페이지 확인용으로 최대 2건을 가져온다.
        EmployeePageRequest firstPageRequest =
                new EmployeePageRequest("name", "asc", 1, null, null);
        List<Employee> firstRows = employeeRepository.searchPage(searchRequest, firstPageRequest);

        assertThat(firstRows)
                .extracting(Employee::getId)
                .containsExactly(firstId, secondId);

        // 실제 첫 페이지 응답에 담길 첫 번째 직원으로 커서를 만든다.
        Employee lastVisibleEmployee = firstRows.getFirst();
        EmployeePageRequest nextPageRequest = new EmployeePageRequest(
                "name", "asc", 1, lastVisibleEmployee.getName(), lastVisibleEmployee.getId()
        );

        List<Employee> nextRows = employeeRepository.searchPage(searchRequest, nextPageRequest);

        assertThat(nextRows)
                .extracting(Employee::getId)
                .containsExactly(secondId);
    }

    @Test
    void cursor만_전달하면_INVALID_CURSOR_예외가_발생한다() {
        EmployeeSearchRequest searchRequest = new EmployeeSearchRequest(
                null, null, null, null, null, null, null
        );
        EmployeePageRequest pageRequest =
                new EmployeePageRequest("name", "asc", 10, "김민수", null);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> employeeRepository.searchPage(searchRequest, pageRequest)
        );

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INVALID_CURSOR);
    }

    @Test
    void 입사일_cursor가_존재하지_않는_날짜면_INVALID_CURSOR_예외가_발생한다() {
        EmployeeSearchRequest searchRequest = new EmployeeSearchRequest(
                null, null, null, null, null, null, null
        );
        EmployeePageRequest pageRequest =
                new EmployeePageRequest("hireDate", "asc", 10, "2026-02-30", 1L);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> employeeRepository.searchPage(searchRequest, pageRequest)
        );

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INVALID_CURSOR);
    }
}