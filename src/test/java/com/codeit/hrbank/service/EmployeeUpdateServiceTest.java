package com.codeit.hrbank.service;

import com.codeit.hrbank.dto.request.EmployeeUpdateRequest;
import com.codeit.hrbank.entity.Department;
import com.codeit.hrbank.entity.Employee;
import com.codeit.hrbank.entity.StoredFile;
import com.codeit.hrbank.entity.type.ChangeLogType;
import com.codeit.hrbank.entity.type.EmployeeStatus;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.mapper.EmployeeMapper;
import com.codeit.hrbank.repository.DepartmentRepository;
import com.codeit.hrbank.repository.EmployeeRepository;
import com.codeit.hrbank.repository.StoredFileRepository;
import com.codeit.hrbank.service.basic.BasicEmployeeService;
import com.codeit.hrbank.storage.FileStorage;
import com.codeit.hrbank.util.EmployeeDiffCalculator.Snapshot;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EmployeeUpdateServiceTest {

    private static final String IP = "203.0.113.7";

    private final EmployeeRepository employeeRepository = mock(EmployeeRepository.class);
    private final DepartmentRepository departmentRepository = mock(DepartmentRepository.class);
    private final FileStorage fileStorage = mock(FileStorage.class);
    private final StoredFileRepository storedFileRepository = mock(StoredFileRepository.class);
    private final ChangeLogService changeLogService = mock(ChangeLogService.class);

    private final BasicEmployeeService basicEmployeeService = new BasicEmployeeService(
            employeeRepository,
            departmentRepository,
            fileStorage,
            storedFileRepository,
            mock(EmployeeMapper.class),
            changeLogService
    );

    private Department department(String name) {
        Department department = mock(Department.class);
        when(department.getName()).thenReturn(name);
        return department;
    }

    private Employee employee(StoredFile profile) {
        Department department = department("개발팀");
        return new Employee("김철수", "kim@hrbank.com", "EMP-260001", department, "사원",
                LocalDate.of(2026, 3, 2), profile);
    }

    private Employee givenEmployee(StoredFile profile) {
        Employee employee = employee(profile);
        when(employeeRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(employee));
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

    private StoredFile profile(long id, String fileName, String storagePath) {
        StoredFile profile = new StoredFile(fileName, "image/png", 10L, storagePath,
                StoredFile.Purpose.PROFILE_IMAGE);
        ReflectionTestUtils.setField(profile, "id", id);
        return profile;
    }

    @Test
    void 직함_수정_시_변경되고_수정_전후로_이력을_기록한다() {
        Employee employee = givenEmployee(null);

        basicEmployeeService.update(1L, request(null, null, "대리", null, "승진"), null, IP);

        assertEquals("대리", employee.getPosition());
        Snapshot[] snapshots = recordedSnapshots();
        assertEquals("사원", snapshots[0].position());
        assertEquals("대리", snapshots[1].position());
        verify(changeLogService).record(eq(ChangeLogType.UPDATED), any(), any(), eq("승진"), eq(IP));
    }

    @Test
    void 값이_없는_항목은_기존_값을_유지한다() {
        Employee employee = givenEmployee(null);

        basicEmployeeService.update(1L, request(null, null, null, null, null), null, IP);

        assertEquals("김철수", employee.getName());
        assertEquals("kim@hrbank.com", employee.getEmail());
        assertEquals("사원", employee.getPosition());
        Snapshot[] snapshots = recordedSnapshots();
        assertEquals(snapshots[0], snapshots[1]);
    }

    @Test
    void 다른_직원이_쓰는_이메일로_바꾸면_예외가_발생하고_이력을_남기지_않는다() {
        givenEmployee(null);
        when(employeeRepository.existsByEmail("lee@hrbank.com")).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class, () ->
                basicEmployeeService.update(1L, request("lee@hrbank.com", null, null, null, null),
                        null, IP));

        assertEquals(ErrorCode.DUPLICATE_EMAIL, ex.getErrorCode());
        verify(changeLogService, never()).record(any(), any(), any(), any(), any());
    }

    @Test
    void 자기_이메일을_그대로_보내면_중복_검사를_하지_않는다() {
        givenEmployee(null);

        basicEmployeeService.update(1L, request("kim@hrbank.com", null, null, null, null), null, IP);

        verify(employeeRepository, never()).existsByEmail(anyString());
    }

    @Test
    void 없는_직원을_수정하면_EMPLOYEE_NOT_FOUND_예외가_발생한다() {
        when(employeeRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        BusinessException ex = assertThrows(BusinessException.class, () ->
                basicEmployeeService.update(99L, request(null, null, "대리", null, null), null, IP));

        assertEquals(ErrorCode.EMPLOYEE_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void 부서를_바꾸면_새_부서로_변경되고_없는_부서면_예외가_발생한다() {
        givenEmployee(null);
        Department planning = department("기획팀");
        when(departmentRepository.findById(2L)).thenReturn(Optional.of(planning));
        when(departmentRepository.findById(99L)).thenReturn(Optional.empty());

        basicEmployeeService.update(1L, request(null, 2L, null, null, null), null, IP);
        assertEquals("기획팀", recordedSnapshots()[1].department());

        BusinessException ex = assertThrows(BusinessException.class, () ->
                basicEmployeeService.update(1L, request(null, 99L, null, null, null), null, IP));
        assertEquals(ErrorCode.DEPARTMENT_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void 퇴사로_바꾸면_퇴사일이_기록된다() {
        Employee employee = givenEmployee(null);

        basicEmployeeService.update(1L, request(null, null, null, EmployeeStatus.RESIGNED, null), null, IP);

        assertEquals(EmployeeStatus.RESIGNED, employee.getStatus());
        assertEquals(LocalDate.now(), employee.getResignedAt());
    }

    @Test
    void 퇴사한_직원을_다른_상태로_바꾸면_INVALID_EMPLOYEE_STATUS_예외가_발생하고_퇴사일은_유지된다() {
        Employee employee = givenEmployee(null);
        basicEmployeeService.update(1L, request(null, null, null, EmployeeStatus.RESIGNED, null), null, IP);
        LocalDate resignedAt = employee.getResignedAt();

        BusinessException ex = assertThrows(BusinessException.class, () ->
                basicEmployeeService.update(1L, request(null, null, null, EmployeeStatus.ACTIVE, null),
                        null, IP));

        assertEquals(ErrorCode.INVALID_EMPLOYEE_STATUS, ex.getErrorCode());
        assertEquals(EmployeeStatus.RESIGNED, employee.getStatus());
        assertEquals(resignedAt, employee.getResignedAt());
    }

    @Test
    void 새_프로필이_오면_교체하고_기존_프로필을_삭제한다() throws Exception {
        StoredFile oldProfile = profile(10L, "old.png", "old-path");
        Employee employee = givenEmployee(oldProfile);
        when(storedFileRepository.save(any(StoredFile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        MockMultipartFile newProfile = new MockMultipartFile(
                "profile", "new.png", "image/png", new byte[] {1, 2, 3});

        basicEmployeeService.update(1L, request(null, null, null, null, null), newProfile, IP);

        verify(fileStorage).put(anyString(), any(InputStream.class));
        assertNotSame(oldProfile, employee.getStoredFile());
        assertEquals("new.png", employee.getStoredFile().getFileName());
        verify(storedFileRepository).delete(oldProfile);
        verify(fileStorage).delete("old-path");
    }

    @Test
    void 프로필만_교체해도_profileImageId_변경으로_이력을_남긴다() {
        givenEmployee(profile(10L, "old.png", "old-path"));
        when(storedFileRepository.save(any(StoredFile.class))).thenAnswer(invocation -> {
            StoredFile saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 11L);
            return saved;
        });
        MockMultipartFile newProfile = new MockMultipartFile(
                "profile", "new.png", "image/png", new byte[] {1, 2, 3});

        basicEmployeeService.update(1L, request(null, null, null, null, "사진 변경"), newProfile, IP);

        Snapshot[] snapshots = recordedSnapshots();
        assertEquals(10L, snapshots[0].profileImageId());
        assertEquals(11L, snapshots[1].profileImageId());
    }
}
