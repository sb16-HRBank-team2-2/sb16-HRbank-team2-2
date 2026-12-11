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
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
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
    void 직원_목록을_조회하면_기본_페이지_옵션을_적용하고_200으로_응답한다() throws Exception {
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
    void 페이지_크기가_0이면_400으로_응답한다() throws Exception {
        assertInvalidPageSize("0");
    }

    @Test
    void 페이지_크기가_101이면_400으로_응답한다() throws Exception {
        assertInvalidPageSize("101");
    }

    @Test
    void cursor만_전달하면_커서_오류를_400으로_응답한다() throws Exception {
        EmployeeSearchRequest searchRequest = new EmployeeSearchRequest(
                null, null, null, null, null, null, null
        );
        EmployeePageRequest pageRequest =
                new EmployeePageRequest("name", "asc", 10, "김민수", null);
        String details = "cursor와 idAfter는 함께 전달해야 합니다.";

        given(employeeService.search(searchRequest, pageRequest))
                .willThrow(new BusinessException(ErrorCode.INVALID_CURSOR, details));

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
}