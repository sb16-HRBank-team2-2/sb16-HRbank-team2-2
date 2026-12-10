package com.codeit.hrbank.dto.request;

import com.codeit.hrbank.entity.type.EmployeeStatus;

import java.time.LocalDate;

public record EmployeeSearchRequest(
        String nameOrEmail,
        String employeeNumber,
        String departmentName,
        String position,
        LocalDate hireDateFrom,
        LocalDate hireDateTo,
        EmployeeStatus status
) {
}
