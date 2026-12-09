package com.codeit.hrbank.service;

import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.repository.EmployeeRepository;
import com.codeit.hrbank.service.basic.EmployeeService;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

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


    @Test
    void 사원번호_생성_성공() {
        // given
        LocalDate hireDate = LocalDate.of(2026, 12, 8);
        when(employeeRepository.nextEmployeeNumber()).thenReturn(1L);

        // when
        String result = employeeService.generateEmployeeNumber(hireDate);

        // then
        assertEquals("EMP-260001", result);
    }
}