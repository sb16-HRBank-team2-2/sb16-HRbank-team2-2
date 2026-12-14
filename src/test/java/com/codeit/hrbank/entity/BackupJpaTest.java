package com.codeit.hrbank.entity;

import static org.assertj.core.api.Assertions.assertThat;

import com.codeit.hrbank.entity.type.BackupStatus;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.util.ReflectionTestUtils;

// 테스트용 DB에서 테이블을 생성해 로컬 PostgreSQL 없이 JPA 매핑을 확인한다.
@DataJpaTest(
        properties = {"spring.jpa.hibernate.ddl-auto=create-drop", "spring.sql.init.mode=never"})
class BackupJpaTest {

    private final EntityManager entityManager;

    @Autowired
    BackupJpaTest(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Test
    @DisplayName("진행 중인 백업은 종료 시각과 파일 없이 저장하고 조회할 수 있다")
    void savesInProgressBackupWithoutFile() {
        // given
        Instant startedAt = Instant.parse("2026-12-08T03:00:00Z");
        Backup backup = Backup.createInProgress("system", startedAt);

        // when
        entityManager.persist(backup);
        Long backupId = (Long) ReflectionTestUtils.getField(backup, "id");

        // DB에 쓰고 영속성 컨텍스트를 비워 실제로 저장된 값을 다시 읽는다.
        entityManager.flush();
        entityManager.clear();

        Backup saved = entityManager.find(Backup.class, backupId);

        // then
        assertThat(saved).isNotNull();
        assertThat(ReflectionTestUtils.getField(saved, "worker")).isEqualTo("system");
        assertThat(ReflectionTestUtils.getField(saved, "startedAt")).isEqualTo(startedAt);
        assertThat(ReflectionTestUtils.getField(saved, "status")).isEqualTo(BackupStatus.IN_PROGRESS);
        assertThat(ReflectionTestUtils.getField(saved, "endedAt")).isNull();
        assertThat(ReflectionTestUtils.getField(saved, "storedFile")).isNull();
    }

    @Test
    @DisplayName("백업 이력에 연결된 결과 파일의 ID를 다시 조회할 수 있다")
    void savesBackupWithStoredFile() {
        // given
        Instant startedAt = Instant.parse("2026-12-08T03:00:00Z");
        StoredFile file =
                new StoredFile(
                        "backup.csv", "text/csv", 100L, "test/backup.csv", StoredFile.Purpose.BACKUP_CSV);
        entityManager.persist(file);

        // 완료 처리 메서드는 후속 이슈에서 구현하므로, 여기서는 매핑 검증용 상태만 구성한다.
        Backup backup = Backup.createInProgress("system", startedAt);
        ReflectionTestUtils.setField(backup, "status", BackupStatus.COMPLETED);
        ReflectionTestUtils.setField(backup, "endedAt", startedAt.plusSeconds(1));
        ReflectionTestUtils.setField(backup, "storedFile", file);
        entityManager.persist(backup);
        Long backupId = (Long) ReflectionTestUtils.getField(backup, "id");

        // when
        entityManager.flush();
        entityManager.clear();

        Backup saved = entityManager.find(Backup.class, backupId);

        // then
        assertThat(saved).isNotNull();
        StoredFile savedFile = (StoredFile) ReflectionTestUtils.getField(saved, "storedFile");
        assertThat(savedFile).isNotNull();
        assertThat(savedFile.getId()).isEqualTo(file.getId());
    }

    @Test
    @DisplayName("생략된 백업은 종료 시각을 기록하고 결과 파일 없이 저장한다")
    void savesSkippedBackupWithoutFile() {
        // given
        Instant startedAt = Instant.parse("2026-12-08T03:00:00Z");
        Instant endedAt = startedAt.plusSeconds(1);
        Backup backup = Backup.createSkipped("system", startedAt, endedAt);

        // when
        // 저장 후 영속성 컨텍스트를 비워 DB에 기록된 상태를 검증한다.
        entityManager.persist(backup);
        entityManager.flush();
        Long backupId = (Long) ReflectionTestUtils.getField(backup, "id");
        entityManager.clear();

        Backup saved = entityManager.find(Backup.class, backupId);

        // then
        assertThat(saved).isNotNull();
        assertThat(ReflectionTestUtils.getField(saved, "status")).isEqualTo(BackupStatus.SKIPPED);
        assertThat(ReflectionTestUtils.getField(saved, "worker")).isEqualTo("system");
        assertThat(ReflectionTestUtils.getField(saved, "startedAt")).isEqualTo(startedAt);
        assertThat(ReflectionTestUtils.getField(saved, "endedAt")).isEqualTo(endedAt);
        assertThat(ReflectionTestUtils.getField(saved, "storedFile")).isNull();
    }
}
