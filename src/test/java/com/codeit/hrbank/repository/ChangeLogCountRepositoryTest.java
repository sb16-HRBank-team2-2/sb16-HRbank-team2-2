package com.codeit.hrbank.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.codeit.hrbank.entity.ChangeLog;
import com.codeit.hrbank.entity.type.ChangeLogType;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.util.ReflectionTestUtils;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=never"
})
class ChangeLogCountRepositoryTest {

    @Autowired
    private ChangeLogRepository changeLogRepository;

    @Test
    @DisplayName("기간 안(양 끝 포함)의 이력만 센다")
    void countsOnlyWithinPeriod() {
        // given
        Instant from = Instant.parse("2026-12-03T00:00:00Z");
        Instant to = Instant.parse("2026-12-10T00:00:00Z");

        save(Instant.parse("2026-12-02T23:59:59Z"));
        save(from);
        save(Instant.parse("2026-12-07T12:00:00Z"));
        save(to);
        save(Instant.parse("2026-12-10T00:00:01Z"));

        // when & then
        assertThat(changeLogRepository.countByAtBetween(from, to)).isEqualTo(3L);
    }

    private void save(Instant at) {
        ChangeLog changeLog = ChangeLog.create(
                ChangeLogType.UPDATED, "EMP-250001", "김철수", null, "10.0.0.1");
        ReflectionTestUtils.setField(changeLog, "at", at);
        changeLogRepository.save(changeLog);
    }
}
