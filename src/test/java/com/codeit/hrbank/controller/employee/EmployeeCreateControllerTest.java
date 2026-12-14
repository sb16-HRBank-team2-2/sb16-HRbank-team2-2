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
import com.codeit.hrbank.dto.request.EmployeeCreateRequest;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class EmployeeCreateControllerTest {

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
    @DisplayName("프로필 없이 직원 JSON을 보내면 등록되고 200으로 응답한다")
    void createWithoutProfile() throws Exception {
        // given
        LocalDate hireDate = LocalDate.of(2026, 12, 8);
        String ipAddress = "192.0.2.10";

        EmployeeCreateRequest request = new EmployeeCreateRequest(
                "김민수", "minsu@example.com", 1L, "개발자", hireDate, "신규 입사"
        );
        EmployeeDto response = new EmployeeDto(
                10L, "김민수", "minsu@example.com", "EMP-260001",
                1L, "개발팀", "개발자", hireDate, EmployeeStatus.ACTIVE, null
        );

        given(employeeService.create(request, null, ipAddress)).willReturn(response);

        // when & then
        mockMvc.perform(multipart(URL)
                        .file(employeePart("""
                                {
                                  "name": "김민수",
                                  "email": "minsu@example.com",
                                  "departmentId": 1,
                                  "position": "개발자",
                                  "hireDate": "2026-12-08",
                                  "memo": "신규 입사"
                                }
                                """))
                        .with(httpRequest -> {
                            httpRequest.setRemoteAddr(ipAddress);
                            return httpRequest;
                        }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.name").value("김민수"))
                .andExpect(jsonPath("$.employeeNumber").value("EMP-260001"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        verify(employeeService).create(request, null, ipAddress);
    }

    @Test
    @DisplayName("이름이 빠지면 400으로 응답하고 등록 서비스를 호출하지 않는다")
    void createWithoutName() throws Exception {
        // when & then
        mockMvc.perform(multipart(URL)
                        .file(employeePart("""
                                {
                                  "email": "minsu@example.com",
                                  "departmentId": 1,
                                  "position": "개발자",
                                  "hireDate": "2026-12-08"
                                }
                                """)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(ErrorCode.INVALID_INPUT_VALUE.getMessage()))
                .andExpect(jsonPath("$.details").value(containsString("name")));

        verifyNoInteractions(employeeService);
    }

    private MockMultipartFile employeePart(String json) {
        return new MockMultipartFile(
                "employee", "employee.json", "application/json",
                json.getBytes(StandardCharsets.UTF_8)
        );
    }
}