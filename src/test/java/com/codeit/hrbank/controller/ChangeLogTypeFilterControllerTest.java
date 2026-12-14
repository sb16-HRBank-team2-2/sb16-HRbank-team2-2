package com.codeit.hrbank.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codeit.hrbank.config.ChangeLogTypeConverter;
import com.codeit.hrbank.dto.request.ChangeLogSearchRequest;
import com.codeit.hrbank.entity.type.ChangeLogType;
import com.codeit.hrbank.service.ChangeLogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.format.support.DefaultFormattingConversionService;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class ChangeLogTypeFilterControllerTest {

    private ChangeLogService changeLogService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        changeLogService = mock(ChangeLogService.class);
        DefaultFormattingConversionService conversionService = new DefaultFormattingConversionService();
        conversionService.addConverter(new ChangeLogTypeConverter());
        mockMvc = MockMvcBuilders.standaloneSetup(new ChangeLogController(changeLogService))
                .setConversionService(conversionService)
                .build();
    }

    @Test
    @DisplayName("type=ALL이면 200으로 응답하고 유형 조건 없이 검색한다")
    void allTypeSearchesWithoutTypeCondition() throws Exception {
        // when & then
        mockMvc.perform(get("/api/change-logs").param("type", "ALL"))
                .andExpect(status().isOk());

        assertThat(capturedRequest().type()).isNull();
    }

    @Test
    @DisplayName("type=UPDATED이면 해당 유형으로 검색한다")
    void specificTypeIsKept() throws Exception {
        // when & then
        mockMvc.perform(get("/api/change-logs").param("type", "UPDATED"))
                .andExpect(status().isOk());

        assertThat(capturedRequest().type()).isEqualTo(ChangeLogType.UPDATED);
    }

    @Test
    @DisplayName("알 수 없는 type이면 400으로 응답하고 검색하지 않는다")
    void unknownTypeIsBadRequest() throws Exception {
        // when & then
        mockMvc.perform(get("/api/change-logs").param("type", "FOO"))
                .andExpect(status().isBadRequest());

        verify(changeLogService, never()).search(any());
    }

    private ChangeLogSearchRequest capturedRequest() {
        ArgumentCaptor<ChangeLogSearchRequest> captor = ArgumentCaptor.forClass(ChangeLogSearchRequest.class);
        verify(changeLogService).search(captor.capture());
        return captor.getValue();
    }
}
