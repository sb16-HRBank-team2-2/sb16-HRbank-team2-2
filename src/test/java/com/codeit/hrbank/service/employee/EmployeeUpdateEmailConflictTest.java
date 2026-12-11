package com.codeit.hrbank.service.employee;

import com.codeit.hrbank.dto.request.EmployeeUpdateRequest;
import com.codeit.hrbank.entity.Department;
import com.codeit.hrbank.entity.Employee;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.mapper.EmployeeMapper;
import com.codeit.hrbank.repository.DepartmentRepository;
import com.codeit.hrbank.repository.EmployeeRepository;
import com.codeit.hrbank.repository.StoredFileRepository;
import com.codeit.hrbank.service.ChangeLogService;
import com.codeit.hrbank.service.StoredFileService;
import com.codeit.hrbank.service.basic.BasicEmployeeService;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Optional;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EmployeeUpdateEmailConflictTest {

    private static final String IP = "203.0.113.7";

    private final EmployeeRepository employeeRepository = mock(EmployeeRepository.class);
    private final ChangeLogService changeLogService = mock(ChangeLogService.class);

    private final BasicEmployeeService basicEmployeeService = new BasicEmployeeService(
            employeeRepository,
            mock(DepartmentRepository.class),
            mock(StoredFileService.class),
            mock(StoredFileRepository.class),
            mock(EmployeeMapper.class),
            changeLogService
    );

    private void givenEmployee() {
        Department department = mock(Department.class);
        when(department.getName()).thenReturn("개발팀");
        Employee employee = new Employee("김철수", "kim@hrbank.com", "EMP-260001", department, "사원",
                LocalDate.of(2026, 3, 2), null);
        when(employeeRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(employee));
    }

    private EmployeeUpdateRequest emailChange(String email) {
        return new EmployeeUpdateRequest(null, email, null, null, null, null, null);
    }

    private DataIntegrityViolationException violation(String constraintName) {
        ConstraintViolationException cause = new ConstraintViolationException(
                "unique violation", new SQLException("duplicate key"), constraintName);
        return new DataIntegrityViolationException("could not execute statement", cause);
    }

    @Test
    void 동시에_같은_이메일로_바꿔_고유_제약을_위반하면_DUPLICATE_EMAIL로_변환하고_이력을_남기지_않는다() {
        givenEmployee();
        doThrow(violation("employee_email_key")).when(employeeRepository).flush();

        BusinessException ex = assertThrows(BusinessException.class, () ->
                basicEmployeeService.update(1L, emailChange("lee@hrbank.com"), null, IP));

        assertEquals(ErrorCode.DUPLICATE_EMAIL, ex.getErrorCode());
        verify(changeLogService, never()).record(any(), any(), any(), any(), any());
    }

    @Test
    void 이메일이_아닌_무결성_오류는_그대로_전달한다() {
        givenEmployee();
        doThrow(violation("fk_employee_department")).when(employeeRepository).flush();

        assertThrows(DataIntegrityViolationException.class, () ->
                basicEmployeeService.update(1L, emailChange("lee@hrbank.com"), null, IP));
        verify(changeLogService, never()).record(any(), any(), any(), any(), any());
    }
}
