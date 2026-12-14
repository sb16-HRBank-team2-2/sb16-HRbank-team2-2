package com.codeit.hrbank.service.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.codeit.hrbank.entity.ChangeLog;
import com.codeit.hrbank.entity.Department;
import com.codeit.hrbank.entity.Employee;
import com.codeit.hrbank.entity.StoredFile;
import com.codeit.hrbank.entity.type.ChangeLogType;
import com.codeit.hrbank.mapper.ChangeLogMapper;
import com.codeit.hrbank.mapper.EmployeeMapper;
import com.codeit.hrbank.repository.ChangeLogRepository;
import com.codeit.hrbank.repository.DepartmentRepository;
import com.codeit.hrbank.repository.EmployeeRepository;
import com.codeit.hrbank.repository.StoredFileRepository;
import com.codeit.hrbank.service.EmployeeService;
import com.codeit.hrbank.service.basic.BasicChangeLogService;
import com.codeit.hrbank.service.basic.BasicEmployeeService;
import com.codeit.hrbank.service.basic.BasicStoredFileService;
import com.codeit.hrbank.storage.FileStorage;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 실제 트랜잭션과 H2 DB로 직원 삭제를 검증한다.
 * 커밋 후 파일 삭제(afterCommit)가 실행되도록 테스트 자체의 트랜잭션은 끈다.
 * 실제 디스크 입출력만 FileStorage mock으로 대신한다.
 */
@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=never"
})
@Import({BasicEmployeeService.class, BasicStoredFileService.class, BasicChangeLogService.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class EmployeeDeleteIntegrationTest {

    @Autowired
    private EmployeeService employeeService;
    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private DepartmentRepository departmentRepository;
    @Autowired
    private StoredFileRepository storedFileRepository;
    @Autowired
    private ChangeLogRepository changeLogRepository;

    @MockitoBean
    private FileStorage fileStorage;
    @MockitoBean
    private EmployeeMapper employeeMapper;
    @MockitoBean
    private ChangeLogMapper changeLogMapper;

    @AfterEach
    void cleanUp() {
        changeLogRepository.deleteAll();
        employeeRepository.deleteAll();
        storedFileRepository.deleteAll();
        departmentRepository.deleteAll();
    }

    @Test
    @DisplayName("프로필 있는 직원을 삭제하면 직원과 파일 정보가 지워지고, 커밋 후 실제 파일을 지우며 DELETED 이력을 남긴다")
    void deleteEmployeeWithProfile() throws IOException {
        // given
        String storagePath = UUID.randomUUID().toString();
        StoredFile profile = storedFileRepository.save(new StoredFile(
                "profile.png", "image/png", 10L, storagePath, StoredFile.Purpose.PROFILE_IMAGE));
        Employee employee = saveEmployee(profile);

        // when
        employeeService.delete(employee.getId(), "10.0.0.1");

        // then
        assertThat(employeeRepository.findById(employee.getId())).isEmpty();
        assertThat(storedFileRepository.findById(profile.getId())).isEmpty();
        verify(fileStorage).delete(storagePath);

        List<ChangeLog> logs = changeLogRepository.findAll();
        assertThat(logs).hasSize(1);
        assertThat(logs.get(0).getType()).isEqualTo(ChangeLogType.DELETED);
        assertThat(logs.get(0).getEmployeeNumber()).isEqualTo("EMP-250001");
        assertThat(logs.get(0).getIpAddress()).isEqualTo("10.0.0.1");
    }

    @Test
    @DisplayName("커밋 후 실제 파일 삭제가 실패해도 예외 없이 끝나고 직원 삭제는 유지된다")
    void fileDeleteFailureAfterCommitDoesNotFail() throws IOException {
        // given
        StoredFile profile = storedFileRepository.save(new StoredFile(
                "profile.png", "image/png", 10L, UUID.randomUUID().toString(),
                StoredFile.Purpose.PROFILE_IMAGE));
        Employee employee = saveEmployee(profile);
        willThrow(new IOException("disk error")).given(fileStorage).delete(anyString());

        // when & then
        assertThatCode(() -> employeeService.delete(employee.getId(), "10.0.0.1"))
                .doesNotThrowAnyException();

        assertThat(employeeRepository.findById(employee.getId())).isEmpty();
        assertThat(storedFileRepository.findById(profile.getId())).isEmpty();
    }

    @Test
    @DisplayName("프로필 없는 직원을 삭제하면 파일 삭제를 호출하지 않는다")
    void deleteEmployeeWithoutProfile() throws IOException {
        // given
        Employee employee = saveEmployee(null);

        // when
        employeeService.delete(employee.getId(), "10.0.0.1");

        // then
        assertThat(employeeRepository.findById(employee.getId())).isEmpty();
        verify(fileStorage, never()).delete(anyString());
    }

    private Employee saveEmployee(StoredFile profile) {
        Department department = departmentRepository.save(
                new Department("개발팀", "개발 부서", LocalDate.of(2020, 1, 1)));
        return employeeRepository.save(new Employee(
                "김철수",
                "kim.cs@hrbank.com",
                "EMP-250001",
                department,
                "대리",
                LocalDate.of(2025, 1, 2),
                profile
        ));
    }
}
