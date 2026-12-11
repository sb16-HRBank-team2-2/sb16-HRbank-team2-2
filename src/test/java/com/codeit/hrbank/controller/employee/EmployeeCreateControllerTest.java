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
    void 프로필_없이_직원_JSON을_보내면_등록되고_200으로_응답한다() throws Exception {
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
    void 이름이_빠지면_400으로_응답하고_등록_서비스를_호출하지_않는다() throws Exception {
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