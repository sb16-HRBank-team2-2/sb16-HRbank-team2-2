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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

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
            changeLogService, new com.codeit.hrbank.util.ProfileImageValidator()
    );

    private void givenEmployee() {
        Department department = mock(Department.class);
        given(department.getName()).willReturn("개발팀");
        Employee employee = new Employee("김철수", "kim@hrbank.com", "EMP-260001", department, "사원",
                LocalDate.of(2026, 3, 2), null);
        given(employeeRepository.findByIdForUpdate(1L)).willReturn(Optional.of(employee));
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
    @DisplayName("동시에 같은 이메일로 바꿔 고유 제약을 위반하면 DUPLICATE_EMAIL로 변환하고 이력을 남기지 않는다")
    void updateWithConcurrentDuplicateEmail() {
        // given
        givenEmployee();
        willThrow(violation("employee_email_key")).given(employeeRepository).flush();

        // when & then
        BusinessException ex = assertThrows(BusinessException.class, () ->
                basicEmployeeService.update(1L, emailChange("lee@hrbank.com"), null, IP));

        assertEquals(ErrorCode.DUPLICATE_EMAIL, ex.getErrorCode());
        verify(changeLogService, never()).record(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("이메일이 아닌 무결성 오류는 그대로 전달한다")
    void rethrowsNonEmailIntegrityViolation() {
        // given
        givenEmployee();
        willThrow(violation("fk_employee_department")).given(employeeRepository).flush();

        // when & then
        assertThrows(DataIntegrityViolationException.class, () ->
                basicEmployeeService.update(1L, emailChange("lee@hrbank.com"), null, IP));
        verify(changeLogService, never()).record(any(), any(), any(), any(), any());
    }
}
