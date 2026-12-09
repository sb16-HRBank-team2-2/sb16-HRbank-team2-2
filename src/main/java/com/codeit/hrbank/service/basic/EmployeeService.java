package com.codeit.hrbank.service.basic;

import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.repository.EmployeeRepository;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Locale;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;

    public void validateDuplicateEmail(String email) {
        if (employeeRepository.existsByEmail(email)) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }
    }

    public String generateEmployeeNumber(LocalDate hireDate) {
        int year = hireDate.getYear() % 100;
        long sequence = employeeRepository.nextEmployeeNumber();
        return String.format(Locale.ROOT, "EMP-%02d%04d", year, sequence);
    }
}
