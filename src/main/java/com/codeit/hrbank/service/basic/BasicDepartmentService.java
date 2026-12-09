package com.codeit.hrbank.service.basic;

import com.codeit.hrbank.dto.request.DepartmentCreateRequest;
import com.codeit.hrbank.dto.request.DepartmentUpdateRequest;
import com.codeit.hrbank.dto.response.DepartmentDto;
import com.codeit.hrbank.entity.Department;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.mapper.DepartmentMapper;
import com.codeit.hrbank.repository.DepartmentRepository;
import com.codeit.hrbank.repository.EmployeeRepository;
import com.codeit.hrbank.service.DepartmentService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BasicDepartmentService implements DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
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

    @Override
    @Transactional
    public void delete(Long id) {
        if (!departmentRepository.existsById(id)) {
            throw new BusinessException(ErrorCode.DEPARTMENT_NOT_FOUND);
        }

        if (employeeRepository.existsByDepartmentId(id)) {
            throw new BusinessException(ErrorCode.DEPARTMENT_HAS_EMPLOYEES);
        }
        departmentRepository.deleteById(id);
    }

    @Override
    @Transactional
    public DepartmentDto update(Long id, DepartmentUpdateRequest req) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.DEPARTMENT_NOT_FOUND));

        if (departmentRepository.existsByNameAndIdNot(req.name(), id)) {
            throw new BusinessException(ErrorCode.DUPLICATE_DEPARTMENT_NAME);
        }

        department.update(req.name(), req.description(), req.establishedDate());
        departmentRepository.save(department);
        long employeeCount = employeeRepository.countByDepartmentId(id);
        return departmentMapper.toResponse(department, employeeCount);
    }

    @Override
    public DepartmentDto find(Long id) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.DEPARTMENT_NOT_FOUND));

        long employeeCount = employeeRepository.countByDepartmentId(id);
        return departmentMapper.toResponse(department, employeeCount);
    }
}
