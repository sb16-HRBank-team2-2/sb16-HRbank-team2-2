package com.codeit.hrbank.service.employee;

import com.codeit.hrbank.dto.request.EmployeeCreateRequest;
import com.codeit.hrbank.entity.Department;
import com.codeit.hrbank.entity.Employee;
import com.codeit.hrbank.entity.StoredFile;
import com.codeit.hrbank.entity.type.ChangeLogType;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.mapper.EmployeeMapper;
import com.codeit.hrbank.repository.DepartmentRepository;
import com.codeit.hrbank.repository.EmployeeRepository;
import com.codeit.hrbank.repository.StoredFileRepository;
import com.codeit.hrbank.service.ChangeLogService;
import com.codeit.hrbank.service.basic.BasicEmployeeService;
import com.codeit.hrbank.service.basic.BasicStoredFileService;
import com.codeit.hrbank.storage.FileStorage;
import com.codeit.hrbank.util.EmployeeDiffCalculator.Snapshot;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EmployeeServiceTest {

    private final EmployeeRepository employeeRepository = mock(EmployeeRepository.class);
    private final DepartmentRepository departmentRepository = mock(DepartmentRepository.class);
    private final ChangeLogService changeLogService = mock(ChangeLogService.class);
    private final FileStorage fileStorage = mock(FileStorage.class);
    private final StoredFileRepository storedFileRepository = mock(StoredFileRepository.class);

    private final BasicEmployeeService basicEmployeeService = new BasicEmployeeService(
            employeeRepository,
            departmentRepository,
            new BasicStoredFileService(fileStorage, storedFileRepository),
            storedFileRepository,
            mock(EmployeeMapper.class),
            changeLogService
    );

    @Test
    void 이메일_중복_검증_성공() {
        String email = "test@gmail.com";
        when(employeeRepository.existsByEmail(email)).thenReturn(false);

        assertDoesNotThrow(() -> basicEmployeeService.validateDuplicateEmail(email));
    }

    @Test
    void 이메일_중복_검증_실패() {
        String email = "test@gmail.com";
        when(employeeRepository.existsByEmail(email)).thenReturn(true);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> basicEmployeeService.validateDuplicateEmail(email)
        );

        assertEquals(ErrorCode.DUPLICATE_EMAIL, exception.getErrorCode());
    }

    @Test
    void 사원번호_생성_성공() {
        LocalDate hireDate = LocalDate.of(2026, 12, 8);
        when(employeeRepository.nextEmployeeNumber()).thenReturn(1L);

        String result = basicEmployeeService.generateEmployeeNumber(hireDate);

        assertEquals("EMP-260001", result);
    }

    @Test
    void 프로필_없이_직원을_등록하고_등록_이력을_남긴다() {
        LocalDate hireDate = LocalDate.of(2026, 12, 8);
        String ipAddress = "192.0.2.10";
        EmployeeCreateRequest request = new EmployeeCreateRequest(
                "홍길동", "test@gmail.com", 1L, "개발자", hireDate, "신규 입사"
        );
        Department department = new Department("개발팀", "백엔드 개발", hireDate);

        when(employeeRepository.existsByEmail(request.email())).thenReturn(false);
        when(departmentRepository.findById(request.departmentId()))
                .thenReturn(Optional.of(department));
        when(employeeRepository.nextEmployeeNumber()).thenReturn(1L);
        when(employeeRepository.save(any(Employee.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        basicEmployeeService.create(request, null, ipAddress);

        ArgumentCaptor<Employee> employeeCaptor = ArgumentCaptor.forClass(Employee.class);
        verify(employeeRepository).save(employeeCaptor.capture());

        Employee saved = employeeCaptor.getValue();
        assertEquals("홍길동", saved.getName());
        assertEquals("test@gmail.com", saved.getEmail());
        assertEquals("EMP-260001", saved.getEmployeeNumber());
        assertSame(department, saved.getDepartment());
        assertNull(saved.getStoredFile());

        ArgumentCaptor<Snapshot> snapshotCaptor = ArgumentCaptor.forClass(Snapshot.class);
        verify(changeLogService).record(
                eq(ChangeLogType.CREATED),
                isNull(),
                snapshotCaptor.capture(),
                eq(request.memo()),
                eq(ipAddress)
        );

        assertEquals(saved.getEmployeeNumber(), snapshotCaptor.getValue().employeeNumber());
    }

    @Test
    void 직원_등록이_롤백되면_저장한_프로필을_삭제한다() throws Exception {
        LocalDate hireDate = LocalDate.of(2026, 12, 8);
        String ipAddress = "192.0.2.10";
        EmployeeCreateRequest request = new EmployeeCreateRequest(
                "홍길동", "test@gmail.com", 1L, "개발자", hireDate, null
        );
        Department department = new Department("개발팀", "백엔드 개발", hireDate);
        MockMultipartFile profile = new MockMultipartFile(
                "profile", "profile.png", "image/png", new byte[] {1}
        );

        when(departmentRepository.findById(request.departmentId()))
                .thenReturn(Optional.of(department));
        when(employeeRepository.nextEmployeeNumber()).thenReturn(1L);
        Long profileId = 1L;
        StoredFile savedProfile = mock(StoredFile.class);
        when(savedProfile.getId()).thenReturn(profileId);
        when(storedFileRepository.save(any(StoredFile.class))).thenReturn(savedProfile);
        when(storedFileRepository.getReferenceById(profileId)).thenReturn(savedProfile);
        when(employeeRepository.save(any(Employee.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // 사진과 직원 정보 저장을 거친 뒤, 이력 저장에서 실패하게 한다.
        doThrow(new IllegalStateException("이력 저장 실패"))
                .when(changeLogService)
                .record(eq(ChangeLogType.CREATED), isNull(), any(Snapshot.class),
                        isNull(), eq(ipAddress));

        TransactionSynchronizationManager.initSynchronization();
        try {
            assertThrows(IllegalStateException.class,
                    () -> basicEmployeeService.create(request, profile, ipAddress));

            ArgumentCaptor<Employee> employeeCaptor = ArgumentCaptor.forClass(Employee.class);
            verify(employeeRepository).save(employeeCaptor.capture());
            assertSame(savedProfile, employeeCaptor.getValue().getStoredFile());

            // UUID로 만들어진 실제 저장 경로를 가져온다.
            ArgumentCaptor<String> pathCaptor = ArgumentCaptor.forClass(String.class);
            verify(fileStorage).put(pathCaptor.capture(), any());

            // Spring이 트랜잭션을 롤백한 뒤 콜백을 부르는 상황을 재현한다.
            for (TransactionSynchronization callback
                    : TransactionSynchronizationManager.getSynchronizations()) {
                callback.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
            }

            verify(fileStorage).delete(pathCaptor.getValue());
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
}