package com.codeit.hrbank.controller;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codeit.hrbank.dto.request.BackupSearchRequest;
import com.codeit.hrbank.dto.response.BackupDto;
import com.codeit.hrbank.dto.response.CursorPageResponse;
import com.codeit.hrbank.entity.type.BackupStatus;
import com.codeit.hrbank.exception.GlobalExceptionHandler;
import com.codeit.hrbank.service.BackupQueryService;
import com.codeit.hrbank.service.BackupService;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class BackupControllerGetTest {

    private static final String URL = "/api/backups";
    private static final Instant STARTED_AT = Instant.parse("2026-12-10T01:00:00Z");

    private final BackupQueryService backupQueryService = mock(BackupQueryService.class);
    private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new BackupController(mock(BackupService.class), backupQueryService))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @Test
    @DisplayName("파라미터를 생략하면 기본 검색 조건으로 조회하고 커서 페이지로 응답한다")
    void returnsCursorPageWithDefaultSearchOptions() throws Exception {
        // given
        // 파라미터를 생략하면 기본값으로 호출하고 응답에는 실제 페이지 크기를 노출한다.
        var request = new BackupSearchRequest(null, null, null, null, null, null, 10, "startedAt", "DESC");
        var item = new BackupDto(
                10L, "system", STARTED_AT, STARTED_AT.plusSeconds(2), BackupStatus.COMPLETED, 30L);
        given(backupQueryService.search(request))
                .willReturn(new CursorPageResponse<>(List.of(item), STARTED_AT.toString(), 10L, 1, 12L, true));

        // when & then
        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(10))
                .andExpect(jsonPath("$.content[0].status").value("COMPLETED"))
                .andExpect(jsonPath("$.content[0].fileId").value(30))
                .andExpect(jsonPath("$.nextCursor").value(STARTED_AT.toString()))
                .andExpect(jsonPath("$.nextIdAfter").value(10))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalElements").value(12))
                .andExpect(jsonPath("$.hasNext").value(true));

        verify(backupQueryService).search(request);
    }

    @Test
    @DisplayName("검색 필터를 바인딩하고 종료 시각이 없는 구간의 cursor 문자열 null을 그대로 전달한다")
    void bindsFiltersAndPassesNullEndedAtCursorAsText() throws Exception {
        // given
        // 종료 시각이 없는 구간을 가리키는 문자열 커서를 그대로 전달한다.
        Instant to = STARTED_AT.plusSeconds(60);
        var request =
                new BackupSearchRequest("system", "IN_PROGRESS", STARTED_AT, to, 10L, "null", 3, "endedAt", "ASC");
        given(backupQueryService.search(request))
                .willReturn(new CursorPageResponse<>(List.of(), null, null, 0, 4L, false));

        // when & then
        mockMvc.perform(get(URL)
                        .param("worker", "system")
                        .param("status", "IN_PROGRESS")
                        .param("startedAtFrom", STARTED_AT.toString())
                        .param("startedAtTo", to.toString())
                        .param("idAfter", "10")
                        .param("cursor", "null")
                        .param("size", "3")
                        .param("sortField", "endedAt")
                        .param("sortDirection", "ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.size").value(0))
                .andExpect(jsonPath("$.hasNext").value(false));

        verify(backupQueryService).search(request);
    }
}
