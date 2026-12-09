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
        @Min(1) @Max(100) Integer size,
        String sortField,
        String sortDirection) {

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

    /** 정렬 필드, 정렬 방향, 날짜 범위를 검증한다. */
    public void validate() {
        resolveSortField();
        isAscending();
        if (atFrom != null && atTo != null && atFrom.isAfter(atTo)) {
            throw new BusinessException(ErrorCode.INVALID_DATE_RANGE);
        }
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
