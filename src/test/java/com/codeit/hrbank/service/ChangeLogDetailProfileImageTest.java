package com.codeit.hrbank.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.codeit.hrbank.dto.response.ChangeLogDetailDto;
import com.codeit.hrbank.entity.ChangeLog;
import com.codeit.hrbank.entity.Department;
import com.codeit.hrbank.entity.Employee;
import com.codeit.hrbank.entity.StoredFile;
import com.codeit.hrbank.entity.type.ChangeLogType;
import com.codeit.hrbank.mapper.ChangeLogMapperImpl;
import com.codeit.hrbank.repository.ChangeLogRepository;
import com.codeit.hrbank.repository.DepartmentRepository;
import com.codeit.hrbank.repository.EmployeeRepository;
import com.codeit.hrbank.repository.StoredFileRepository;
import com.codeit.hrbank.service.basic.BasicChangeLogService;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=never"
})
@Import({BasicChangeLogService.class, ChangeLogMapperImpl.class})
class ChangeLogDetailProfileImageTest {

    @Autowired
    private ChangeLogService changeLogService;
    @Autowired
    private ChangeLogRepository changeLogRepository;
    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private DepartmentRepository departmentRepository;
    @Autowired
    private StoredFileRepository storedFileRepository;

    @Test
    @DisplayName("프로필 이미지가 있는 직원의 이력 상세에는 현재 프로필 이미지 id가 들어간다")
    void detailWithProfileImage() {
        // given
        StoredFile profile = storedFileRepository.save(new StoredFile(
                "profile.png", "image/png", 10L, UUID.randomUUID().toString(),
                StoredFile.Purpose.PROFILE_IMAGE));
        saveEmployee("EMP-250001", "kim@hrbank.com", profile);
        Long changeLogId = saveChangeLog("EMP-250001");

        // when
        ChangeLogDetailDto detail = changeLogService.findDetail(changeLogId);

        // then
        assertThat(detail.profileImageId()).isEqualTo(profile.getId());
        assertThat(detail.diffs()).hasSize(1);
    }

    @Test
    @DisplayName("프로필 이미지가 없는 직원의 이력 상세는 profileImageId가 null이다")
    void detailWithoutProfileImage() {
        // given
        saveEmployee("EMP-250002", "lee@hrbank.com", null);
        Long changeLogId = saveChangeLog("EMP-250002");

        // when
        ChangeLogDetailDto detail = changeLogService.findDetail(changeLogId);

        // then
        assertThat(detail.profileImageId()).isNull();
    }

    @Test
    @DisplayName("삭제된 직원의 이력 상세는 profileImageId가 null이고 정상 응답한다")
    void detailOfDeletedEmployee() {
        // given
        Long changeLogId = saveChangeLog("EMP-259999");

        // when
        ChangeLogDetailDto detail = changeLogService.findDetail(changeLogId);

        // then
        assertThat(detail.profileImageId()).isNull();
        assertThat(detail.employeeNumber()).isEqualTo("EMP-259999");
    }

    private void saveEmployee(String employeeNumber, String email, StoredFile profile) {
        Department department = departmentRepository.save(
                new Department("개발팀-" + employeeNumber, "개발 부서", LocalDate.of(2020, 1, 1)));
        employeeRepository.save(new Employee(
                "김철수", email, employeeNumber, department, "대리",
                LocalDate.of(2025, 1, 2), profile));
    }

    private Long saveChangeLog(String employeeNumber) {
        ChangeLog changeLog = ChangeLog.create(
                ChangeLogType.UPDATED, employeeNumber, "김철수", "승진", "10.0.0.1");
        changeLog.addDiff("position", "사원", "대리");
        return changeLogRepository.save(changeLog).getId();
    }
}
