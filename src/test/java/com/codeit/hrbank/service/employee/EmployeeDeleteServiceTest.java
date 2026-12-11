package com.codeit.hrbank.service.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.codeit.hrbank.entity.Department;
import com.codeit.hrbank.entity.Employee;
import com.codeit.hrbank.entity.StoredFile;
import com.codeit.hrbank.entity.type.ChangeLogType;
import com.codeit.hrbank.exception.BusinessException;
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
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.test.util.ReflectionTestUtils;

class EmployeeDeleteServiceTest {

    private EmployeeRepository employeeRepository;
    private StoredFileService storedFileService;
    private ChangeLogService changeLogService;
    private BasicEmployeeService service;

    @BeforeEach
    void setUp() {
        employeeRepository = mock(EmployeeRepository.class);
        storedFileService = mock(StoredFileService.class);
        changeLogService = mock(ChangeLogService.class);
        service = new BasicEmployeeService(
                employeeRepository,
                mock(DepartmentRepository.class),
                storedFileService,
                mock(StoredFileRepository.class),
                mock(EmployeeMapper.class),
                changeLogService
        );
    }

    @Test
    @DisplayName("삭제 전 스냅샷으로 DELETED 이력을 남기고, 직원을 지운 뒤 프로필 파일을 지운다")
    void deleteWithProfile() {
        StoredFile profile = new StoredFile("profile.png", "image/png", 10L,
                UUID.randomUUID().toString(), StoredFile.Purpose.PROFILE_IMAGE);
        ReflectionTestUtils.setField(profile, "id", 10L);
        Employee employee = employee(profile);
        when(employeeRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(employee));

        service.delete(1L, "10.0.0.1");

        ArgumentCaptor<Snapshot> before = ArgumentCaptor.forClass(Snapshot.class);
        InOrder inOrder = inOrder(changeLogService, employeeRepository, storedFileService);
        inOrder.verify(changeLogService).record(eq(ChangeLogType.DELETED), before.capture(),
                isNull(), isNull(), eq("10.0.0.1"));
        inOrder.verify(employeeRepository).delete(employee);
        inOrder.verify(storedFileService).delete(10L);

        assertThat(before.getValue().name()).isEqualTo("김철수");
        assertThat(before.getValue().employeeNumber()).isEqualTo("EMP-250001");
    }

    @Test
    @DisplayName("프로필이 없는 직원은 파일 삭제를 호출하지 않는다")
    void deleteWithoutProfile() {
        Employee employee = employee(null);
        when(employeeRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(employee));

        service.delete(1L, "10.0.0.1");

        verify(employeeRepository).delete(employee);
        verify(storedFileService, never()).delete(anyLong());
    }

    @Test
    @DisplayName("없는 직원이면 예외를 던지고 이력, 삭제, 파일 정리를 하지 않는다")
    void deleteNotFound() {
        when(employeeRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(99L, "10.0.0.1"))
                .isInstanceOf(BusinessException.class);

        verify(employeeRepository, never()).delete(any());
        verifyNoInteractions(changeLogService, storedFileService);
    }

    private static Employee employee(StoredFile profile) {
        return new Employee(
                "김철수",
                "kim.cs@hrbank.com",
                "EMP-250001",
                mock(Department.class),
                "대리",
                LocalDate.of(2025, 1, 2),
                profile
        );
    }
}
