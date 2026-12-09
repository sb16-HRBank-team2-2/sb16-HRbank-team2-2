package com.codeit.hrbank.service;

import com.codeit.hrbank.dto.request.DepartmentCreateRequest;
import com.codeit.hrbank.dto.response.DepartmentDto;

public interface DepartmentService {

    DepartmentDto create(DepartmentCreateRequest req);

    void delete(Long id);

    DepartmentDto find(Long id);
}
