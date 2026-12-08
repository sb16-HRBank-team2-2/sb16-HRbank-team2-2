package com.codeit.hrbank.service;

import com.codeit.hrbank.dto.request.DepartmentCreateRequest;
import com.codeit.hrbank.dto.response.DepartmentDto;
import com.codeit.hrbank.entity.Department;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.mapper.DepartmentMapper;
import com.codeit.hrbank.repository.DepartmentRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DepartmentServiceImpl implements DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final DepartmentMapper departmentMapper;

    @Override
    @Transactional
    public DepartmentDto create(DepartmentCreateRequest req) {
        Department department = departmentMapper.toEntity(req);
        if (departmentRepository.existsByName(department.getName())) {
            throw new BusinessException(ErrorCode.DUPLICATE_DEPARTMENT_NAME);
        }
        departmentRepository.save(department);
        return departmentMapper.toResponse(department);
    }
}
