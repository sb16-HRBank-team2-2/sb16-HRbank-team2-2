package com.codeit.hrbank.controller.employee;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codeit.hrbank.controller.EmployeeController;
import com.codeit.hrbank.dto.request.EmployeeUpdateRequest;
import com.codeit.hrbank.dto.response.EmployeeDto;
import com.codeit.hrbank.entity.type.EmployeeStatus;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.exception.GlobalExceptionHandler;
import com.codeit.hrbank.service.EmployeeService;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class EmployeeUpdateControllerTest {

    private static final String URL = "/api/employees/{id}";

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
    @DisplayName("직함을 수정하면 서비스에 요청이 전달되고 200으로 응답한다")
    void updatePosition() throws Exception {
        // given
        Long employeeId = 10L;
        String ipAddress = "192.0.2.10";

        EmployeeUpdateRequest request = new EmployeeUpdateRequest(
                null, null, null, "선임 개발자", null, null, null
        );

        EmployeeDto response = new EmployeeDto(
                employeeId, "김민수", "minsu@example.com", "EMP-260001",
                1L, "개발팀", "선임 개발자", LocalDate.of(2026, 12, 8),
                EmployeeStatus.ACTIVE, null
        );

        given(employeeService.update(employeeId, request, null, ipAddress)).willReturn(response);

        // when & then
        mockMvc.perform(multipart(HttpMethod.PATCH, URL, employeeId)
                        .file(employeePart("""
                                {
                                  "position": "선임 개발자"
                                }
                                """))
                        .with(httpRequest -> {
                            httpRequest.setRemoteAddr(ipAddress);
                            return httpRequest;
                        }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.name").value("김민수"))
                .andExpect(jsonPath("$.position").value("선임 개발자"));

        verify(employeeService).update(employeeId, request, null, ipAddress);
    }

    @Test
    @DisplayName("직함이 공백이면 400으로 응답하고 수정 서비스를 호출하지 않는다")
    void updateWithBlankPosition() throws Exception {
        // when & then
        mockMvc.perform(multipart(HttpMethod.PATCH, URL, 10L)
                        .file(employeePart("""
                                {
                                  "position": "   "
                                }
                                """)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(ErrorCode.INVALID_INPUT_VALUE.getMessage()))
                .andExpect(jsonPath("$.details").value(containsString("position")));

        verifyNoInteractions(employeeService);
    }

    private MockMultipartFile employeePart(String json) {
        return new MockMultipartFile(
                "employee", "employee.json", "application/json",
                json.getBytes(StandardCharsets.UTF_8)
        );
    }
}