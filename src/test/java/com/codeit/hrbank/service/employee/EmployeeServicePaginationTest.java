package com.codeit.hrbank.service.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import com.codeit.hrbank.dto.request.EmployeePageRequest;
import com.codeit.hrbank.dto.request.EmployeeSearchRequest;
import com.codeit.hrbank.dto.response.CursorPageResponse;
import com.codeit.hrbank.dto.response.EmployeeDto;
import com.codeit.hrbank.entity.Employee;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EmployeeServicePaginationTest {

    private final EmployeeRepository employeeRepository = mock(EmployeeRepository.class);
    private final EmployeeMapper employeeMapper = mock(EmployeeMapper.class);

    private final BasicEmployeeService employeeService = new BasicEmployeeService(
            employeeRepository,
            mock(DepartmentRepository.class),
            mock(BasicStoredFileService.class),
            mock(StoredFileRepository.class),
            employeeMapper,
            mock(ChangeLogService.class), new com.codeit.hrbank.util.ProfileImageValidator()
    );

    @Test
    @DisplayName("입사일 시작일이 종료일보다 늦으면 DB 조회 없이 날짜 범위 오류를 반환한다")
    void rejectsReversedHireDateRangeBeforeQuery() {
        EmployeeSearchRequest searchRequest = new EmployeeSearchRequest(
                null, null, null, null,
                LocalDate.of(2026, 12, 31), LocalDate.of(2026, 1, 1), null
        );
        EmployeePageRequest pageRequest = new EmployeePageRequest("name", "asc", 10, null, null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> employeeService.search(searchRequest, pageRequest));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INVALID_DATE_RANGE);
        verifyNoInteractions(employeeRepository, employeeMapper);
    }

    @ParameterizedTest
    @CsvSource({
            "2026-01-01, 2026-12-31",
            "2026-12-01, 2026-12-01",
            "2026-12-01,",
            ", 2026-12-01",
            ","
    })
    @DisplayName("정상 범위, 같은 날짜, 한쪽 날짜와 날짜 미지정 검색을 허용한다")
    void acceptsValidHireDateRanges(String from, String to) {
        EmployeeSearchRequest searchRequest = new EmployeeSearchRequest(
                null, null, null, null,
                from == null ? null : LocalDate.parse(from),
                to == null ? null : LocalDate.parse(to), null
        );
        EmployeePageRequest pageRequest = new EmployeePageRequest("name", "asc", 10, null, null);
        given(employeeRepository.searchPage(searchRequest, pageRequest)).willReturn(List.of());
        given(employeeRepository.countBySearchConditions(searchRequest)).willReturn(0L);

        CursorPageResponse<EmployeeDto> response = employeeService.search(searchRequest, pageRequest);

        assertThat(response.content()).isEmpty();
        verify(employeeRepository).searchPage(searchRequest, pageRequest);
        verify(employeeRepository).countBySearchConditions(searchRequest);
    }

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
