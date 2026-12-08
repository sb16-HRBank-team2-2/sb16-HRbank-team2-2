package com.codeit.hrbank.service;

import com.codeit.hrbank.entity.Employee;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.repository.EmployeeRepository;

import org.springframework.stereotype.Service;

import java.time.LocalDate;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;

    public void validateDuplicateEmail (String email) {
        if (employeeRepository.existsByEmail(email)) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }
    }

    public String generateEmployeeNumber(LocalDate hireDate) {
        Long sequence = employeeRepository.nextEmployeeNumber();
        return String.format("EMP-%d-%03d", hireDate.getYear(), sequence);
    }
}
