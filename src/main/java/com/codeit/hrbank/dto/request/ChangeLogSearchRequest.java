package com.codeit.hrbank.dto.request;

import com.codeit.hrbank.entity.type.ChangeLogType;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;

/**
 * 직원 변경 이력 목록 조회 조건.
 * 값이 없는 조건은 검색에서 제외하고, 있는 조건은 모두 AND로 결합한다.
 */
public record ChangeLogSearchRequest(
        String employeeNumber,
        ChangeLogType type,
        String memo,
        String ipAddress,
        Instant atFrom,
        Instant atTo,
        Long idAfter,
        String cursor,
        @Min(ChangeLogSearchRequest.MIN_SIZE) @Max(ChangeLogSearchRequest.MAX_SIZE) Integer size,
        String sortField,
        String sortDirection) {

    public static final int MIN_SIZE = 1;
    public static final int MAX_SIZE = 100;
    public static final int DEFAULT_SIZE = 10;
    public static final String DEFAULT_SORT_FIELD = "at";
    public static final String DEFAULT_SORT_DIRECTION = "desc";

    public ChangeLogSearchRequest {
        if (size == null) {
            size = DEFAULT_SIZE;
        }
        if (sortField == null || sortField.isBlank()) {
            sortField = DEFAULT_SORT_FIELD;
        }
        if (sortDirection == null || sortDirection.isBlank()) {
            sortDirection = DEFAULT_SORT_DIRECTION;
        }
    }

    /**
     * 조회 전에 페이지 크기, 커서 조합, 정렬 필드, 정렬 방향, 날짜 범위를 검증한다.
     * 컨트롤러의 @Valid를 거치지 않고 서비스를 직접 호출해도 잘못된 요청을 거부하도록 한다.
     */
    public void validate() {
        if (size < MIN_SIZE || size > MAX_SIZE) {
            throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE,
                    "size: " + MIN_SIZE + " 이상 " + MAX_SIZE + " 이하만 사용할 수 있습니다.");
        }
        if (hasCursor() && idAfter == null) {
            throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE,
                    "cursor는 idAfter와 함께 전달해야 합니다.");
        }
        resolveSortField();
        isAscending();
        if (atFrom != null && atTo != null && atFrom.isAfter(atTo)) {
            throw new BusinessException(ErrorCode.INVALID_DATE_RANGE);
        }
    }

    public boolean hasCursor() {
        return cursor != null && !cursor.isBlank();
    }

    public SortField resolveSortField() {
        return SortField.from(sortField);
    }

    public boolean isAscending() {
        if ("asc".equalsIgnoreCase(sortDirection)) {
            return true;
        }
        if ("desc".equalsIgnoreCase(sortDirection)) {
            return false;
        }
        throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE,
                "sortDirection: asc 또는 desc만 사용할 수 있습니다.");
    }

    public enum SortField {
        AT("at"),
        IP_ADDRESS("ipAddress");

        private final String value;

        SortField(String value) {
            this.value = value;
        }

        public String getValue() {
            return value;
        }

        public static SortField from(String value) {
            for (SortField field : values()) {
                if (field.value.equals(value)) {
                    return field;
                }
            }
            throw new BusinessException(ErrorCode.INVALID_SORT_FIELD, "sortField: " + value);
        }
    }
}
