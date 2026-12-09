package com.codeit.hrbank.dto.response;

import java.time.LocalDate;

public record EmployeeCountDto(
        LocalDate date, long count, long change, double changeRate) {

}