package com.codeit.hrbank.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;

import com.codeit.hrbank.entity.Backup;
import com.codeit.hrbank.entity.ChangeLog;
import com.codeit.hrbank.entity.Department;
import com.codeit.hrbank.entity.Employee;
import com.codeit.hrbank.entity.StoredFile;
import com.codeit.hrbank.entity.type.BackupStatus;
import com.codeit.hrbank.entity.type.ChangeLogType;
import com.codeit.hrbank.service.basic.BasicBackupRequirementService;
import com.codeit.hrbank.service.basic.BasicEmployeeCsvExportService;
import com.codeit.hrbank.storage.FileStorage;
import jakarta.persistence.EntityManager;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.auditing.AuditingHandler;
import org.springframework.data.auditing.CurrentDateTimeProvider;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

// 직원과 부서 변경 모두 아직 백업에 반영되지 않았는지 검증한다.
@DataJpaTest(
        properties = {"spring.jpa.hibernate.ddl-auto=create-drop", "spring.sql.init.mode=never"})
@Import({BasicBackupRequirementService.class, BasicEmployeeCsvExportService.class})
class BackupRequirementServiceTest {

    private static final Instant BACKUP_STARTED_AT = Instant.parse("2026-12-09T03:00:00Z");

    private final BackupRequirementService service;
    private final EntityManager entityManager;
    private final EmployeeCsvExportService exportService;
    private final AuditingHandler auditingHandler;
    @MockitoBean private FileStorage fileStorage;

    private Instant auditTime;

    @BeforeEach
    void controlAuditTime() throws IOException {
        // 실제 JPA 감사 리스너를 사용하면서 테스트에서 변경 전후 시각을 제어한다.
        auditTime = BACKUP_STARTED_AT.minusSeconds(2);
        auditingHandler.setDateTimeProvider(() -> Optional.of(auditTime));
        given(fileStorage.isReadable(anyString(), anyLong())).willReturn(true);
    }

    @AfterEach
    void restoreAuditTimeProvider() {
        auditingHandler.setDateTimeProvider(CurrentDateTimeProvider.INSTANCE);
    }

    @Autowired
    BackupRequirementServiceTest(BackupRequirementService service, EntityManager entityManager,
            EmployeeCsvExportService exportService, AuditingHandler auditingHandler) {
        this.service = service;
        this.entityManager = entityManager;
        this.exportService = exportService;
        this.auditingHandler = auditingHandler;
    }

    @Test
    @DisplayName("성공한 백업이 없으면 백업이 필요하다")
    void requiresFirstBackup() {
        // when & then
        assertThat(service.isBackupRequired()).isTrue();
    }

    @ParameterizedTest
    @DisplayName("처리되지 않은 등록·수정·삭제 이력을 감지한다")
    @EnumSource(ChangeLogType.class)
    void detectsEachChangeType(ChangeLogType type) {
        // given
        persistCompletedBackup();
        persistChange(type, BACKUP_STARTED_AT.plusSeconds(1));

        // when & then
        assertThat(service.isBackupRequired()).isTrue();
    }

    @Test
    @DisplayName("백업 시작 시각보다 앞선 미처리 변경도 감지한다")
    void detectsPendingChangeBeforeBackupStart() {
        // given
        persistCompletedBackup();
        persistChange(ChangeLogType.UPDATED, BACKUP_STARTED_AT.minusSeconds(1));

        // when & then
        assertThat(service.isBackupRequired()).isTrue();
    }

    @Test
    @DisplayName("이미 처리한 이력이면 새 백업이 필요 없다")
    void ignoresProcessedChanges() {
        // given
        persistCompletedBackup();
        var change = persistChange(ChangeLogType.CREATED, BACKUP_STARTED_AT.minusSeconds(1));
        ReflectionTestUtils.setField(change, "backupProcessed", true);

        // when & then
        assertThat(service.isBackupRequired()).isFalse();
    }

    @Test
    @DisplayName("직원이 있는 부서의 이름만 바뀌어도 백업이 필요하고 CSV에 새 부서명이 반영된다")
    void detectsDepartmentRenameAndExportsNewName() throws IOException {
        // given
        persistCompletedBackup();
        Department department = persistDepartment();
        persistEmployee(department);

        // when & then
        assertThat(service.isBackupRequired()).isFalse();
        auditTime = BACKUP_STARTED_AT.plusSeconds(1);

        // 직원 변경 이력 없이 부서 이름만 바꿔도 새 백업이 필요해야 한다.
        department.update("새부서명", null, department.getEstablishedDate());
        entityManager.flush();
        entityManager.clear();

        assertThat(service.isBackupRequired()).isTrue();
        ByteArrayOutputStream csv = new ByteArrayOutputStream();
        exportService.writeEmployeeCsv(csv);
        assertThat(csv.toString(StandardCharsets.UTF_8)).contains(",새부서명,");
    }

    @Test
    @DisplayName("직원이 없는 부서의 이름이 바뀌면 백업이 필요 없는 것으로 판단한다")
    void ignoresRenameWhenDepartmentHasNoEmployees() {
        // given
        persistCompletedBackup();
        Department department = persistDepartment();
        auditTime = BACKUP_STARTED_AT.plusSeconds(1);

        // when & then
        department.update("새부서명", null, department.getEstablishedDate());
        entityManager.flush();
        assertThat(department.getUpdatedAt()).isEqualTo(auditTime);

        assertThat(service.isBackupRequired()).isFalse();
    }

    @Test
    @DisplayName("부서 설명과 설립일 변경도 백업이 필요한 변경으로 감지한다")
    void detectsDescriptionAndEstablishmentDateChanges() {
        // given
        persistCompletedBackup();
        Department department = persistDepartment();
        persistEmployee(department);

        // when & then
        assertThat(service.isBackupRequired()).isFalse();
        auditTime = BACKUP_STARTED_AT.plusSeconds(1);
        department.update(department.getName(), "새 설명", department.getEstablishedDate().plusDays(1));

        // 팀에서 합의한 부서 변경 감지 범위에는 이름 외 변경도 포함된다.
        assertThat(service.isBackupRequired()).isTrue();
    }

    @Test
    @DisplayName("마지막 성공 백업 시각보다 앞서 기록된 미처리 부서 변경도 감지한다")
    void detectsPendingDepartmentUpdateDatedBeforeLastSuccessfulBackup() {
        // given
        persistCompletedBackup();
        Department department = persistDepartment();
        persistEmployee(department);
        auditTime = BACKUP_STARTED_AT.minusSeconds(1);

        // when & then
        department.update("이전에 변경된 부서명", null, department.getEstablishedDate());
        entityManager.flush();
        assertThat(department.getUpdatedAt()).isEqualTo(auditTime);
        entityManager.clear();

        assertThat(service.isBackupRequired()).isTrue();
    }

    private Department persistDepartment() {
        Department department = new Department("기존부서명", null, LocalDate.of(2026, 1, 1));
        ReflectionTestUtils.setField(department, "backupRevision", null);
        entityManager.persist(department);
        return department;
    }

    private void persistEmployee(Department department) {
        entityManager.persist(new Employee(
                "직원", "employee@example.com", "EMP-2026-001", department,
                "매니저", LocalDate.of(2026, 1, 1), null));
    }

    // 완료 이력의 조회 기준을 고정해 실행 시간과 관계없이 같은 결과를 검증한다.
    private void persistCompletedBackup() {
        StoredFile file =
                new StoredFile(
                        "backup.csv", "text/csv", 0L, "test/backup.csv", StoredFile.Purpose.BACKUP_CSV);
        entityManager.persist(file);

        Backup backup = Backup.createInProgress("system", BACKUP_STARTED_AT);
        ReflectionTestUtils.setField(backup, "status", BackupStatus.COMPLETED);
        ReflectionTestUtils.setField(backup, "endedAt", BACKUP_STARTED_AT.plusSeconds(60));
        ReflectionTestUtils.setField(backup, "storedFile", file);
        entityManager.persist(backup);
    }

    private ChangeLog persistChange(ChangeLogType type, Instant at) {
        ChangeLog changeLog = ChangeLog.create(type, "EMP-2026-001", "테스트 직원", null, "192.0.2.10");
        ReflectionTestUtils.setField(changeLog, "at", at);
        entityManager.persist(changeLog);
        return changeLog;
    }
}
