package com.codeit.hrbank.controller.employee;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import com.codeit.hrbank.controller.EmployeeController;
import com.codeit.hrbank.dto.response.EmployeeDto;
import com.codeit.hrbank.entity.type.EmployeeStatus;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.exception.GlobalExceptionHandler;
import com.codeit.hrbank.service.EmployeeService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class EmployeeControllerGetTest {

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
    @DisplayName("직원을 조회하면 200과 직원 상세 정보로 응답하고 서비스에 id를 전달한다")
    void getEmployee() throws Exception {
        // given
        given(employeeService.get(1L)).willReturn(new EmployeeDto(
                1L, "홍길동", "test@gmail.com", "EMP-260001", 10L, "개발팀",
                "개발자", LocalDate.of(2026, 12, 8), EmployeeStatus.ACTIVE, null));

        // when
        ResultActions result = mockMvc.perform(get(URL + "/1"));

        // then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("홍길동"))
                .andExpect(jsonPath("$.email").value("test@gmail.com"))
                .andExpect(jsonPath("$.employeeNumber").value("EMP-260001"))
                .andExpect(jsonPath("$.departmentId").value(10))
                .andExpect(jsonPath("$.departmentName").value("개발팀"))
                .andExpect(jsonPath("$.position").value("개발자"))
                .andExpect(jsonPath("$.hireDate").value("2026-12-08"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.profileImageId").value(nullValue()));
        verify(employeeService).get(1L);
    }

    @Test
    @DisplayName("프로필 이미지가 있는 직원을 조회하면 profileImageId를 응답한다")
    void getEmployeeWithProfileImage() throws Exception {
        // given
        given(employeeService.get(2L)).willReturn(new EmployeeDto(
                2L, "김철수", "kim@gmail.com", "EMP-250002", 10L, "개발팀",
                "디자이너", LocalDate.of(2025, 1, 2), EmployeeStatus.ON_LEAVE, 5L));

        // when
        ResultActions result = mockMvc.perform(get(URL + "/2"));

        // then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.hireDate").value("2025-01-02"))
                .andExpect(jsonPath("$.status").value("ON_LEAVE"))
                .andExpect(jsonPath("$.profileImageId").value(5));
        verify(employeeService).get(2L);
    }

    @Test
    @DisplayName("서비스에서 직원 없음 예외가 발생하면 404 EMPLOYEE_NOT_FOUND로 응답한다")
    void getEmployeeWithNotFound() throws Exception {
        // given
        given(employeeService.get(999L))
                .willThrow(new BusinessException(ErrorCode.EMPLOYEE_NOT_FOUND));

        // when
        ResultActions result = mockMvc.perform(get(URL + "/999"));

        // then
        result.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("직원을 찾을 수 없습니다."))
                .andExpect(jsonPath("$.timestamp").isString())
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    @DisplayName("id가 숫자가 아니면 400 INVALID_TYPE_VALUE로 응답하고 서비스를 호출하지 않는다")
    void getEmployeeWithInvalidId() throws Exception {
        // when
        ResultActions result = mockMvc.perform(get(URL + "/abc"));

        // then
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(ErrorCode.INVALID_TYPE_VALUE.getMessage()))
                .andExpect(jsonPath("$.details").value("id: abc"));
        verify(employeeService, never()).get(anyLong());
    }
}
