package com.codeit.hrbank.dto.request;

import java.time.LocalDate;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;

public record DepartmentCreateRequest(
        @NotBlank @Max(100) String name,
        @Max(500) String description,
        @NotBlank LocalDate establishedDate
) {

}
