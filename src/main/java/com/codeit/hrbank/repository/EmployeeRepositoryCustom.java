package com.codeit.hrbank.repository;

import com.codeit.hrbank.dto.request.EmployeePageRequest;
import com.codeit.hrbank.dto.request.EmployeeSearchRequest;
import com.codeit.hrbank.entity.Employee;

import java.util.List;

public interface EmployeeRepositoryCustom {

    // 조건 검색
    List<Employee> search(EmployeeSearchRequest request);
    // 조건 + 페이지네이션 검색
    List<Employee> searchPage(EmployeeSearchRequest searchRequest,
                              EmployeePageRequest pageRequest);
    // 실제 가져온 결과
    long countBySearchConditions(EmployeeSearchRequest request);
}
