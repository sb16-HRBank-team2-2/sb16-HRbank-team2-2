package com.codeit.hrbank.service;

import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.repository.EmployeeRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmployeeServiceTest {

    private final EmployeeRepository employeeRepository =
            mock(EmployeeRepository.class);

    private final EmployeeService employeeService =
            new EmployeeService(employeeRepository);

    @Test
    void 이메일_중복_검증_성공() {
        String email = "test@gmail.com";

        when(employeeRepository.existsByEmail(email))
                .thenReturn(false);

        assertDoesNotThrow(() ->
                employeeService.validateDuplicateEmail(email));
    }

    @Test
    void 이메일_중복_검증_실패() {
        String email = "test@gmail.com";

        when(employeeRepository.existsByEmail(email))
                .thenReturn(true);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> employeeService.validateDuplicateEmail(email)
        );

        assertEquals(ErrorCode.DUPLICATE_EMAIL,
                exception.getErrorCode());
    }
}