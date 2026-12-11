package com.codeit.hrbank.entity.type;

import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;

import java.util.Arrays;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum DepartmentSortField {
    NAME("name"),
    ESTABLISHED_DATE("establishedDate");

    private final String fieldName;

    public static DepartmentSortField from(String value) {
        return Arrays.stream(values())
                .filter(field -> field.getFieldName().equals(value))
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_SORT_FIELD, "sortField: " + value));
    }
}
