package com.codeit.hrbank.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.codeit.hrbank.entity.Backup;
import com.codeit.hrbank.entity.type.BackupStatus;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest(
        properties = {"spring.jpa.hibernate.ddl-auto=create-drop", "spring.sql.init.mode=never"})
class BackupRepositorySearchTest {

    private static final Instant FROM = Instant.parse("2026-12-10T01:00:00Z");
    private static final Instant TO = FROM.plusSeconds(60);

    @Autowired private BackupRepository backupRepository;
    @Autowired private EntityManager entityManager;

    private Long fromBoundaryId;
    private Long toBoundaryId;
    private Long differentWorkerId;
    private Long differentStatusId;
    private Long beforeRangeId;
    private Long afterRangeId;

    @BeforeEach
    void setUp() {
        fromBoundaryId = saveSkipped("192.0.2.10", FROM);
        toBoundaryId = saveSkipped("192.0.2.10", TO);
        differentWorkerId = saveSkipped("system", FROM);
        differentStatusId = backupRepository.save(Backup.createInProgress("192.0.2.10", FROM)).getId();
        beforeRangeId = saveSkipped("192.0.2.10", FROM.minusSeconds(1));
        afterRangeId = saveSkipped("192.0.2.10", TO.plusSeconds(1));

        // 저장한 엔티티를 메모리에서 비워 실제 DB 조회 결과를 검증한다.
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void searchesByPartialWorker() {
        assertThat(backupRepository.searchByCondition(".2.10", null, null, null))
                .extracting(Backup::getId)
                .containsExactlyInAnyOrder(
                        fromBoundaryId, toBoundaryId, differentStatusId, beforeRangeId, afterRangeId);
    }

    @Test
    void searchesByExactStatusIncludingSkipped() {
        assertThat(backupRepository.searchByCondition(null, null, null, BackupStatus.SKIPPED))
                .extracting(Backup::getId)
                .containsExactlyInAnyOrder(
                        fromBoundaryId, toBoundaryId, differentWorkerId, beforeRangeId, afterRangeId);
    }

    @Test
    void appliesEachTimeBoundaryIndependently() {
        assertThat(backupRepository.searchByCondition(null, FROM, null, null))
                .extracting(Backup::getId)
                .containsExactlyInAnyOrder(
                        fromBoundaryId, toBoundaryId, differentWorkerId, differentStatusId, afterRangeId);

        assertThat(backupRepository.searchByCondition(null, null, TO, null))
                .extracting(Backup::getId)
                .containsExactlyInAnyOrder(
                        fromBoundaryId, toBoundaryId, differentWorkerId, differentStatusId, beforeRangeId);
    }

    @Test
    void combinesAllConditionsAndIncludesBothTimeBoundaries() {
        assertThat(backupRepository.searchByCondition(".2.10", FROM, TO, BackupStatus.SKIPPED))
                .extracting(Backup::getId)
                .containsExactlyInAnyOrder(fromBoundaryId, toBoundaryId);
    }

    @Test
    void returnsAllHistoriesWithoutConditions() {
        assertThat(backupRepository.searchByCondition(null, null, null, null))
                .extracting(Backup::getId)
                .containsExactlyInAnyOrder(
                        fromBoundaryId, toBoundaryId, differentWorkerId, differentStatusId,
                        beforeRangeId, afterRangeId);
    }

    private Long saveSkipped(String worker, Instant startedAt) {
        return backupRepository
                .save(Backup.createSkipped(worker, startedAt, startedAt.plusSeconds(1)))
                .getId();
    }
}