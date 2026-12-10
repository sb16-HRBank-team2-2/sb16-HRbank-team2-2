package com.codeit.hrbank.service;

import com.codeit.hrbank.dto.request.EmployeeCreateRequest;
import com.codeit.hrbank.dto.request.EmployeeUpdateRequest;
import com.codeit.hrbank.dto.response.EmployeeDto;

import org.springframework.web.multipart.MultipartFile;

public interface EmployeeService {
    EmployeeDto create(EmployeeCreateRequest request, MultipartFile profile, String ipAddress);

    EmployeeDto get(Long id);

    EmployeeDto update(Long id, EmployeeUpdateRequest request, String ipAddress);

    void delete(Long id, String ipAddress);
}
