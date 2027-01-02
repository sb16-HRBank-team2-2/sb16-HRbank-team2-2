package com.codeit.hrbank.service.employee;

import com.codeit.hrbank.dto.response.EmployeeDto;
import com.codeit.hrbank.entity.Department;
import com.codeit.hrbank.entity.Employee;
import com.codeit.hrbank.entity.type.EmployeeStatus;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.mapper.EmployeeMapper;
import com.codeit.hrbank.repository.DepartmentRepository;
import com.codeit.hrbank.repository.EmployeeRepository;
import com.codeit.hrbank.repository.StoredFileRepository;
import com.codeit.hrbank.service.ChangeLogService;
import com.codeit.hrbank.service.StoredFileService;
import com.codeit.hrbank.service.basic.BasicEmployeeService;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class EmployeeServiceGetTest {

    private final EmployeeRepository employeeRepository = mock(EmployeeRepository.class);
    private final EmployeeMapper employeeMapper = mock(EmployeeMapper.class);

    private final BasicEmployeeService basicEmployeeService = new BasicEmployeeService(
            employeeRepository,
            mock(DepartmentRepository.class),
            mock(StoredFileService.class),
            mock(StoredFileRepository.class),
            employeeMapper,
            mock(ChangeLogService.class), new com.codeit.hrbank.util.ProfileImageValidator()
    );

    @Test
    @DisplayName("직원 ID로 조회하면 매퍼가 변환한 직원 상세 DTO를 반환한다")
    void getEmployee() {
        // given
        Long id = 1L;
        LocalDate hireDate = LocalDate.of(2026, 12, 8);
        Department department = new Department("개발팀", "백엔드 개발", hireDate);
        Employee employee = new Employee(
                "홍길동", "test@gmail.com", "EMP-260001", department, "개발자", hireDate, null
        );
        EmployeeDto expected = new EmployeeDto(
                id, "홍길동", "test@gmail.com", "EMP-260001", 10L, "개발팀",
                "개발자", hireDate, EmployeeStatus.ACTIVE, null
        );

        given(employeeRepository.findById(id)).willReturn(Optional.of(employee));
        given(employeeMapper.toDto(employee)).willReturn(expected);

        // when
        EmployeeDto result = basicEmployeeService.get(id);

        // then
        assertSame(expected, result);
        verify(employeeRepository).findById(id);
        verify(employeeMapper).toDto(employee);
    }

    @Test
    @DisplayName("존재하지 않는 직원을 조회하면 EMPLOYEE_NOT_FOUND 예외가 발생하고 DTO로 변환하지 않는다")
    void getWithMissingEmployee() {
        // given
        Long id = 999L;
        given(employeeRepository.findById(id)).willReturn(Optional.empty());

        // when & then
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> basicEmployeeService.get(id)
        );
        assertEquals(ErrorCode.EMPLOYEE_NOT_FOUND, exception.getErrorCode());
        verify(employeeRepository).findById(id);
        verify(employeeMapper, never()).toDto(any());
    }
}
