package com.codeit.hrbank.service;

import com.codeit.hrbank.dto.response.EmployeeCountDto;
import com.codeit.hrbank.dto.response.EmployeeDistributionDto;
import com.codeit.hrbank.entity.type.EmployeeStatus;

import java.time.LocalDate;
import java.util.List;

public interface EmployeeCountService {

    long countEmployees(EmployeeStatus status, LocalDate fromDate, LocalDate toDate);

    List<EmployeeDistributionDto> getDistribution(String groupBy, EmployeeStatus status);

    List<EmployeeCountDto> getTrend(LocalDate from, LocalDate to, EmployeeCountUnit unit);
}