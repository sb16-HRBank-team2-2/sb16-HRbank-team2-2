package com.codeit.hrbank.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.codeit.hrbank.dto.request.DepartmentCreateRequest;
import com.codeit.hrbank.dto.request.EmployeeCreateRequest;
import com.codeit.hrbank.dto.request.EmployeeUpdateRequest;
import com.codeit.hrbank.dto.response.BackupDto;
import com.codeit.hrbank.entity.type.BackupStatus;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.jdbc.Sql;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:backup-employee-file-integration;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=never",
        "hrbank.backup.cron=-"
})
class BackupEmployeeFileIntegrationTest {

    private static final String WORKER = "127.0.0.1";
    private static final String EMAIL = "backup-integration@example.com";

    @TempDir static Path storage;

    @Autowired private DepartmentService departmentService;
    @Autowired private EmployeeService employeeService;
    @Autowired private BackupService backupService;
    @Autowired private StoredFileService storedFileService;

    @DynamicPropertySource
    static void configureStorage(DynamicPropertyRegistry registry) {
        // 실제 파일 저장 구현을 쓰며 파일은 JUnit 임시 디렉터리로 격리한다.
        registry.add("hrbank.storage.root-path", storage::toString);
    }

    @Test
    @DisplayName("직원 생성·수정·삭제 후 백업하면 변경이 반영된 CSV를 내려받을 수 있고 변경이 없으면 건너뛴다")
    @Sql(statements = "CREATE SEQUENCE IF NOT EXISTS employee_number_seq START WITH 1")
    void employeeChangesProduceDownloadableSnapshots() throws IOException {
        // given
        LocalDate date = LocalDate.of(2026, 12, 1);
        long departmentId = departmentService.create(
                new DepartmentCreateRequest("검증팀", null, date)).id();
        long employeeId = employeeService.create(
                new EmployeeCreateRequest("검증직원", EMAIL, departmentId, "기존 직함", date, null),
                null, WORKER).id();

        // when & then
        assertThat(downloadCsv(backupService.runBackup(WORKER)))
                .contains("검증직원," + EMAIL + ",검증팀,기존 직함,");
        assertThat(backupService.runBackup(WORKER).status()).isEqualTo(BackupStatus.SKIPPED);

        employeeService.update(
                employeeId, new EmployeeUpdateRequest(null, null, null, "새 직함", null, null, null), null, WORKER);
        assertThat(downloadCsv(backupService.runBackup(WORKER)))
                .contains("검증직원," + EMAIL + ",검증팀,새 직함,");

        employeeService.delete(employeeId, WORKER);
        assertThat(downloadCsv(backupService.runBackup(WORKER))).doesNotContain(EMAIL);
    }

    // 파일 메타데이터 ID로 실제 저장 파일을 다시 열어 CSV 바이트와 크기를 확인한다.
    private String downloadCsv(BackupDto backup) throws IOException {
        assertThat(backup.status()).isEqualTo(BackupStatus.COMPLETED);
        assertThat(backup.fileId()).isNotNull();
        var download = storedFileService.download(backup.fileId());
        assertThat(download.contentType()).isEqualTo("text/csv");
        try (var input = download.inputStream()) {
            byte[] bytes = input.readAllBytes();
            assertThat(bytes.length).isEqualTo(download.size());
            String csv = new String(bytes, StandardCharsets.UTF_8);
            assertThat(csv).startsWith("\uFEFFemployeeNumber,name,email,departmentName,position,hireDate,status");
            return csv;
        }
    }
}
