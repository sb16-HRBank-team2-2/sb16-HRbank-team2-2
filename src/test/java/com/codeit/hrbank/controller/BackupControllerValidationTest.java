package com.codeit.hrbank.controller;

import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.exception.GlobalExceptionHandler;
import com.codeit.hrbank.service.BackupQueryService;
import com.codeit.hrbank.service.BackupService;
import com.codeit.hrbank.service.basic.BasicBackupQueryService;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@DataJpaTest(
        properties = {"spring.jpa.hibernate.ddl-auto=create-drop", "spring.sql.init.mode=never"})
@Import(BasicBackupQueryService.class)
class BackupControllerValidationTest {

    private static final String URL = "/api/backups";

    @Autowired private BackupQueryService backupQueryService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        // 실제 조회 서비스와 H2 저장소에서 발생한 오류를 공통 처리기로 변환한다.
        mockMvc = MockMvcBuilders
                .standaloneSetup(new BackupController(mock(BackupService.class), backupQueryService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .defaultResponseCharacterEncoding(StandardCharsets.UTF_8)
                .build();
    }

    @Test
    @DisplayName("시작 시각 범위의 시작이 끝보다 늦으면 INVALID_DATE_RANGE로 400을 응답한다")
    void rejectsReversedDateRange() throws Exception {
        // when & then
        assertBadRequest(
                mockMvc.perform(get(URL)
                        .param("startedAtFrom", "2026-12-10T02:00:00Z")
                        .param("startedAtTo", "2026-12-10T01:00:00Z")),
                ErrorCode.INVALID_DATE_RANGE);
    }

    @ParameterizedTest
    @DisplayName("페이지 크기가 1~100 범위를 벗어나면 INVALID_INPUT_VALUE로 400을 응답한다")
    @ValueSource(strings = {"0", "-1", "101"})
    void rejectsOutOfRangePageSize(String size) throws Exception {
        // when & then
        assertBadRequest(
                mockMvc.perform(get(URL).param("size", size)), ErrorCode.INVALID_INPUT_VALUE);
    }

    @ParameterizedTest
    @DisplayName("페이지 크기가 경계값이고 시작 시각 범위의 양 끝이 같아도 200으로 응답한다")
    @ValueSource(strings = {"1", "100"})
    void acceptsPageSizeBoundariesAndEqualDates(String size) throws Exception {
        // when & then
        // 날짜 경계가 같아도 조회할 수 있고, 빈 페이지 크기는 실제 반환 건수인 0이다.
        mockMvc.perform(get(URL)
                        .param("startedAtFrom", "2026-12-10T01:00:00Z")
                        .param("startedAtTo", "2026-12-10T01:00:00Z")
                        .param("size", size))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(0));
    }

    @Test
    @DisplayName("시각 형식이 잘못되면 400을 응답한다")
    void rejectsMalformedDate() throws Exception {
        // when & then
        mockMvc.perform(get(URL).param("startedAtFrom", "not-a-date"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isString());
    }

    @Test
    @DisplayName("idAfter 없이 cursor만 전달하면 INVALID_CURSOR로 400을 응답한다")
    void rejectsCursorWithoutIdAfter() throws Exception {
        // when & then
        assertBadRequest(
                mockMvc.perform(get(URL).param("cursor", "2026-12-10T01:00:00Z")),
                ErrorCode.INVALID_CURSOR);
    }

    @ParameterizedTest
    @DisplayName("정렬 필드에 맞지 않는 형식의 cursor면 INVALID_CURSOR로 400을 응답한다")
    @CsvSource({"startedAt, not-a-date", "endedAt, not-a-date", "status, UNKNOWN"})
    void rejectsMalformedCursor(String sortField, String cursor) throws Exception {
        // when & then
        assertBadRequest(
                mockMvc.perform(get(URL)
                        .param("sortField", sortField)
                        .param("cursor", cursor)
                        .param("idAfter", "1")),
                ErrorCode.INVALID_CURSOR);
    }

    @ParameterizedTest
    @DisplayName("idAfter가 양수가 아니거나 존재하지 않는 ID면 INVALID_CURSOR로 400을 응답한다")
    @ValueSource(strings = {"0", "-1", "999999"})
    void rejectsInvalidOrUnknownIdAfter(String idAfter) throws Exception {
        // when & then
        assertBadRequest(
                mockMvc.perform(get(URL).param("idAfter", idAfter)), ErrorCode.INVALID_CURSOR);
    }

    @ParameterizedTest
    @DisplayName("지원하지 않는 상태·정렬 필드·정렬 방향이면 해당 오류 코드로 400을 응답한다")
    @CsvSource({
            "status, UNKNOWN, INVALID_BACKUP_STATUS",
            "sortField, worker, INVALID_SORT_FIELD",
            "sortDirection, SIDEWAYS, INVALID_INPUT_VALUE"
    })
    void rejectsUnsupportedQueryOptions(String parameter, String value, ErrorCode error)
            throws Exception {
        // when & then
        assertBadRequest(mockMvc.perform(get(URL).param(parameter, value)), error);
    }

    // HTTP 상태와 공통 오류 본문이 모두 400을 나타내는지 확인한다.
    private void assertBadRequest(ResultActions result, ErrorCode error) throws Exception {
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(error.getMessage()))
                .andExpect(jsonPath("$.timestamp").isString());
    }
}
