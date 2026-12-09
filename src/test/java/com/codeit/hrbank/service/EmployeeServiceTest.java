package com.codeit.hrbank.service;

import com.codeit.hrbank.dto.request.EmployeeCreateRequest;
import com.codeit.hrbank.entity.Department;
import com.codeit.hrbank.entity.Employee;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.repository.EmployeeRepository;
import com.codeit.hrbank.service.basic.BasicEmployeeService;
import com.codeit.hrbank.mapper.EmployeeMapper;
import com.codeit.hrbank.repository.DepartmentRepository;
import com.codeit.hrbank.repository.StoredFileRepository;
import com.codeit.hrbank.storage.FileStorage;


import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmployeeServiceTest {

    private final EmployeeRepository employeeRepository = mock(EmployeeRepository.class);
    private final DepartmentRepository departmentRepository = mock(DepartmentRepository.class);

    private final BasicEmployeeService basicEmployeeService = new BasicEmployeeService(
            employeeRepository,
            departmentRepository,
            mock(FileStorage.class),
            mock(StoredFileRepository.class),
            mock(EmployeeMapper.class)
    );

    @Test
    void 이메일_중복_검증_성공() {
        String email = "test@gmail.com";

        when(employeeRepository.existsByEmail(email))
                .thenReturn(false);

        assertDoesNotThrow(() ->
                basicEmployeeService.validateDuplicateEmail(email));
    }

    @Test
    void 이메일_중복_검증_실패() {
        String email = "test@gmail.com";

        when(employeeRepository.existsByEmail(email))
                .thenReturn(true);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> basicEmployeeService.validateDuplicateEmail(email)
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
        String result = basicEmployeeService.generateEmployeeNumber(hireDate);

        // then
        assertEquals("EMP-2026-001", result);
    }

    @Test
    void 프로필_없이_직원_등록_성공() {
        LocalDate hireDate = LocalDate.of(2026, 12, 8);
        EmployeeCreateRequest request = new EmployeeCreateRequest(
                "홍길동", "test@gmail.com", 1L, "개발자", hireDate, null
        );
        Department department = new Department("개발팀", "백엔드 개발", hireDate);

        when(employeeRepository.existsByEmail(request.email())).thenReturn(false);
        when(departmentRepository.findById(request.departmentId()))
                .thenReturn(Optional.of(department));
        when(employeeRepository.nextEmployeeNumber()).thenReturn(1L);
        when(employeeRepository.save(any(Employee.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        basicEmployeeService.create(request, null);

        ArgumentCaptor<Employee> captor = ArgumentCaptor.forClass(Employee.class);
        verify(employeeRepository).save(captor.capture());

        Employee saved = captor.getValue();
        assertEquals("홍길동", saved.getName());
        assertEquals("test@gmail.com", saved.getEmail());
        assertEquals("EMP-2026-001", saved.getEmployeeNumber());
        assertSame(department, saved.getDepartment());
        assertNull(saved.getStoredFile());
    }
}