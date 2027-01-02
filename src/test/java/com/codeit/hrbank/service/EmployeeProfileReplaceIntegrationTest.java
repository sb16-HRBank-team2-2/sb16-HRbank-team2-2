package com.codeit.hrbank.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.codeit.hrbank.dto.request.DepartmentCreateRequest;
import com.codeit.hrbank.dto.request.EmployeeCreateRequest;
import com.codeit.hrbank.dto.request.EmployeeUpdateRequest;
import com.codeit.hrbank.dto.response.EmployeeDto;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.entity.type.ChangeLogType;
import com.codeit.hrbank.repository.ChangeLogRepository;
import com.codeit.hrbank.repository.EmployeeRepository;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Sort;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 직원 수정 시 프로필 이미지 교체를 실제 트랜잭션과 실제 파일 저장소로 검증한다.
 * - 다운로드 404만으로는 실제 삭제를 증명할 수 없으므로 저장소 디렉터리의 파일 내용을 직접 확인한다.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:employee-profile-replace;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=never",
        "hrbank.backup.cron=-"
})
@Sql(statements = "CREATE SEQUENCE IF NOT EXISTS employee_number_seq START WITH 1")
class EmployeeProfileReplaceIntegrationTest {

    private static final String IP = "127.0.0.1";
    private static final LocalDate DATE = LocalDate.of(2026, 12, 1);

    @TempDir static Path storage;

    @Autowired private DepartmentService departmentService;
    @Autowired private EmployeeService employeeService;
    @Autowired private StoredFileService storedFileService;
    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private ChangeLogService changeLogService;
    @Autowired private ChangeLogRepository changeLogRepository;
    @Autowired private PlatformTransactionManager transactionManager;

    @DynamicPropertySource
    static void configureStorage(DynamicPropertyRegistry registry) {
        registry.add("hrbank.storage.root-path", storage::toString);
    }

    @Test
    @DisplayName("새 프로필을 보내면 교체되고 예전 파일은 커밋 후 삭제된다")
    void replacesProfileAndDeletesOldFileAfterCommit() throws IOException {
        // given
        byte[] oldBytes = bytes("profile-A-replace");
        byte[] newBytes = bytes("profile-B-replace");
        EmployeeDto created = createEmployee("replace", oldBytes);
        Long oldFileId = created.profileImageId();

        // when
        EmployeeDto updated = employeeService.update(
                created.id(), positionOnly("교체 직함"), image("b.png", newBytes), IP);

        // then
        assertThat(updated.profileImageId()).isNotNull().isNotEqualTo(oldFileId);
        assertThatCode(() -> storedFileService.download(updated.profileImageId()))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> storedFileService.download(oldFileId))
                .isInstanceOf(BusinessException.class);
        assertThat(storageContains(newBytes)).isTrue();
        assertThat(storageContains(oldBytes)).isFalse();
    }

    @Test
    @DisplayName("프로필을 보내지 않거나 빈 파일이면 기존 프로필을 유지한다")
    void keepsProfileWhenProfileMissingOrEmpty() throws IOException {
        // given
        byte[] oldBytes = bytes("profile-A-keep");
        EmployeeDto created = createEmployee("keep", oldBytes);
        Long oldFileId = created.profileImageId();

        // when
        EmployeeDto withoutProfile = employeeService.update(
                created.id(), positionOnly("직함1"), null, IP);
        EmployeeDto withEmptyProfile = employeeService.update(
                created.id(), positionOnly("직함2"), image("empty.png", new byte[0]), IP);

        // then
        assertThat(withoutProfile.profileImageId()).isEqualTo(oldFileId);
        assertThat(withEmptyProfile.profileImageId()).isEqualTo(oldFileId);
        assertThat(storageContains(oldBytes)).isTrue();
    }

    @Test
    @DisplayName("교체 중 트랜잭션이 롤백되면 기존 프로필이 유지되고 새 파일은 정리된다")
    void keepsOldProfileAndCleansNewFileOnRollback() throws IOException {
        // given
        byte[] oldBytes = bytes("profile-A-rollback");
        byte[] newBytes = bytes("profile-B-rollback");
        EmployeeDto created = createEmployee("rollback", oldBytes);
        Long oldFileId = created.profileImageId();

        // when & then
        assertThatThrownBy(() -> new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            employeeService.update(created.id(), positionOnly("롤백 직함"), image("b.png", newBytes), IP);
            throw new IllegalStateException("교체 후 롤백 유도");
        })).isInstanceOf(IllegalStateException.class);

        Long currentFileId = employeeRepository.findById(created.id()).orElseThrow()
                .getStoredFile().getId();
        assertThat(currentFileId).isEqualTo(oldFileId);
        assertThatCode(() -> storedFileService.download(oldFileId)).doesNotThrowAnyException();
        assertThat(storageContains(oldBytes)).isTrue();
        assertThat(storageContains(newBytes)).isFalse();
    }

    @Test
    @DisplayName("프로필만 교체해도 변경 이력과 메모, IP가 남는다")
    void recordsChangeLogWhenOnlyProfileReplaced() {
        // given
        EmployeeDto created = createEmployee("history", bytes("profile-A-history"));
        Long oldFileId = created.profileImageId();

        // when
        EmployeeDto updated = employeeService.update(created.id(),
                new EmployeeUpdateRequest(null, null, null, null, null, null, "사진 교체"),
                image("b.png", bytes("profile-B-history")), IP);

        // then
        Long latestLogId = changeLogRepository.findAll(Sort.by(Sort.Direction.DESC, "id"))
                .get(0).getId();
        var detail = changeLogService.findDetail(latestLogId);

        assertThat(detail.type()).isEqualTo(ChangeLogType.UPDATED);
        assertThat(detail.memo()).isEqualTo("사진 교체");
        assertThat(detail.ipAddress()).isEqualTo(IP);
        assertThat(detail.diffs()).singleElement().satisfies(diff -> {
            assertThat(diff.propertyName()).isEqualTo("profileImageId");
            assertThat(diff.before()).isEqualTo(String.valueOf(oldFileId));
            assertThat(diff.after()).isEqualTo(String.valueOf(updated.profileImageId()));
        });
    }

    @Test
    @DisplayName("위장 이미지를 등록하면 직원·이력·파일이 남지 않는다")
    void rejectsInvalidProfileWithoutSavingAnything() throws IOException {
        long departmentId = departmentService.create(
                new DepartmentCreateRequest("검증팀-create", null, DATE)).id();
        long employeeCount = employeeRepository.count();
        long logCount = changeLogRepository.count();
        long fileCount = storedFileCount();

        assertThatThrownBy(() -> employeeService.create(
                new EmployeeCreateRequest("직원", "invalid-profile@example.com", departmentId,
                        "개발자", DATE, null),
                image("fake.png", new byte[] {1, 2, 3}), IP))
                .isInstanceOfSatisfying(BusinessException.class, error ->
                        assertThat(error.getErrorCode()).isEqualTo(
                                com.codeit.hrbank.exception.ErrorCode.INVALID_FILE_TYPE));

        assertThat(employeeRepository.count()).isEqualTo(employeeCount);
        assertThat(changeLogRepository.count()).isEqualTo(logCount);
        assertThat(storedFileCount()).isEqualTo(fileCount);
    }

    @Test
    @DisplayName("잘못된 이미지로 교체하면 기존 프로필과 직원 정보·이력이 유지된다")
    void keepsOldProfileAndEmployeeOnValidationFailure() throws IOException {
        byte[] oldBytes = bytes("invalid-replace");
        EmployeeDto created = createEmployee("invalid-replace", oldBytes);
        long logCount = changeLogRepository.count();
        long fileCount = storedFileCount();

        assertThatThrownBy(() -> employeeService.update(created.id(), positionOnly("변경 직함"),
                image("fake.png", new byte[] {1, 2, 3}), IP))
                .isInstanceOfSatisfying(BusinessException.class, error ->
                        assertThat(error.getErrorCode()).isEqualTo(
                                com.codeit.hrbank.exception.ErrorCode.INVALID_FILE_TYPE));

        EmployeeDto current = employeeService.get(created.id());
        assertThat(current.profileImageId()).isEqualTo(created.profileImageId());
        assertThat(current.position()).isEqualTo(created.position());
        assertThat(changeLogRepository.count()).isEqualTo(logCount);
        assertThat(storedFileCount()).isEqualTo(fileCount);
        assertThat(storageContains(oldBytes)).isTrue();
    }

    private static long storedFileCount() throws IOException {
        try (Stream<Path> files = Files.walk(storage)) {
            return files.filter(Files::isRegularFile).count();
        }
    }

    private EmployeeDto createEmployee(String key, byte[] profileBytes) {
        long departmentId = departmentService.create(
                new DepartmentCreateRequest("프로필팀-" + key, null, DATE)).id();
        return employeeService.create(
                new EmployeeCreateRequest("프로필직원", "profile-" + key + "@example.com",
                        departmentId, "기존 직함", DATE, null),
                image("a.png", profileBytes), IP);
    }

    private static EmployeeUpdateRequest positionOnly(String position) {
        return new EmployeeUpdateRequest(null, null, null, position, null, null, null);
    }

    private static MockMultipartFile image(String name, byte[] content) {
        return new MockMultipartFile("profile", name, "image/png", content);
    }

    private static byte[] bytes(String value) {
        return com.codeit.hrbank.support.TestProfileImages.png(value);
    }

    // 저장소 디렉터리에 같은 내용의 파일이 실제로 남아 있는지 확인한다.
    private static boolean storageContains(byte[] content) throws IOException {
        try (Stream<Path> files = Files.walk(storage)) {
            return files.filter(Files::isRegularFile).anyMatch(path -> {
                try {
                    return Arrays.equals(Files.readAllBytes(path), content);
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
        }
    }
}
