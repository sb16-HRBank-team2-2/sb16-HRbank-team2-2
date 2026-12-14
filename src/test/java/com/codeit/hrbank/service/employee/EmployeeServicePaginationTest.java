package com.codeit.hrbank.service.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import com.codeit.hrbank.dto.request.EmployeePageRequest;
import com.codeit.hrbank.dto.request.EmployeeSearchRequest;
import com.codeit.hrbank.dto.response.CursorPageResponse;
import com.codeit.hrbank.dto.response.EmployeeDto;
import com.codeit.hrbank.entity.Employee;
import com.codeit.hrbank.entity.type.EmployeeStatus;
import com.codeit.hrbank.mapper.EmployeeMapper;
import com.codeit.hrbank.repository.DepartmentRepository;
import com.codeit.hrbank.repository.EmployeeRepository;
import com.codeit.hrbank.repository.StoredFileRepository;
import com.codeit.hrbank.service.ChangeLogService;
import com.codeit.hrbank.service.basic.BasicEmployeeService;
import com.codeit.hrbank.service.basic.BasicStoredFileService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EmployeeServicePaginationTest {

    private final EmployeeRepository employeeRepository = mock(EmployeeRepository.class);
    private final EmployeeMapper employeeMapper = mock(EmployeeMapper.class);

    private final BasicEmployeeService employeeService = new BasicEmployeeService(
            employeeRepository,
            mock(DepartmentRepository.class),
            mock(BasicStoredFileService.class),
            mock(StoredFileRepository.class),
            employeeMapper,
            mock(ChangeLogService.class)
    );

    @Test
    @DisplayName("추가로 조회한 직원을 제외하고 응답의 마지막 직원으로 커서를 만든다")
    void excludesExtraEmployeeAndBuildsCursorFromLastEmployee() {
        // given
        EmployeeSearchRequest searchRequest = new EmployeeSearchRequest(
                null, null, null, null, null, null, null
        );
        EmployeePageRequest pageRequest =
                new EmployeePageRequest("name", "asc", 2, null, null);

        Employee first = mock(Employee.class);
        Employee second = mock(Employee.class);
        Employee extra = mock(Employee.class);

        LocalDate hireDate = LocalDate.of(2026, 12, 8);
        EmployeeDto firstDto = new EmployeeDto(
                10L, "김민수", "minsu@example.com", "EMP-260001",
                1L, "개발팀", "개발자", hireDate, EmployeeStatus.ACTIVE, null
        );
        EmployeeDto secondDto = new EmployeeDto(
                20L, "박지수", "jisu@example.com", "EMP-260002",
                1L, "개발팀", "개발자", hireDate, EmployeeStatus.ACTIVE, null
        );

        given(employeeRepository.searchPage(searchRequest, pageRequest))
                .willReturn(List.of(first, second, extra));
        given(employeeRepository.countBySearchConditions(searchRequest)).willReturn(3L);
        given(employeeMapper.toDto(first)).willReturn(firstDto);
        given(employeeMapper.toDto(second)).willReturn(secondDto);
        given(second.getName()).willReturn("박지수");
        given(second.getId()).willReturn(20L);

        // when
        CursorPageResponse<EmployeeDto> response = employeeService.search(searchRequest, pageRequest);

        // then
        assertThat(response.content()).containsExactly(firstDto, secondDto);
        assertThat(response.size()).isEqualTo(2);
        assertThat(response.totalElements()).isEqualTo(3L);
        assertThat(response.hasNext()).isTrue();
        assertThat(response.nextCursor()).isEqualTo("박지수");
        assertThat(response.nextIdAfter()).isEqualTo(20L);
    }

    @Test
    @DisplayName("마지막 페이지에서는 다음 커서를 반환하지 않는다")
    void returnsNoNextCursorOnLastPage() {
        // given
        EmployeeSearchRequest searchRequest = new EmployeeSearchRequest(
                null, null, null, null, null, null, null
        );
        EmployeePageRequest pageRequest =
                new EmployeePageRequest("name", "asc", 2, "김민수", 10L);

        Employee last = mock(Employee.class);
        EmployeeDto lastDto = new EmployeeDto(
                20L, "박지수", "jisu@example.com", "EMP-260002",
                1L, "개발팀", "개발자", LocalDate.of(2026, 12, 8),
                EmployeeStatus.ACTIVE, null
        );

        given(employeeRepository.searchPage(searchRequest, pageRequest))
                .willReturn(List.of(last));
        given(employeeRepository.countBySearchConditions(searchRequest)).willReturn(2L);
        given(employeeMapper.toDto(last)).willReturn(lastDto);

        // when
        CursorPageResponse<EmployeeDto> response = employeeService.search(searchRequest, pageRequest);

        // then
        assertThat(response.content()).containsExactly(lastDto);
        assertThat(response.size()).isEqualTo(1);
        assertThat(response.totalElements()).isEqualTo(2L);
        assertThat(response.hasNext()).isFalse();
        assertThat(response.nextCursor()).isNull();
        assertThat(response.nextIdAfter()).isNull();
    }
}