package com.codeit.hrbank.controller.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codeit.hrbank.controller.EmployeeCountController;
import com.codeit.hrbank.dto.request.EmployeeSearchRequest;
import com.codeit.hrbank.entity.type.EmployeeStatus;
import com.codeit.hrbank.exception.GlobalExceptionHandler;
import com.codeit.hrbank.repository.EmployeeRepository;
import com.codeit.hrbank.service.basic.BasicEmployeeCountService;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class EmployeeStatsControllerTest {

    private static final String COUNT_URL = "/api/employees/count";
    private static final String DISTRIBUTION_URL = "/api/employees/stats/distribution";

    private EmployeeRepository employeeRepository;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        employeeRepository = mock(EmployeeRepository.class);
        BasicEmployeeCountService employeeCountService =
                new BasicEmployeeCountService(employeeRepository);

        mockMvc = MockMvcBuilders
                .standaloneSetup(new EmployeeCountController(employeeCountService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .defaultResponseCharacterEncoding(StandardCharsets.UTF_8)
                .build();
    }

    @Test
    @DisplayName("직원 수 조회는 상태와 입사일 범위를 적용하고 숫자를 반환한다")
    void countWithStatusAndHireDateRange() throws Exception {
        // given
        LocalDate fromDate = LocalDate.of(2026, 12, 1);
        LocalDate toDate = LocalDate.of(2026, 12, 10);

        EmployeeSearchRequest expectedSearch = new EmployeeSearchRequest(
                null, null, null, null, fromDate, toDate, EmployeeStatus.ACTIVE
        );

        given(employeeRepository.countBySearchConditions(expectedSearch)).willReturn(3L);

        // when & then
        mockMvc.perform(get(COUNT_URL)
                        .param("status", "ACTIVE")
                        .param("fromDate", fromDate.toString())
                        .param("toDate", toDate.toString()))
                .andExpect(status().isOk())
                .andExpect(content().string("3"));

        verify(employeeRepository).countBySearchConditions(expectedSearch);
    }

    @Test
    @DisplayName("직원 수 조회에서 toDate를 생략하면 오늘을 종료일로 사용한다")
    void countWithoutToDateUsesToday() throws Exception {
        // given
        LocalDate beforeRequest = LocalDate.now();
        LocalDate fromDate = beforeRequest.minusDays(7);

        given(employeeRepository.countBySearchConditions(any(EmployeeSearchRequest.class)))
                .willReturn(2L);

        // when & then
        mockMvc.perform(get(COUNT_URL)
                        .param("status", "ACTIVE")
                        .param("fromDate", fromDate.toString()))
                .andExpect(status().isOk())
                .andExpect(content().string("2"));

        LocalDate afterRequest = LocalDate.now();

        ArgumentCaptor<EmployeeSearchRequest> captor =
                ArgumentCaptor.forClass(EmployeeSearchRequest.class);
        verify(employeeRepository).countBySearchConditions(captor.capture());

        EmployeeSearchRequest actualSearch = captor.getValue();
        assertThat(actualSearch.status()).isEqualTo(EmployeeStatus.ACTIVE);
        assertThat(actualSearch.hireDateFrom()).isEqualTo(fromDate);
        assertThat(actualSearch.hireDateTo()).isBetween(beforeRequest, afterRequest);
    }

    @Test
    @DisplayName("분포 조회에서 groupBy를 생략하면 부서별 분포를 반환한다")
    void distributionGroupedByDepartmentByDefault() throws Exception {
        // given
        List<EmployeeRepository.DistributionCount> groups = List.of(
                distributionCount("개발팀", 3L),
                distributionCount("운영팀", 1L)
        );

        given(employeeRepository.countGroupedByDepartment(EmployeeStatus.ACTIVE))
                .willReturn(groups);

        // when & then
        mockMvc.perform(get(DISTRIBUTION_URL).param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].groupKey").value("개발팀"))
                .andExpect(jsonPath("$[0].count").value(3))
                .andExpect(jsonPath("$[0].percentage").value(75.0))
                .andExpect(jsonPath("$[1].groupKey").value("운영팀"))
                .andExpect(jsonPath("$[1].count").value(1))
                .andExpect(jsonPath("$[1].percentage").value(25.0));

        verify(employeeRepository).countGroupedByDepartment(EmployeeStatus.ACTIVE);
    }

    @Test
    @DisplayName("groupBy가 position이면 직함별 분포를 반환한다")
    void distributionGroupedByPosition() throws Exception {
        // given
        List<EmployeeRepository.DistributionCount> groups =
                List.of(distributionCount("개발자", 2L));

        given(employeeRepository.countGroupedByPosition(EmployeeStatus.ACTIVE))
                .willReturn(groups);

        // when & then
        mockMvc.perform(get(DISTRIBUTION_URL)
                        .param("groupBy", "position")
                        .param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].groupKey").value("개발자"))
                .andExpect(jsonPath("$[0].count").value(2))
                .andExpect(jsonPath("$[0].percentage").value(100.0));

        verify(employeeRepository).countGroupedByPosition(EmployeeStatus.ACTIVE);
    }

    private EmployeeRepository.DistributionCount distributionCount(String groupKey, long count) {
        EmployeeRepository.DistributionCount row =
                mock(EmployeeRepository.DistributionCount.class);
        given(row.getGroupKey()).willReturn(groupKey);
        given(row.getCount()).willReturn(count);
        return row;
    }
}