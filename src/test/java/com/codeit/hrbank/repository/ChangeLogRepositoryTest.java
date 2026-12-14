package com.codeit.hrbank.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.codeit.hrbank.dto.request.ChangeLogSearchRequest;
import com.codeit.hrbank.entity.ChangeLog;
import com.codeit.hrbank.entity.type.ChangeLogType;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.util.ReflectionTestUtils;

// 테스트용 DB에서 테이블을 생성해 로컬 PostgreSQL 없이 QueryDSL 검색 조건을 확인한다.
@DataJpaTest(
        properties = {"spring.jpa.hibernate.ddl-auto=create-drop", "spring.sql.init.mode=never"})
class ChangeLogRepositoryTest {

    private final ChangeLogRepository changeLogRepository;
    private final EntityManager entityManager;

    @Autowired
    ChangeLogRepositoryTest(ChangeLogRepository changeLogRepository, EntityManager entityManager) {
        this.changeLogRepository = changeLogRepository;
        this.entityManager = entityManager;
    }

    @BeforeEach
    void setUp() {
        save(ChangeLogType.CREATED, "EMP-001", "김철수", "신규 입사", "192.168.0.10",
                "2026-12-01T00:00:00Z");
        save(ChangeLogType.UPDATED, "EMP-001", "김철수", "승진", "192.168.0.11",
                "2026-12-05T00:00:00Z");
        save(ChangeLogType.UPDATED, "EMP-002", "이영희", "부서 이동", "10.0.0.5",
                "2026-12-08T00:00:00Z");
        save(ChangeLogType.DELETED, "EMP-103", "박민수", null, "10.0.0.6",
                "2026-12-09T00:00:00Z");
        entityManager.flush();
        entityManager.clear();
    }

    private void save(ChangeLogType type, String employeeNumber, String employeeName,
            String memo, String ipAddress, String at) {
        ChangeLog changeLog = ChangeLog.create(type, employeeNumber, employeeName, memo, ipAddress);
        // @PrePersist는 at이 비어 있을 때만 현재 시각을 넣으므로, 테스트용 시각을 미리 지정한다.
        ReflectionTestUtils.setField(changeLog, "at", Instant.parse(at));
        entityManager.persist(changeLog);
    }

    private ChangeLogSearchRequest condition(String employeeNumber, ChangeLogType type,
            String memo, String ipAddress, String atFrom, String atTo) {
        return new ChangeLogSearchRequest(employeeNumber, type, memo, ipAddress,
                atFrom == null ? null : Instant.parse(atFrom),
                atTo == null ? null : Instant.parse(atTo),
                null, null, null, null, null);
    }

    @Test
    @DisplayName("조건이 없으면 전체 이력 개수를 센다")
    void countWithoutCondition() {
        // when & then
        assertThat(changeLogRepository.countByCondition(
                condition(null, null, null, null, null, null))).isEqualTo(4);
    }

    @Test
    @DisplayName("사번은 부분 일치로 검색한다")
    void employeeNumberContains() {
        // when & then
        assertThat(changeLogRepository.countByCondition(
                condition("EMP-00", null, null, null, null, null))).isEqualTo(3);
    }

    @Test
    @DisplayName("유형은 완전 일치로 검색한다")
    void typeEquals() {
        // when & then
        assertThat(changeLogRepository.countByCondition(
                condition(null, ChangeLogType.UPDATED, null, null, null, null))).isEqualTo(2);
    }

    @Test
    @DisplayName("메모는 부분 일치로 검색한다")
    void memoContains() {
        // when & then
        assertThat(changeLogRepository.countByCondition(
                condition(null, null, "이동", null, null, null))).isEqualTo(1);
    }

    @Test
    @DisplayName("IP 주소는 부분 일치로 검색한다")
    void ipAddressContains() {
        // when & then
        assertThat(changeLogRepository.countByCondition(
                condition(null, null, null, "192.168", null, null))).isEqualTo(2);
    }

    @Test
    @DisplayName("시각은 시작과 끝을 포함한 범위로 검색한다")
    void atRange() {
        // when & then
        assertThat(changeLogRepository.countByCondition(
                condition(null, null, null, null,
                        "2026-12-05T00:00:00Z", "2026-12-08T00:00:00Z"))).isEqualTo(2);
    }

    @Test
    @DisplayName("조건이 여러 개면 모두 만족하는 이력만 센다")
    void multipleConditions() {
        // when & then
        assertThat(changeLogRepository.countByCondition(
                condition("EMP-001", ChangeLogType.UPDATED, null, null, null, null)))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("공백만 입력된 조건은 무시한다")
    void blankConditionIgnored() {
        // when & then
        assertThat(changeLogRepository.countByCondition(
                condition("   ", null, null, null, null, null))).isEqualTo(4);
    }
}
