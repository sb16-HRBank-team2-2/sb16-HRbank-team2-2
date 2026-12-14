package com.codeit.hrbank.controller;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codeit.hrbank.service.ChangeLogService;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class ChangeLogCountControllerTest {

    private ChangeLogService changeLogService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        changeLogService = mock(ChangeLogService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new ChangeLogController(changeLogService)).build();
    }

    @Test
    @DisplayName("파라미터 없이 /count를 호출하면 200과 건수 숫자를 반환한다")
    void countWithoutParameters() throws Exception {
        // given
        given(changeLogService.count(null, null)).willReturn(5L);

        // when & then
        mockMvc.perform(get("/api/change-logs/count"))
                .andExpect(status().isOk())
                .andExpect(content().string("5"));
    }

    @Test
    @DisplayName("fromDate, toDate를 주면 서비스에 그대로 전달한다")
    void countWithParameters() throws Exception {
        // given
        Instant from = Instant.parse("2026-12-01T00:00:00Z");
        Instant to = Instant.parse("2026-12-10T00:00:00Z");
        given(changeLogService.count(from, to)).willReturn(3L);

        // when & then
        mockMvc.perform(get("/api/change-logs/count")
                        .param("fromDate", "2026-12-01T00:00:00Z")
                        .param("toDate", "2026-12-10T00:00:00Z"))
                .andExpect(status().isOk())
                .andExpect(content().string("3"));
    }

    @Test
    @DisplayName("/count를 추가해도 /{id} 상세 조회는 그대로 동작한다")
    void detailStillWorks() throws Exception {
        // when & then
        mockMvc.perform(get("/api/change-logs/7"))
                .andExpect(status().isOk());

        verify(changeLogService).findDetail(7L);
    }
}
