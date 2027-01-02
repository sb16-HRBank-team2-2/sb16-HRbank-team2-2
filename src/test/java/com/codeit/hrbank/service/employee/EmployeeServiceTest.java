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
import org.junit.jupiter.api.DisplayName;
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
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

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
            changeLogService, new com.codeit.hrbank.util.ProfileImageValidator()
    );

    @Test
    @DisplayName("중복되지 않은 이메일이면 예외 없이 검증을 통과한다")
    void validateDuplicateEmailWithUniqueEmail() {
        // given
        String email = "test@gmail.com";
        given(employeeRepository.existsByEmail(email)).willReturn(false);

        // when & then
        assertDoesNotThrow(() -> basicEmployeeService.validateDuplicateEmail(email));
    }

    @Test
    @DisplayName("이미 존재하는 이메일이면 DUPLICATE_EMAIL 예외가 발생한다")
    void validateDuplicateEmailWithExistingEmail() {
        // given
        String email = "test@gmail.com";
        given(employeeRepository.existsByEmail(email)).willReturn(true);

        // when & then
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> basicEmployeeService.validateDuplicateEmail(email)
        );

        assertEquals(ErrorCode.DUPLICATE_EMAIL, exception.getErrorCode());
    }

    @Test
    @DisplayName("입사 연도와 시퀀스 값으로 사원번호를 생성한다")
    void generateEmployeeNumber() {
        // given
        LocalDate hireDate = LocalDate.of(2026, 12, 8);
        given(employeeRepository.nextEmployeeNumber()).willReturn(1L);

        // when
        String result = basicEmployeeService.generateEmployeeNumber(hireDate);

        // then
        assertEquals("EMP-260001", result);
    }

    @Test
    @DisplayName("프로필 없이 직원을 등록하고 등록 이력을 남긴다")
    void createWithoutProfile() {
        // given
        LocalDate hireDate = LocalDate.of(2026, 12, 8);
        String ipAddress = "192.0.2.10";
        EmployeeCreateRequest request = new EmployeeCreateRequest(
                "홍길동", "test@gmail.com", 1L, "개발자", hireDate, "신규 입사"
        );
        Department department = new Department("개발팀", "백엔드 개발", hireDate);

        given(employeeRepository.existsByEmail(request.email())).willReturn(false);
        given(departmentRepository.findById(request.departmentId()))
                .willReturn(Optional.of(department));
        given(employeeRepository.nextEmployeeNumber()).willReturn(1L);
        given(employeeRepository.save(any(Employee.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        // when
        basicEmployeeService.create(request, null, ipAddress);

        // then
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
    @DisplayName("직원 등록이 롤백되면 저장한 프로필을 삭제한다")
    void createDeletesSavedProfileOnRollback() throws Exception {
        // given
        LocalDate hireDate = LocalDate.of(2026, 12, 8);
        String ipAddress = "192.0.2.10";
        EmployeeCreateRequest request = new EmployeeCreateRequest(
                "홍길동", "test@gmail.com", 1L, "개발자", hireDate, null
        );
        Department department = new Department("개발팀", "백엔드 개발", hireDate);
        MockMultipartFile profile = new MockMultipartFile(
                "profile", "profile.png", "image/png", com.codeit.hrbank.support.TestProfileImages.png("rollback")
        );

        given(departmentRepository.findById(request.departmentId()))
                .willReturn(Optional.of(department));
        given(employeeRepository.nextEmployeeNumber()).willReturn(1L);
        Long profileId = 1L;
        StoredFile savedProfile = mock(StoredFile.class);
        given(savedProfile.getId()).willReturn(profileId);
        given(storedFileRepository.save(any(StoredFile.class))).willReturn(savedProfile);
        given(storedFileRepository.getReferenceById(profileId)).willReturn(savedProfile);
        given(employeeRepository.save(any(Employee.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        // 사진과 직원 정보 저장을 거친 뒤, 이력 저장에서 실패하게 한다.
        willThrow(new IllegalStateException("이력 저장 실패"))
                .given(changeLogService)
                .record(eq(ChangeLogType.CREATED), isNull(), any(Snapshot.class),
                        isNull(), eq(ipAddress));

        // when & then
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
