package com.codeit.hrbank.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.codeit.hrbank.entity.Department;
import com.codeit.hrbank.entity.Employee;
import com.codeit.hrbank.service.basic.BasicEmployeeCsvExportService;
import jakarta.persistence.EntityManager;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import java.util.stream.IntStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.util.ReflectionTestUtils;

// H2의 실제 직원 조회 쿼리와 CSV 출력 서비스를 함께 검증한다.
@DataJpaTest(properties = {"spring.jpa.hibernate.ddl-auto=create-drop", "spring.sql.init.mode=never"})
@Import(BasicEmployeeCsvExportService.class)
class EmployeeCsvExportServiceTest {

    private static final String HEADER =
            "employeeNumber,name,email,departmentName,position,hireDate,status";

    private final EntityManager entityManager;
    private final EmployeeCsvExportService exportService;

    @Autowired
    EmployeeCsvExportServiceTest(
            EntityManager entityManager, EmployeeCsvExportService exportService) {
        this.entityManager = entityManager;
        this.exportService = exportService;
    }

    @Test
    @DisplayName("직원이 없으면 CSV 헤더만 출력한다")
    void writesOnlyHeaderWhenNoEmployeesExist() throws IOException {
        // given
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        // when
        exportService.writeEmployeeCsv(output);

        // then
        assertThat(output.toString(StandardCharsets.UTF_8)).isEqualTo(HEADER + "\r\n");
    }

    @Test
    @DisplayName("한글 직원명과 부서명을 UTF-8로 보존하고 헤더 순서대로 출력한다")
    void writesEmployeeDataInUtf8() throws IOException {
        // given
        Department department = saveDepartment();
        String employeeNumber = saveEmployee(department, 1, "김하늘");
        flushAndClear();

        ByteArrayOutputStream output = new ByteArrayOutputStream();

        // when
        exportService.writeEmployeeCsv(output);

        // then
        String expected =
                HEADER
                        + "\r\n"
                        + employeeNumber
                        + ",김하늘,employee1@example.com,인사팀,매니저,2026-12-01,ACTIVE\r\n";

        // 문자열뿐 아니라 실제 출력 바이트가 UTF-8인지 확인한다.
        assertThat(output.toByteArray()).isEqualTo(expected.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("직원이 501명이면 두 묶음을 ID 순서대로 누락이나 중복 없이 출력한다")
    void writesAllEmployeesAcrossBatches() throws IOException {
        // given
        Department department = saveDepartment();

        // 첫 조회 한도인 500명을 한 명 초과해 다음 조회까지 실행되게 한다.
        for (int index = 1; index <= 501; index++) {
            saveEmployee(department, index, "직원" + index);
        }
        flushAndClear();

        ByteArrayOutputStream output = new ByteArrayOutputStream();

        // when
        exportService.writeEmployeeCsv(output);

        // then
        assertThat(output.toString(StandardCharsets.UTF_8).lines().toList())
                .hasSize(502)
                .first()
                .isEqualTo(HEADER);

        // 테스트 데이터의 이름에는 쉼표나 개행이 없으므로 이름 열을 직접 비교한다.
        assertThat(
                output.toString(StandardCharsets.UTF_8).lines()
                        .skip(1)
                        .map(row -> row.split(",", -1)[1])
                        .toList())
                .containsExactlyElementsOf(
                        IntStream.rangeClosed(1, 501).mapToObj(index -> "직원" + index).toList());
    }

    private Department saveDepartment() {
        Department department = new Department("인사팀", null, LocalDate.of(2026, 1, 1));
        Instant timestamp = Instant.parse("2026-01-01T00:00:00Z");

        // 테스트에서 감사 설정과 관계없이 부서의 필수 시각을 채운다.
        ReflectionTestUtils.setField(department, "createdAt", timestamp);
        ReflectionTestUtils.setField(department, "updatedAt", timestamp);
        entityManager.persist(department);
        return department;
    }

    // 직원 Entity에 테스트용 생성자를 추가하지 않고 필요한 저장 데이터를 구성한다.
    private String saveEmployee(Department department, int index, String name) {
        String employeeNumber = String.format(Locale.ROOT, "EMP-2026-%03d", index);
        Employee employee = new Employee();
        ReflectionTestUtils.setField(employee, "employeeNumber", employeeNumber);
        ReflectionTestUtils.setField(employee, "name", name);
        ReflectionTestUtils.setField(employee, "email", "employee" + index + "@example.com");
        ReflectionTestUtils.setField(employee, "department", department);
        ReflectionTestUtils.setField(employee, "position", "매니저");
        ReflectionTestUtils.setField(employee, "hireDate", LocalDate.of(2026, 12, 1));
        entityManager.persist(employee);
        return employeeNumber;
    }

    // 직원과 부서를 DB에 쓴 뒤 비워 실제 조회 결과를 CSV에 사용하게 한다.
    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
