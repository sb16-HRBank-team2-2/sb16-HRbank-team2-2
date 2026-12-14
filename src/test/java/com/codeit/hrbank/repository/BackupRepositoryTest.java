package com.codeit.hrbank.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.codeit.hrbank.entity.Backup;
import com.codeit.hrbank.entity.StoredFile;
import com.codeit.hrbank.entity.type.BackupStatus;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.util.ReflectionTestUtils;

// H2에 테스트용 테이블을 생성해 저장된 이력에 대해 실제 조회 쿼리를 검증한다.
@DataJpaTest(
        properties = {"spring.jpa.hibernate.ddl-auto=create-drop", "spring.sql.init.mode=never"})
class BackupRepositoryTest {

    private final BackupRepository backupRepository;
    private final EntityManager entityManager;

    @Autowired
    BackupRepositoryTest(BackupRepository backupRepository, EntityManager entityManager) {
        this.backupRepository = backupRepository;
        this.entityManager = entityManager;
    }

    @Test
    @DisplayName("더 최근에 실패하거나 생략된 백업이 있어도 최신 완료 이력만 조회한다")
    void findsLatestCompletedBackup() {
        // given
        Instant startedAt = Instant.parse("2026-12-08T03:00:00Z");
        // 최신 이력을 먼저 저장해 ID가 더 작아도 시작 시각이 우선하는지 확인한다.
        Long latestCompletedId = saveBackup(BackupStatus.COMPLETED, startedAt.plusSeconds(60));
        saveBackup(BackupStatus.COMPLETED, startedAt);
        saveBackup(BackupStatus.FAILED, startedAt.plusSeconds(120));
        saveBackup(BackupStatus.SKIPPED, startedAt.plusSeconds(180));

        // 영속성 컨텍스트를 비워 조회 결과를 DB에서 다시 가져오게 한다.
        entityManager.flush();
        entityManager.clear();

        // when & then
        assertThat(backupRepository.findFirstByStatusOrderByStartedAtDescIdDesc(BackupStatus.COMPLETED))
                .hasValueSatisfying(backup ->
                        assertThat(ReflectionTestUtils.getField(backup, "id")).isEqualTo(latestCompletedId));
    }

    @Test
    @DisplayName("완료 이력의 시작 시각이 같으면 ID가 더 큰 이력을 조회한다")
    void breaksTiesById() {
        // given
        Instant startedAt = Instant.parse("2026-12-08T03:00:00Z");
        saveBackup(BackupStatus.COMPLETED, startedAt);
        Long laterId = saveBackup(BackupStatus.COMPLETED, startedAt);

        entityManager.flush();
        entityManager.clear();

        // when & then
        assertThat(backupRepository.findFirstByStatusOrderByStartedAtDescIdDesc(BackupStatus.COMPLETED))
                .hasValueSatisfying(
                        backup -> assertThat(ReflectionTestUtils.getField(backup, "id")).isEqualTo(laterId));
    }

    @Test
    @DisplayName("완료 이력이 없으면 빈 결과를 반환한다")
    void returnsEmptyWhenNoCompletedBackupExists() {
        // given
        saveBackup(BackupStatus.FAILED, Instant.parse("2026-12-08T03:00:00Z"));

        // when & then
        assertThat(backupRepository.findFirstByStatusOrderByStartedAtDescIdDesc(BackupStatus.COMPLETED))
                .isEmpty();
    }

    // 상태 변경 메서드는 후속 이슈에서 구현하므로 여기서는 조회에 필요한 이력을 구성한다.
    private Long saveBackup(BackupStatus status, Instant startedAt) {
        Backup backup = Backup.createInProgress("system", startedAt);
        ReflectionTestUtils.setField(backup, "status", status);
        ReflectionTestUtils.setField(backup, "endedAt", startedAt.plusSeconds(1));

        if (status == BackupStatus.COMPLETED) {
            // 완료 이력에는 결과 파일이 필요하며, 이력마다 다른 파일을 연결한다.
            StoredFile file =
                    new StoredFile(
                            "backup.csv",
                            "text/csv",
                            100L,
                            "test/" + java.util.UUID.randomUUID() + ".csv",
                            StoredFile.Purpose.BACKUP_CSV);
            entityManager.persist(file);
            ReflectionTestUtils.setField(backup, "storedFile", file);
        }

        Backup saved = backupRepository.saveAndFlush(backup);
        return (Long) ReflectionTestUtils.getField(saved, "id");
    }
}
