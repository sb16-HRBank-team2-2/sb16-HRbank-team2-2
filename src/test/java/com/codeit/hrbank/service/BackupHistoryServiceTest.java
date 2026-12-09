package com.codeit.hrbank.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.codeit.hrbank.dto.response.BackupDto;
import com.codeit.hrbank.entity.Backup;
import com.codeit.hrbank.entity.StoredFile;
import com.codeit.hrbank.entity.type.BackupStatus;
import com.codeit.hrbank.repository.BackupRepository;
import com.codeit.hrbank.service.basic.BasicBackupHistoryService;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

// JPA 테스트에 저장 서비스를 추가해 실제 Spring 트랜잭션을 검증한다.
@DataJpaTest(properties = {"spring.jpa.hibernate.ddl-auto=create-drop", "spring.sql.init.mode=never"})
@Import(BasicBackupHistoryService.class)
class BackupHistoryServiceTest {

    private final BackupHistoryService backupHistoryService;
    private final BackupRepository backupRepository;
    private final EntityManager entityManager;
    private final TransactionTemplate transactionTemplate;

    @Autowired
    BackupHistoryServiceTest(
            BackupHistoryService backupHistoryService,
            BackupRepository backupRepository,
            EntityManager entityManager,
            PlatformTransactionManager transactionManager) {
        this.backupHistoryService = backupHistoryService;
        this.backupRepository = backupRepository;
        this.entityManager = entityManager;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Test
    @DisplayName("바깥 트랜잭션이 롤백돼도 진행 중 백업 이력은 조회할 수 있다")
    // 테스트 기본 트랜잭션을 끄고 바깥 트랜잭션의 시작과 종료를 직접 제어한다.
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void commitsInProgressHistoryIndependently() {
        Instant startedAt = Instant.parse("2026-12-09T03:00:00Z");

        // 호출자의 작업을 롤백해도 백업 이력이 별도로 커밋됐는지 확인한다.
        Long backupId =
                transactionTemplate.execute(
                        transaction -> {
                            Long id = backupHistoryService.createInProgress("system", startedAt);
                            transaction.setRollbackOnly();
                            return id;
                        });

        assertThat(backupId).isNotNull();

        try {
            assertThat(backupRepository.findById(backupId))
                    .hasValueSatisfying(
                            backup -> {
                                assertThat(ReflectionTestUtils.getField(backup, "status"))
                                        .isEqualTo(BackupStatus.IN_PROGRESS);
                                assertThat(ReflectionTestUtils.getField(backup, "worker")).isEqualTo("system");
                                assertThat(ReflectionTestUtils.getField(backup, "startedAt")).isEqualTo(startedAt);
                                assertThat(ReflectionTestUtils.getField(backup, "endedAt")).isNull();
                                assertThat(ReflectionTestUtils.getField(backup, "storedFile")).isNull();
                            });
        } finally {
            // 검증 때문에 실제로 커밋한 테스트 데이터를 정리한다.
            backupRepository.deleteById(backupId);
        }
    }

    @Test
    @DisplayName("생략된 백업 이력을 저장하고 반환된 ID로 조회할 수 있다")
    void savesSkippedBackupHistory() {
        Instant startedAt = Instant.parse("2026-12-09T03:00:00Z");
        Instant endedAt = startedAt.plusSeconds(1);

        Long backupId = backupHistoryService.createSkipped("system", startedAt, endedAt);

        // 반환된 ID로 다시 조회해 저장된 값과 결과 파일이 없는 상태를 확인한다.
        assertThat(backupId).isNotNull();
        assertThat(backupRepository.findById(backupId))
                .hasValueSatisfying(
                        backup -> {
                            assertThat(ReflectionTestUtils.getField(backup, "status"))
                                    .isEqualTo(BackupStatus.SKIPPED);
                            assertThat(ReflectionTestUtils.getField(backup, "worker")).isEqualTo("system");
                            assertThat(ReflectionTestUtils.getField(backup, "startedAt")).isEqualTo(startedAt);
                            assertThat(ReflectionTestUtils.getField(backup, "endedAt")).isEqualTo(endedAt);
                            assertThat(ReflectionTestUtils.getField(backup, "storedFile")).isNull();
                        });
    }

    @Test
    @DisplayName("바깥 트랜잭션 없이 백업을 완료해도 CSV와 종료 시각이 저장된다")
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void completesExistingBackupWithStoredCsv() {
        Instant startedAt = Instant.parse("2026-12-09T03:00:00Z");
        Instant endedAt = startedAt.plusSeconds(1);

        // 준비 데이터를 먼저 커밋해 서비스 호출이 테스트 트랜잭션에 합류하지 않게 한다.
        CompletionFixture fixture = transactionTemplate.execute(transaction -> {
            Backup backup = Backup.createInProgress("system", startedAt);
            entityManager.persist(backup);
            return new CompletionFixture(backup.getId(), persistCsv().getId());
        });

        Long backupId = fixture.backupId();
        Long fileId = fixture.fileId();
        try {
            BackupDto result = backupHistoryService.completeBackup(backupId, fileId, endedAt);
            assertThat(result).isEqualTo(new BackupDto(
                    backupId, "system", startedAt, endedAt, BackupStatus.COMPLETED, fileId));

            // 서비스 호출이 끝난 뒤 새 트랜잭션에서 실제 커밋된 결과를 확인한다.
            transactionTemplate.executeWithoutResult(transaction -> {
                Backup saved = entityManager.find(Backup.class, backupId);
                assertThat(saved).isNotNull();
                assertThat(saved.getStatus()).isEqualTo(BackupStatus.COMPLETED);
                assertThat(saved.getEndedAt()).isEqualTo(endedAt);
                assertThat(saved.getStoredFile().getId()).isEqualTo(fileId);
            });
        } finally {
            // 커밋한 테스트 데이터는 FK 참조 순서에 맞춰 이력부터 삭제한다.
            transactionTemplate.executeWithoutResult(transaction -> {
                entityManager.remove(entityManager.getReference(Backup.class, backupId));
                entityManager.flush();
                entityManager.remove(entityManager.getReference(StoredFile.class, fileId));
            });
        }
    }

    @Test
    @DisplayName("이미 생략된 백업 이력은 완료 상태로 변경할 수 없다")
    void rejectsCompletingSkippedBackup() {
        Instant startedAt = Instant.parse("2026-12-09T03:00:00Z");
        Instant endedAt = startedAt.plusSeconds(1);
        Long backupId = backupHistoryService.createSkipped("system", startedAt, endedAt);
        Long fileId = persistCsv().getId();

        assertThatThrownBy(() -> backupHistoryService.completeBackup(backupId, fileId, endedAt))
                .isInstanceOf(IllegalStateException.class);
    }

    // 실제 공통 저장 결과와 같은 파일 메타데이터를 준비해 연관관계를 검증한다.
    private StoredFile persistCsv() {
        StoredFile csv = new StoredFile(
                "backup.csv", "text/csv", 20L, "test/complete.csv", StoredFile.Purpose.BACKUP_CSV);
        entityManager.persist(csv);
        return csv;
    }

    private record CompletionFixture(Long backupId, Long fileId) {}
}
