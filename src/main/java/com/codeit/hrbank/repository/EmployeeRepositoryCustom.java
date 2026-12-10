package com.codeit.hrbank.repository;

import com.codeit.hrbank.dto.request.EmployeePageRequest;
import com.codeit.hrbank.dto.request.EmployeeSearchRequest;
import com.codeit.hrbank.entity.Employee;

import java.util.List;

public interface EmployeeRepositoryCustom {

    List<Employee> search(EmployeeSearchRequest request);

    List<Employee> searchPage(EmployeeSearchRequest searchRequest,
                              EmployeePageRequest pageRequest);
}
