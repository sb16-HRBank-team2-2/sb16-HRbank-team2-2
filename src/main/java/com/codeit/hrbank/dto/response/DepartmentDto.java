package com.codeit.hrbank.dto.response;

import java.time.LocalDate;

public record DepartmentDto(
        Long id,
        String name,
        String description,
        LocalDate establishedDate,
        long employeeCount
) {
}