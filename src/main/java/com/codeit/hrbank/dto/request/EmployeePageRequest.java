package com.codeit.hrbank.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

public record EmployeePageRequest(
        // @Pattern : 허용된 값인지 검사
        @Pattern(regexp = "name|employeeNumber|hireDate")
        String sortField,
        @Pattern(regexp = "asc|desc")
        String sortDirection,
        // @Positive: 0보다 큰 숫자인지 검사
        @Positive
        @Max(100)
        Integer size,
        String cursor,
        Long idAfter
) {
    // record에서 사용하는 축약 생성자 방식
    // ()안에 매개변수를 적지 않아도 됨
    // 생성자 블록이 끝난 뒤 그 값을 객체의 필드에 저장
    public EmployeePageRequest{
        sortField = sortField == null ? "name" : sortField;
        sortDirection = sortDirection == null ? "asc" : sortDirection;
        size = size == null ? 10 : size;
    }
}
