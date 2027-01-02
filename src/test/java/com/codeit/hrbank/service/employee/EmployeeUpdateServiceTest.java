package com.codeit.hrbank.service.employee;

import com.codeit.hrbank.dto.request.EmployeeUpdateRequest;
import com.codeit.hrbank.entity.Department;
import com.codeit.hrbank.entity.Employee;
import com.codeit.hrbank.entity.type.ChangeLogType;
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
import com.codeit.hrbank.util.EmployeeDiffCalculator.Snapshot;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class EmployeeUpdateServiceTest {

    private static final String IP = "203.0.113.7";

    private final EmployeeRepository employeeRepository = mock(EmployeeRepository.class);
    private final DepartmentRepository departmentRepository = mock(DepartmentRepository.class);
    private final ChangeLogService changeLogService = mock(ChangeLogService.class);

    private final BasicEmployeeService basicEmployeeService = new BasicEmployeeService(
            employeeRepository,
            departmentRepository,
            mock(StoredFileService.class),
            mock(StoredFileRepository.class),
            mock(EmployeeMapper.class),
            changeLogService, new com.codeit.hrbank.util.ProfileImageValidator()
    );

    private Department department(String name) {
        Department department = mock(Department.class);
        given(department.getName()).willReturn(name);
        return department;
    }

    private Employee givenEmployee() {
        Department department = department("개발팀");
        Employee employee = new Employee("김철수", "kim@hrbank.com", "EMP-260001", department, "사원",
                LocalDate.of(2026, 3, 2), null);
        given(employeeRepository.findByIdForUpdate(1L)).willReturn(Optional.of(employee));
        return employee;
    }

    private EmployeeUpdateRequest request(String email, Long departmentId, String position,
                                          EmployeeStatus status, String memo) {
        return new EmployeeUpdateRequest(null, email, departmentId, position, null, status, memo);
    }

    private Snapshot[] recordedSnapshots() {
        ArgumentCaptor<Snapshot> before = ArgumentCaptor.forClass(Snapshot.class);
        ArgumentCaptor<Snapshot> after = ArgumentCaptor.forClass(Snapshot.class);
        verify(changeLogService).record(eq(ChangeLogType.UPDATED), before.capture(),
                after.capture(), any(), eq(IP));
        return new Snapshot[] {before.getValue(), after.getValue()};
    }

    @Test
    @DisplayName("직함을 수정하면 변경되고 수정 전후로 이력을 기록한다")
    void updatePositionAndRecordChangeLog() {
        // given
        Employee employee = givenEmployee();

        // when
        basicEmployeeService.update(1L, request(null, null, "대리", null, "승진"), null, IP);

        // then
        assertEquals("대리", employee.getPosition());
        Snapshot[] snapshots = recordedSnapshots();
        assertEquals("사원", snapshots[0].position());
        assertEquals("대리", snapshots[1].position());
        verify(changeLogService).record(eq(ChangeLogType.UPDATED), any(), any(), eq("승진"), eq(IP));
    }

    @Test
    @DisplayName("값이 없는 항목은 기존 값을 유지한다")
    void keepsExistingValuesForMissingFields() {
        // given
        Employee employee = givenEmployee();

        // when
        basicEmployeeService.update(1L, request(null, null, null, null, null), null, IP);

        // then
        assertEquals("김철수", employee.getName());
        assertEquals("kim@hrbank.com", employee.getEmail());
        assertEquals("사원", employee.getPosition());
        Snapshot[] snapshots = recordedSnapshots();
        assertEquals(snapshots[0], snapshots[1]);
    }

    @Test
    @DisplayName("다른 직원이 쓰는 이메일로 바꾸면 DUPLICATE_EMAIL 예외가 발생하고 이력을 남기지 않는다")
    void updateWithEmailOfAnotherEmployee() {
        // given
        givenEmployee();
        given(employeeRepository.existsByEmail("lee@hrbank.com")).willReturn(true);

        // when & then
        BusinessException ex = assertThrows(BusinessException.class, () ->
                basicEmployeeService.update(1L, request("lee@hrbank.com", null, null, null, null), null, IP));

        assertEquals(ErrorCode.DUPLICATE_EMAIL, ex.getErrorCode());
        verify(changeLogService, never()).record(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("자기 이메일을 그대로 보내면 중복 검사를 하지 않는다")
    void skipsDuplicateCheckForOwnEmail() {
        // given
        givenEmployee();

        // when
        basicEmployeeService.update(1L, request("kim@hrbank.com", null, null, null, null), null, IP);

        // then
        verify(employeeRepository, never()).existsByEmail(anyString());
    }

    @Test
    @DisplayName("없는 직원을 수정하면 EMPLOYEE_NOT_FOUND 예외가 발생한다")
    void updateWithMissingEmployee() {
        // given
        given(employeeRepository.findByIdForUpdate(99L)).willReturn(Optional.empty());

        // when & then
        BusinessException ex = assertThrows(BusinessException.class, () ->
                basicEmployeeService.update(99L, request(null, null, "대리", null, null), null, IP));

        assertEquals(ErrorCode.EMPLOYEE_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    @DisplayName("부서를 바꾸면 새 부서로 변경되고 없는 부서면 DEPARTMENT_NOT_FOUND 예외가 발생한다")
    void updateDepartment() {
        // given
        givenEmployee();
        Department planning = department("기획팀");
        given(departmentRepository.findById(2L)).willReturn(Optional.of(planning));
        given(departmentRepository.findById(99L)).willReturn(Optional.empty());

        // when & then
        basicEmployeeService.update(1L, request(null, 2L, null, null, null), null, IP);
        assertEquals("기획팀", recordedSnapshots()[1].department());

        BusinessException ex = assertThrows(BusinessException.class, () ->
                basicEmployeeService.update(1L, request(null, 99L, null, null, null), null, IP));
        assertEquals(ErrorCode.DEPARTMENT_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    @DisplayName("퇴사로 바꾸면 퇴사일을 기록한다")
    void recordsResignedDateWhenResigned() {
        // given
        Employee employee = givenEmployee();

        // when
        basicEmployeeService.update(1L, request(null, null, null, EmployeeStatus.RESIGNED, null), null, IP);

        // then
        assertEquals(EmployeeStatus.RESIGNED, employee.getStatus());
        assertEquals(LocalDate.now(), employee.getResignedAt());
    }

    @Test
    @DisplayName("퇴사한 직원을 다른 상태로 바꾸면 INVALID_EMPLOYEE_STATUS 예외가 발생하고 퇴사일은 유지된다")
    void updateResignedEmployeeToOtherStatus() {
        // given
        Employee employee = givenEmployee();
        basicEmployeeService.update(1L, request(null, null, null, EmployeeStatus.RESIGNED, null), null, IP);
        LocalDate resignedAt = employee.getResignedAt();

        // when & then
        BusinessException ex = assertThrows(BusinessException.class, () ->
                basicEmployeeService.update(1L, request(null, null, null, EmployeeStatus.ACTIVE, null), null, IP));

        assertEquals(ErrorCode.INVALID_EMPLOYEE_STATUS, ex.getErrorCode());
        assertEquals(EmployeeStatus.RESIGNED, employee.getStatus());
        assertEquals(resignedAt, employee.getResignedAt());
    }
}
