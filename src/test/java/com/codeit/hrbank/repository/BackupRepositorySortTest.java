package com.codeit.hrbank.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.codeit.hrbank.entity.Backup;
import com.codeit.hrbank.repository.BackupRepositoryCustom.SortDirection;
import com.codeit.hrbank.repository.BackupRepositoryCustom.SortField;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest(
        properties = {"spring.jpa.hibernate.ddl-auto=create-drop", "spring.sql.init.mode=never"})
class BackupRepositorySortTest {

    private static final Instant BASE = Instant.parse("2026-12-10T01:00:00Z");

    @Autowired private BackupRepository backupRepository;
    @Autowired private EntityManager entityManager;

    private Long firstId;
    private Long earlierEndId;
    private Long inProgressId;

    @BeforeEach
    void setUp() {
        // 시작 시각이 같은 두 이력은 ID로 순서를 정하고, 종료 시각 순서는 ID와 엇갈리게 둔다.
        firstId = save(Backup.createSkipped("system", BASE, BASE.plusSeconds(30)));
        earlierEndId = save(Backup.createSkipped("system", BASE, BASE.plusSeconds(10)));
        inProgressId = save(Backup.createInProgress("192.0.2.10", BASE.plusSeconds(5)));

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void defaultsToStartedAtDescendingAndBreaksTiesByIdDescending() {
        assertThat(backupRepository.searchByCondition(null, null, null, null))
                .extracting(Backup::getId)
                .containsExactly(inProgressId, earlierEndId, firstId);
    }

    @Test
    void sortsStartedAtAndTiedIdsAscending() {
        assertThat(backupRepository.searchByCondition(
                null, null, null, null, SortField.STARTED_AT, SortDirection.ASC))
                .extracting(Backup::getId)
                .containsExactly(firstId, earlierEndId, inProgressId);
    }

    @Test
    void keepsNullEndedAtLastInBothDirections() {
        assertThat(backupRepository.searchByCondition(
                null, null, null, null, SortField.ENDED_AT, SortDirection.ASC))
                .extracting(Backup::getId)
                .containsExactly(earlierEndId, firstId, inProgressId);

        assertThat(backupRepository.searchByCondition(
                null, null, null, null, SortField.ENDED_AT, SortDirection.DESC))
                .extracting(Backup::getId)
                .containsExactly(firstId, earlierEndId, inProgressId);
    }

    @Test
    void sortsByStatusAndBreaksTiesById() {
        assertThat(backupRepository.searchByCondition(
                null, null, null, null, SortField.STATUS, SortDirection.ASC))
                .extracting(Backup::getId)
                .containsExactly(inProgressId, firstId, earlierEndId);

        assertThat(backupRepository.searchByCondition(
                null, null, null, null, SortField.STATUS, SortDirection.DESC))
                .extracting(Backup::getId)
                .containsExactly(earlierEndId, firstId, inProgressId);
    }

    @Test
    void appliesSortingToFilteredResults() {
        assertThat(backupRepository.searchByCondition(
                "system", null, null, null, SortField.ENDED_AT, SortDirection.ASC))
                .extracting(Backup::getId)
                .containsExactly(earlierEndId, firstId);
    }

    private Long save(Backup backup) {
        return backupRepository.save(backup).getId();
    }
}
