package com.codeit.hrbank.service;

import com.codeit.hrbank.dto.request.DepartmentCreateRequest;
import com.codeit.hrbank.dto.response.DepartmentCreateResponse;

public interface DepartmentService {

    public DepartmentCreateResponse create(DepartmentCreateRequest req);
}
