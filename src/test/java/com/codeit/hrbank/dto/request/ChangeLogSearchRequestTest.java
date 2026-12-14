package com.codeit.hrbank.dto.request;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codeit.hrbank.dto.request.ChangeLogSearchRequest.SortField;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ChangeLogSearchRequestTest {

    private ChangeLogSearchRequest request(Instant atFrom, Instant atTo, Integer size,
            String sortField, String sortDirection) {
        return new ChangeLogSearchRequest(null, null, null, null, atFrom, atTo,
                null, null, size, sortField, sortDirection);
    }

    private ChangeLogSearchRequest cursorRequest(String cursor, Long idAfter) {
        return new ChangeLogSearchRequest(null, null, null, null, null, null,
                idAfter, cursor, null, null, null);
    }

    @Test
    @DisplayName("값을 주지 않으면 size=10, sortField=at, sortDirection=desc가 기본값이다")
    void defaults() {
        // when
        ChangeLogSearchRequest req = request(null, null, null, null, null);

        // then
        assertEquals(10, req.size());
        assertEquals("at", req.sortField());
        assertEquals("desc", req.sortDirection());
        assertEquals(SortField.AT, req.resolveSortField());
        assertFalse(req.isAscending());
    }

    @Test
    @DisplayName("ipAddress 정렬과 asc 방향을 사용할 수 있다")
    void ipAddressAsc() {
        // given
        ChangeLogSearchRequest req = request(null, null, 20, "ipAddress", "ASC");

        // when & then
        assertEquals(SortField.IP_ADDRESS, req.resolveSortField());
        assertTrue(req.isAscending());
        assertDoesNotThrow(req::validate);
    }

    @Test
    @DisplayName("지원하지 않는 정렬 필드면 INVALID_SORT_FIELD 예외가 발생한다")
    void invalidSortField() {
        // given
        ChangeLogSearchRequest req = request(null, null, null, "memo", null);

        // when & then
        BusinessException ex = assertThrows(BusinessException.class, req::validate);
        assertEquals(ErrorCode.INVALID_SORT_FIELD, ex.getErrorCode());
    }

    @Test
    @DisplayName("정렬 방향이 asc, desc가 아니면 INVALID_INPUT_VALUE 예외가 발생한다")
    void invalidSortDirection() {
        // given
        ChangeLogSearchRequest req = request(null, null, null, null, "up");

        // when & then
        BusinessException ex = assertThrows(BusinessException.class, req::validate);
        assertEquals(ErrorCode.INVALID_INPUT_VALUE, ex.getErrorCode());
    }

    @Test
    @DisplayName("시작 시각이 종료 시각보다 늦으면 INVALID_DATE_RANGE 예외가 발생한다")
    void invalidDateRange() {
        // given
        ChangeLogSearchRequest req = request(
                Instant.parse("2026-12-09T00:00:00Z"), Instant.parse("2026-12-01T00:00:00Z"),
                null, null, null);

        // when & then
        BusinessException ex = assertThrows(BusinessException.class, req::validate);
        assertEquals(ErrorCode.INVALID_DATE_RANGE, ex.getErrorCode());
    }

    @Test
    @DisplayName("시작 시각과 종료 시각이 같으면 통과한다")
    void sameDateRange() {
        // given
        Instant now = Instant.parse("2026-12-09T00:00:00Z");

        // when & then
        assertDoesNotThrow(request(now, now, null, null, null)::validate);
    }

    @Test
    @DisplayName("size가 1보다 작거나 100보다 크면 INVALID_INPUT_VALUE 예외가 발생한다")
    void invalidSize() {
        // when & then
        BusinessException tooSmall = assertThrows(BusinessException.class,
                request(null, null, 0, null, null)::validate);
        BusinessException tooLarge = assertThrows(BusinessException.class,
                request(null, null, 101, null, null)::validate);

        assertEquals(ErrorCode.INVALID_INPUT_VALUE, tooSmall.getErrorCode());
        assertEquals(ErrorCode.INVALID_INPUT_VALUE, tooLarge.getErrorCode());
        assertDoesNotThrow(request(null, null, 1, null, null)::validate);
        assertDoesNotThrow(request(null, null, 100, null, null)::validate);
    }

    @Test
    @DisplayName("cursor만 있고 idAfter가 없으면 INVALID_INPUT_VALUE 예외가 발생한다")
    void cursorWithoutIdAfter() {
        // when & then
        BusinessException ex = assertThrows(BusinessException.class,
                cursorRequest("2026-12-08T00:00:00Z", null)::validate);

        assertEquals(ErrorCode.INVALID_INPUT_VALUE, ex.getErrorCode());
    }

    @Test
    @DisplayName("cursor와 idAfter를 함께 보내거나 idAfter만 보내면 통과한다")
    void validCursorCombinations() {
        // when & then
        assertDoesNotThrow(cursorRequest("2026-12-08T00:00:00Z", 8L)::validate);
        assertDoesNotThrow(cursorRequest(null, 8L)::validate);
        assertDoesNotThrow(cursorRequest(null, null)::validate);
    }
}
