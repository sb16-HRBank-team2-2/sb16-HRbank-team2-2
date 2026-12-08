package com.codeit.hrbank.service;

import com.codeit.hrbank.dto.request.DepartmentCreateRequest;
import com.codeit.hrbank.dto.response.DepartmentCreateResponse;
import com.codeit.hrbank.repository.DepartmentRepository;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DepartmentServiceImpl implements DepartmentService {

    private final DepartmentRepository departmentRepository;

    @Override
    public DepartmentCreateResponse create(DepartmentCreateRequest req) {

    }
}
