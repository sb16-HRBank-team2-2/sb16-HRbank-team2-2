package com.codeit.hrbank.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codeit.hrbank.dto.request.ChangeLogSearchRequest;
import com.codeit.hrbank.dto.response.ChangeLogDetailDto;
import com.codeit.hrbank.dto.response.ChangeLogDto;
import com.codeit.hrbank.dto.response.CursorPageResponse;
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
import org.mockito.ArgumentCaptor;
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

    private ChangeLogSearchRequest capturedRequest() {
        ArgumentCaptor<ChangeLogSearchRequest> captor =
                ArgumentCaptor.forClass(ChangeLogSearchRequest.class);
        verify(changeLogService).search(captor.capture());
        return captor.getValue();
    }

    // ---- 목록 조회 (#103) ----

    @Test
    @DisplayName("목록 조회 시 쿼리 파라미터를 검색 조건으로 받아 200과 페이지 응답을 반환한다")
    void search() throws Exception {
        // given
        CursorPageResponse<ChangeLogDto> page = new CursorPageResponse<>(
                List.of(new ChangeLogDto(7L, ChangeLogType.UPDATED, "EMP-001", "승진",
                        "10.0.0.1", Instant.parse("2026-12-09T06:00:00Z"))),
                "10.0.0.1", 7L, 1, 3L, true);
        given(changeLogService.search(any())).willReturn(page);

        // when & then
        mockMvc.perform(get("/api/change-logs")
                        .param("employeeNumber", "EMP")
                        .param("type", "UPDATED")
                        .param("memo", "승진")
                        .param("ipAddress", "10.0")
                        .param("atFrom", "2026-12-01T00:00:00Z")
                        .param("atTo", "2026-12-09T23:59:59Z")
                        .param("size", "1")
                        .param("sortField", "ipAddress")
                        .param("sortDirection", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(7))
                .andExpect(jsonPath("$.content[0].type").value("UPDATED"))
                .andExpect(jsonPath("$.content[0].diffs").doesNotExist())
                .andExpect(jsonPath("$.nextCursor").value("10.0.0.1"))
                .andExpect(jsonPath("$.nextIdAfter").value(7))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.hasNext").value(true));

        ChangeLogSearchRequest request = capturedRequest();
        assertThat(request.employeeNumber()).isEqualTo("EMP");
        assertThat(request.type()).isEqualTo(ChangeLogType.UPDATED);
        assertThat(request.memo()).isEqualTo("승진");
        assertThat(request.ipAddress()).isEqualTo("10.0");
        assertThat(request.atFrom()).isEqualTo(Instant.parse("2026-12-01T00:00:00Z"));
        assertThat(request.atTo()).isEqualTo(Instant.parse("2026-12-09T23:59:59Z"));
        assertThat(request.size()).isEqualTo(1);
        assertThat(request.sortField()).isEqualTo("ipAddress");
        assertThat(request.sortDirection()).isEqualTo("asc");
    }

    @Test
    @DisplayName("파라미터 없이 목록을 조회하면 size=10, sortField=at, sortDirection=desc가 적용된다")
    void searchWithDefaults() throws Exception {
        // given
        given(changeLogService.search(any())).willReturn(
                new CursorPageResponse<>(List.of(), null, null, 0, 0L, false));

        // when & then
        mockMvc.perform(get("/api/change-logs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasNext").value(false));

        ChangeLogSearchRequest request = capturedRequest();
        assertThat(request.size()).isEqualTo(10);
        assertThat(request.sortField()).isEqualTo("at");
        assertThat(request.sortDirection()).isEqualTo("desc");
    }

    @Test
    @DisplayName("다음 페이지 요청의 cursor와 idAfter를 그대로 전달한다")
    void searchNextPage() throws Exception {
        // given
        given(changeLogService.search(any())).willReturn(
                new CursorPageResponse<>(List.of(), null, null, 0, 0L, false));

        // when & then
        mockMvc.perform(get("/api/change-logs")
                        .param("cursor", "2026-12-08T00:00:00Z")
                        .param("idAfter", "8"))
                .andExpect(status().isOk());

        ChangeLogSearchRequest request = capturedRequest();
        assertThat(request.cursor()).isEqualTo("2026-12-08T00:00:00Z");
        assertThat(request.idAfter()).isEqualTo(8L);
    }

    @Test
    @DisplayName("지원하지 않는 정렬 필드면 400을 반환한다")
    void searchInvalidSortField() throws Exception {
        // given
        given(changeLogService.search(any()))
                .willThrow(new BusinessException(ErrorCode.INVALID_SORT_FIELD));

        // when & then
        mockMvc.perform(get("/api/change-logs").param("sortField", "memo"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("size가 1~100 범위를 벗어나면 서비스를 호출하지 않고 400을 반환한다")
    void searchInvalidSize() throws Exception {
        // when & then
        mockMvc.perform(get("/api/change-logs").param("size", "0"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/change-logs").param("size", "101"))
                .andExpect(status().isBadRequest());

        verify(changeLogService, never()).search(any());
    }

    @Test
    @DisplayName("유형이나 시각 형식이 잘못되면 서비스를 호출하지 않고 400을 반환한다")
    void searchInvalidTypeOrDate() throws Exception {
        // when & then
        mockMvc.perform(get("/api/change-logs").param("type", "WRONG"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/change-logs").param("atFrom", "2026-13-99"))
                .andExpect(status().isBadRequest());

        verify(changeLogService, never()).search(any());
    }

    // ---- 상세 조회 (#99) ----

    @Test
    @DisplayName("이력 상세 조회에 성공하면 200과 상세 정보를 반환한다")
    void findDetail() throws Exception {
        // given
        ChangeLogDetailDto detail = new ChangeLogDetailDto(
                7L, ChangeLogType.UPDATED, "EMP-001", "승진", "203.0.113.7",
                Instant.parse("2026-12-09T06:00:00Z"), "김철수", null,
                List.of(new DiffDto("position", "사원", "대리")));
        given(changeLogService.findDetail(7L)).willReturn(detail);

        // when & then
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
        // given
        given(changeLogService.findDetail(999L))
                .willThrow(new BusinessException(ErrorCode.CHANGE_LOG_NOT_FOUND));

        // when & then
        mockMvc.perform(get("/api/change-logs/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("id가 숫자가 아니면 400을 반환한다")
    void findDetailInvalidId() throws Exception {
        // when & then
        mockMvc.perform(get("/api/change-logs/abc"))
                .andExpect(status().isBadRequest());
    }
}
