package com.codeit.hrbank.controller.employee;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codeit.hrbank.controller.EmployeeController;
import com.codeit.hrbank.dto.request.EmployeePageRequest;
import com.codeit.hrbank.dto.request.EmployeeSearchRequest;
import com.codeit.hrbank.dto.response.CursorPageResponse;
import com.codeit.hrbank.dto.response.EmployeeDto;
import com.codeit.hrbank.entity.type.EmployeeStatus;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.exception.GlobalExceptionHandler;
import com.codeit.hrbank.service.EmployeeService;
import com.codeit.hrbank.service.basic.BasicEmployeeService;
import com.codeit.hrbank.repository.EmployeeRepository;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class EmployeeListControllerTest {

    private static final String URL = "/api/employees";

    private EmployeeService employeeService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        employeeService = mock(EmployeeService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new EmployeeController(employeeService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .defaultResponseCharacterEncoding(StandardCharsets.UTF_8)
                .build();
    }

    @Test
    @DisplayName("직원 목록을 조회하면 기본 페이지 옵션을 적용하고 200으로 응답한다")
    void searchWithDefaultPageOptions() throws Exception {
        // given
        EmployeeSearchRequest searchRequest = new EmployeeSearchRequest(
                null, null, null, null, null, null, EmployeeStatus.ACTIVE
        );
        EmployeePageRequest pageRequest =
                new EmployeePageRequest("name", "asc", 10, null, null);

        EmployeeDto employee = new EmployeeDto(
                10L, "김민수", "minsu@example.com", "EMP-260001",
                1L, "개발팀", "개발자", LocalDate.of(2026, 12, 8),
                EmployeeStatus.ACTIVE, null
        );

        given(employeeService.search(searchRequest, pageRequest))
                .willReturn(new CursorPageResponse<>(
                        List.of(employee), null, null, 1, 1L, false
                ));

        // when & then
        mockMvc.perform(get(URL).param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(10))
                .andExpect(jsonPath("$.content[0].name").value("김민수"))
                .andExpect(jsonPath("$.content[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.hasNext").value(false));

        verify(employeeService).search(searchRequest, pageRequest);
    }

    @Test
    @DisplayName("페이지 크기가 0이면 400으로 응답한다")
    void searchWithZeroPageSize() throws Exception {
        // when & then
        assertInvalidPageSize("0");
    }

    @Test
    @DisplayName("페이지 크기가 101이면 400으로 응답한다")
    void searchWithTooLargePageSize() throws Exception {
        // when & then
        assertInvalidPageSize("101");
    }

    @Test
    @DisplayName("cursor만 전달하면 커서 오류를 400으로 응답한다")
    void searchWithCursorOnly() throws Exception {
        // given
        EmployeeSearchRequest searchRequest = new EmployeeSearchRequest(
                null, null, null, null, null, null, null
        );
        EmployeePageRequest pageRequest =
                new EmployeePageRequest("name", "asc", 10, "김민수", null);
        String details = "cursor와 idAfter는 함께 전달해야 합니다.";

        given(employeeService.search(searchRequest, pageRequest))
                .willThrow(new BusinessException(ErrorCode.INVALID_CURSOR, details));

        // when & then
        mockMvc.perform(get(URL).param("cursor", "김민수"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(ErrorCode.INVALID_CURSOR.getMessage()))
                .andExpect(jsonPath("$.details").value(details));

        verify(employeeService).search(searchRequest, pageRequest);
    }

    private void assertInvalidPageSize(String size) throws Exception {
        mockMvc.perform(get(URL).param("size", size))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(ErrorCode.INVALID_INPUT_VALUE.getMessage()))
                .andExpect(jsonPath("$.details").value(containsString("size")));

        verifyNoInteractions(employeeService);
    }

    @Test
    @DisplayName("역전된 입사일 범위 요청은 실제 서비스 검증을 거쳐 공통 400 응답을 반환한다")
    void rejectsReversedHireDateRange() throws Exception {
        EmployeeRepository repository = mock(EmployeeRepository.class);
        BasicEmployeeService service = new BasicEmployeeService(
                repository, null, null, null, null, null, new com.codeit.hrbank.util.ProfileImageValidator()
        );
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new EmployeeController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .defaultResponseCharacterEncoding(StandardCharsets.UTF_8)
                .build();

        mvc.perform(get(URL)
                        .param("hireDateFrom", "2026-12-31")
                        .param("hireDateTo", "2026-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(ErrorCode.INVALID_DATE_RANGE.getMessage()));

        verifyNoInteractions(repository);
    }
}
