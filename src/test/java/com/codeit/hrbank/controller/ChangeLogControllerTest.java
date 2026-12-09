package com.codeit.hrbank.controller;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codeit.hrbank.dto.response.ChangeLogDetailDto;
import com.codeit.hrbank.dto.response.DiffDto;
import com.codeit.hrbank.entity.type.ChangeLogType;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.exception.GlobalExceptionHandler;
import com.codeit.hrbank.service.ChangeLogService;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class ChangeLogControllerTest {

    @Mock
    private ChangeLogService changeLogService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new ChangeLogController(changeLogService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("이력 상세 조회에 성공하면 200과 상세 정보를 반환한다")
    void findDetail() throws Exception {
        ChangeLogDetailDto detail = new ChangeLogDetailDto(
                7L, ChangeLogType.UPDATED, "EMP-001", "승진", "203.0.113.7",
                Instant.parse("2026-12-09T06:00:00Z"), "김철수", null,
                List.of(new DiffDto("position", "사원", "대리")));
        given(changeLogService.findDetail(7L)).willReturn(detail);

        mockMvc.perform(get("/api/change-logs/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.type").value("UPDATED"))
                .andExpect(jsonPath("$.employeeNumber").value("EMP-001"))
                .andExpect(jsonPath("$.employeeName").value("김철수"))
                .andExpect(jsonPath("$.diffs[0].propertyName").value("position"))
                .andExpect(jsonPath("$.diffs[0].before").value("사원"))
                .andExpect(jsonPath("$.diffs[0].after").value("대리"));
    }

    @Test
    @DisplayName("없는 이력을 조회하면 404를 반환한다")
    void findDetailNotFound() throws Exception {
        given(changeLogService.findDetail(999L))
                .willThrow(new BusinessException(ErrorCode.CHANGE_LOG_NOT_FOUND));

        mockMvc.perform(get("/api/change-logs/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("id가 숫자가 아니면 400을 반환한다")
    void findDetailInvalidId() throws Exception {
        mockMvc.perform(get("/api/change-logs/abc"))
                .andExpect(status().isBadRequest());
    }
}
