package com.codeit.hrbank.employee.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record EmployeeCreateRequest(
        @NotBlank(message = "이름은 필수 입력값입니다.")
        String name,

        @NotBlank(message = "이메일은 필수 입력값입니다.")
        @Email(message = "올바른 이메일 형식이어야 합니다.")
        String email,

        @NotBlank(message = "사번은 필수 입력값입니다.")
        String employeeNumber,

        @NotNull(message = "부서는 필수 선택값입니다.")
        Long departmentId,

        @NotBlank(message = "직급은 필수 입력값입니다.")
        String position,

        @NotNull(message = "입사일은 필수 입력값입니다.")
        LocalDate hireDate,

        Long profileImageId,
        String memo
) {
}