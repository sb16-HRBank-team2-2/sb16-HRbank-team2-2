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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.stream.Stream;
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
    void 새_프로필을_보내면_교체되고_예전_파일은_커밋_후_삭제된다() throws IOException {
        byte[] oldBytes = bytes("profile-A-replace");
        byte[] newBytes = bytes("profile-B-replace");
        EmployeeDto created = createEmployee("replace", oldBytes);
        Long oldFileId = created.profileImageId();

        EmployeeDto updated = employeeService.update(
                created.id(), positionOnly("교체 직함"), image("b.png", newBytes), IP);

        assertThat(updated.profileImageId()).isNotNull().isNotEqualTo(oldFileId);
        assertThatCode(() -> storedFileService.download(updated.profileImageId()))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> storedFileService.download(oldFileId))
                .isInstanceOf(BusinessException.class);
        assertThat(storageContains(newBytes)).isTrue();
        assertThat(storageContains(oldBytes)).isFalse();
    }

    @Test
    void 프로필을_보내지_않거나_빈_파일이면_기존_프로필을_유지한다() throws IOException {
        byte[] oldBytes = bytes("profile-A-keep");
        EmployeeDto created = createEmployee("keep", oldBytes);
        Long oldFileId = created.profileImageId();

        EmployeeDto withoutProfile = employeeService.update(
                created.id(), positionOnly("직함1"), null, IP);
        EmployeeDto withEmptyProfile = employeeService.update(
                created.id(), positionOnly("직함2"), image("empty.png", new byte[0]), IP);

        assertThat(withoutProfile.profileImageId()).isEqualTo(oldFileId);
        assertThat(withEmptyProfile.profileImageId()).isEqualTo(oldFileId);
        assertThat(storageContains(oldBytes)).isTrue();
    }

    @Test
    void 교체_중_트랜잭션이_롤백되면_기존_프로필이_유지되고_새_파일은_정리된다() throws IOException {
        byte[] oldBytes = bytes("profile-A-rollback");
        byte[] newBytes = bytes("profile-B-rollback");
        EmployeeDto created = createEmployee("rollback", oldBytes);
        Long oldFileId = created.profileImageId();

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
    void 프로필만_교체해도_변경_이력과_메모_IP가_남는다() {
        EmployeeDto created = createEmployee("history", bytes("profile-A-history"));
        Long oldFileId = created.profileImageId();

        EmployeeDto updated = employeeService.update(created.id(),
                new EmployeeUpdateRequest(null, null, null, null, null, null, "사진 교체"),
                image("b.png", bytes("profile-B-history")), IP);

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
        return value.getBytes(StandardCharsets.UTF_8);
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
