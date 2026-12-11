package com.codeit.hrbank.service.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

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
    void 추가로_조회한_직원을_제외하고_응답의_마지막_직원으로_커서를_만든다() {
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

        when(employeeRepository.searchPage(searchRequest, pageRequest))
                .thenReturn(List.of(first, second, extra));
        when(employeeRepository.countBySearchConditions(searchRequest)).thenReturn(3L);
        when(employeeMapper.toDto(first)).thenReturn(firstDto);
        when(employeeMapper.toDto(second)).thenReturn(secondDto);
        when(second.getName()).thenReturn("박지수");
        when(second.getId()).thenReturn(20L);

        CursorPageResponse<EmployeeDto> response = employeeService.search(searchRequest, pageRequest);

        assertThat(response.content()).containsExactly(firstDto, secondDto);
        assertThat(response.size()).isEqualTo(2);
        assertThat(response.totalElements()).isEqualTo(3L);
        assertThat(response.hasNext()).isTrue();
        assertThat(response.nextCursor()).isEqualTo("박지수");
        assertThat(response.nextIdAfter()).isEqualTo(20L);
    }

    @Test
    void 마지막_페이지에서는_다음_커서를_반환하지_않는다() {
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

        when(employeeRepository.searchPage(searchRequest, pageRequest))
                .thenReturn(List.of(last));
        when(employeeRepository.countBySearchConditions(searchRequest)).thenReturn(2L);
        when(employeeMapper.toDto(last)).thenReturn(lastDto);

        CursorPageResponse<EmployeeDto> response = employeeService.search(searchRequest, pageRequest);

        assertThat(response.content()).containsExactly(lastDto);
        assertThat(response.size()).isEqualTo(1);
        assertThat(response.totalElements()).isEqualTo(2L);
        assertThat(response.hasNext()).isFalse();
        assertThat(response.nextCursor()).isNull();
        assertThat(response.nextIdAfter()).isNull();
    }
}