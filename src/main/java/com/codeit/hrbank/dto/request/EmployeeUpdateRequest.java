package com.codeit.hrbank.dto.request;

import com.codeit.hrbank.entity.type.EmployeeStatus;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 직원 수정 요청. 모든 항목은 선택이며, 값이 없으면(null) 기존 값을 유지한다.
 * 값을 보낼 때는 공백만으로 이루어질 수 없다.
 */
public record EmployeeUpdateRequest(
        @Size(max = 50) @Pattern(regexp = ".*\\S.*", message = "공백만 입력할 수 없습니다.")
        String name,
        @Email @Size(max = 255) @Pattern(regexp = ".*\\S.*", message = "공백만 입력할 수 없습니다.")
        String email,
        Long departmentId,
        @Size(max = 50) @Pattern(regexp = ".*\\S.*", message = "공백만 입력할 수 없습니다.")
        String position,
        LocalDate hireDate,
        EmployeeStatus status,
        @Size(max = 500)
        String memo
) {
}
