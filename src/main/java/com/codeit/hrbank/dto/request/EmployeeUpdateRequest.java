package com.codeit.hrbank.dto.request;

import com.codeit.hrbank.dto.request.validation.NullOrNotBlank;
import com.codeit.hrbank.entity.type.EmployeeStatus;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/**
 * 직원 수정 요청. 모든 항목은 선택이며, 값이 없으면(null) 기존 값을 유지한다.
 * 이름, 이메일, 직함은 값을 보낼 때 공백만으로 이루어지거나 줄바꿈을 포함할 수 없다.
 */
public record EmployeeUpdateRequest(
        @Size(max = 50) @NullOrNotBlank
        String name,
        @Email @Size(max = 255) @NullOrNotBlank
        String email,
        Long departmentId,
        @Size(max = 50) @NullOrNotBlank
        String position,
        LocalDate hireDate,
        EmployeeStatus status,
        @Size(max = 500)
        String memo
) {
}
