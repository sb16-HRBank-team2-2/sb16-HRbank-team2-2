package com.codeit.hrbank.service;

import com.codeit.hrbank.dto.response.EmployeeCountDto;
import java.time.LocalDate;
import java.util.List;

public interface EmployeeCountService {

    List<EmployeeCountDto> getTrend(LocalDate from, LocalDate to, EmployeeCountUnit unit);
}