package com.codeit.hrbank.dto.request;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EmployeeCreateRequest(
        @NotBlank @Size(max = 50)
        String name,
        @NotBlank @Email @Size(max = 255)
        String email,
        @NotNull
        Long departmentId,
        @NotBlank @Size(max = 50)
        String position,
        @NotNull
        LocalDate hireDate,
        @Size(max = 500)
        String memo
) {
}
