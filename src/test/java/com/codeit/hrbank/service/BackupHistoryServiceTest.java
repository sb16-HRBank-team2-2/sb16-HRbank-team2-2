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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.PessimisticLockingFailureException;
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
        // given
        Instant startedAt = Instant.parse("2026-12-09T03:00:00Z");

        // when
        // 호출자의 작업을 롤백해도 백업 이력이 별도로 커밋됐는지 확인한다.
        Long backupId =
                transactionTemplate.execute(
                        transaction -> {
                            Long id = backupHistoryService.createInProgress("system", startedAt);
                            transaction.setRollbackOnly();
                            return id;
                        });

        // then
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
        // given
        Instant startedAt = Instant.parse("2026-12-09T03:00:00Z");
        Instant endedAt = startedAt.plusSeconds(1);

        // when
        Long backupId = backupHistoryService.createSkipped("system", startedAt, endedAt);

        // then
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
        // given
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

        // when & then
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
        // given
        Instant startedAt = Instant.parse("2026-12-09T03:00:00Z");
        Instant endedAt = startedAt.plusSeconds(1);
        Long backupId = backupHistoryService.createSkipped("system", startedAt, endedAt);
        Long fileId = persistCsv().getId();

        // when & then
        assertThatThrownBy(() -> backupHistoryService.completeBackup(backupId, fileId, endedAt))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("동시 완료 요청이 같은 백업의 최초 CSV 연결을 덮어쓰지 못한다")
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void protectsFirstCsvWhenCompletionRequestsOverlap() throws Exception {
        // given
        Instant startedAt = Instant.parse("2026-12-09T03:00:00Z");
        Instant endedAt = startedAt.plusSeconds(1);
        ConcurrentCompletionFixture fixture = transactionTemplate.execute(transaction -> {
            Backup backup = Backup.createInProgress("system", startedAt);
            entityManager.persist(backup);
            return new ConcurrentCompletionFixture(
                    backup.getId(), persistCsv().getId(), persistCsv("test/second.csv").getId());
        });
        long backupId = fixture.backupId();
        long firstFileId = fixture.firstFileId();
        long secondFileId = fixture.secondFileId();
        CountDownLatch firstCompletionReached = new CountDownLatch(1);
        CountDownLatch allowFirstCommit = new CountDownLatch(1);

        // when & then
        try (var executor = Executors.newSingleThreadExecutor()) {
            var first = executor.submit(() -> transactionTemplate.execute(transaction -> {
                BackupDto result =
                        backupHistoryService.completeBackup(backupId, firstFileId, endedAt);
                firstCompletionReached.countDown();
                // 아직 flush하지 않은 시점에도 완료 조회가 획득한 행 잠금이 유지돼야 한다.
                await(allowFirstCommit);
                return result;
            }));

            try {
                await(firstCompletionReached);
                // 테스트 연결에서만 대기 시간을 줄여 실제 잠금 경합을 검증한다.
                assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(transaction -> {
                    entityManager.createNativeQuery("SET LOCK_TIMEOUT 350").executeUpdate();
                    backupHistoryService.completeBackup(
                            backupId, secondFileId, endedAt.plusSeconds(1));
                })).isInstanceOf(PessimisticLockingFailureException.class);
            } finally {
                allowFirstCommit.countDown();
            }

            assertThat(first.get(10, TimeUnit.SECONDS).fileId()).isEqualTo(firstFileId);
            assertThatThrownBy(
                    () -> backupHistoryService.completeBackup(backupId, secondFileId, endedAt))
                    .isInstanceOf(IllegalStateException.class);
            transactionTemplate.executeWithoutResult(transaction -> {
                Backup saved = entityManager.find(Backup.class, backupId);
                assertThat(saved.getStatus()).isEqualTo(BackupStatus.COMPLETED);
                assertThat(saved.getEndedAt()).isEqualTo(endedAt);
                assertThat(saved.getStoredFile().getId()).isEqualTo(firstFileId);
            });
        } finally {
            transactionTemplate.executeWithoutResult(transaction -> {
                entityManager.remove(entityManager.getReference(Backup.class, backupId));
                entityManager.flush();
                entityManager.remove(entityManager.getReference(StoredFile.class, firstFileId));
                entityManager.remove(entityManager.getReference(StoredFile.class, secondFileId));
            });
        }
    }

    // 바깥 작업이 롤백돼도 실패 상태와 로그 파일 연결은 커밋돼 있어야 한다.
    @Test
    @DisplayName("바깥 트랜잭션이 롤백돼도 실패 이력과 로그 파일 연결이 유지된다")
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void commitsFailedHistoryWithLogIndependently() {
        // given
        Instant startedAt = Instant.parse("2026-12-09T03:00:00Z");
        Instant endedAt = startedAt.plusSeconds(5);
        CompletionFixture fixture = transactionTemplate.execute(transaction -> {
            Backup backup = Backup.createInProgress("system", startedAt);
            entityManager.persist(backup);
            StoredFile log = new StoredFile(
                    "backup.log", "text/plain", 20L, "test/failure.log", StoredFile.Purpose.BACKUP_LOG);
            entityManager.persist(log);
            return new CompletionFixture(backup.getId(), log.getId());
        });

        try {
            // when
            transactionTemplate.executeWithoutResult(transaction -> {
                backupHistoryService.failBackup(fixture.backupId(), fixture.fileId(), endedAt);
                transaction.setRollbackOnly();
            });

            // then
            // 새 트랜잭션에서 실패 결과가 실제로 저장됐는지 확인한다.
            transactionTemplate.executeWithoutResult(transaction -> {
                Backup saved = entityManager.find(Backup.class, fixture.backupId());
                assertThat(saved.getStatus()).isEqualTo(BackupStatus.FAILED);
                assertThat(saved.getEndedAt()).isEqualTo(endedAt);
                assertThat(saved.getStoredFile().getId()).isEqualTo(fixture.fileId());
            });
        } finally {
            transactionTemplate.executeWithoutResult(transaction -> {
                entityManager.remove(entityManager.getReference(Backup.class, fixture.backupId()));
                entityManager.flush();
                entityManager.remove(entityManager.getReference(StoredFile.class, fixture.fileId()));
            });
        }
    }

    private static void await(CountDownLatch signal) {
        try {
            assertThat(signal.await(10, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new AssertionError("동시 완료 테스트 대기가 중단됐습니다.", exception);
        }
    }

    // 실제 공통 저장 결과와 같은 파일 메타데이터를 준비해 연관관계를 검증한다.
    private StoredFile persistCsv() {
        return persistCsv("test/complete.csv");
    }

    private StoredFile persistCsv(String storagePath) {
        StoredFile csv = new StoredFile(
                "backup.csv", "text/csv", 20L, storagePath, StoredFile.Purpose.BACKUP_CSV);
        entityManager.persist(csv);
        return csv;
    }

    private record CompletionFixture(Long backupId, Long fileId) {}

    private record ConcurrentCompletionFixture(Long backupId, Long firstFileId, Long secondFileId) {}

    // 로그 파일 ID가 없어도 서비스가 실패 상태와 종료 시각을 실제 DB에 커밋하는지 확인한다.
    @Test
    @DisplayName("로그 파일 없이도 실패 상태와 종료 시각을 저장한다")
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void savesFailedHistoryWithoutLogFile() {
        // given
        Instant startedAt = Instant.parse("2026-12-09T03:00:00Z");
        Instant endedAt = startedAt.plusSeconds(5);
        Long backupId = backupHistoryService.createInProgress("system", startedAt);

        try {
            // when
            backupHistoryService.failBackup(backupId, null, endedAt);

            // then
            // 서비스 호출이 끝난 뒤 새 트랜잭션에서 커밋된 값을 조회한다.
            transactionTemplate.executeWithoutResult(transaction -> {
                Backup saved = entityManager.find(Backup.class, backupId);
                assertThat(saved.getStatus()).isEqualTo(BackupStatus.FAILED);
                assertThat(saved.getEndedAt()).isEqualTo(endedAt);
                assertThat(saved.getStoredFile()).isNull();
            });
        } finally {
            backupRepository.deleteById(backupId);
        }
    }

    // 완료를 먼저 커밋한 뒤 실패 처리를 호출해 기존 상태와 CSV 연결이 유지되는지 확인한다.
    @Test
    @DisplayName("이미 완료된 백업의 상태와 CSV 연결은 실패 처리로 변경되지 않는다")
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void preservesCompletedHistoryWhenFailureIsRequested() {
        // given
        Instant startedAt = Instant.parse("2026-12-09T03:00:00Z");
        Instant completedAt = startedAt.plusSeconds(5);

        // 완료 서비스가 조회할 수 있도록 진행 이력과 CSV 메타데이터를 먼저 커밋한다.
        CompletionFixture fixture = transactionTemplate.execute(transaction -> {
            Backup backup = Backup.createInProgress("system", startedAt);
            entityManager.persist(backup);
            return new CompletionFixture(backup.getId(), persistCsv().getId());
        });

        Long backupId = fixture.backupId();
        Long fileId = fixture.fileId();

        // when & then
        try {
            backupHistoryService.completeBackup(backupId, fileId, completedAt);

            assertThatThrownBy(
                    () -> backupHistoryService.failBackup(backupId, null, completedAt.plusSeconds(1)))
                    .isInstanceOf(IllegalStateException.class);

            // 실패 요청이 롤백된 뒤에도 먼저 커밋한 완료 정보가 그대로 남는지 확인한다.
            transactionTemplate.executeWithoutResult(transaction -> {
                Backup saved = entityManager.find(Backup.class, backupId);
                assertThat(saved.getStatus()).isEqualTo(BackupStatus.COMPLETED);
                assertThat(saved.getEndedAt()).isEqualTo(completedAt);
                assertThat(saved.getStoredFile().getId()).isEqualTo(fileId);
            });
        } finally {
            // FK를 참조하는 백업 이력을 먼저 삭제한 뒤 CSV 메타데이터를 정리한다.
            transactionTemplate.executeWithoutResult(transaction -> {
                entityManager.remove(entityManager.getReference(Backup.class, backupId));
                entityManager.flush();
                entityManager.remove(entityManager.getReference(StoredFile.class, fileId));
            });
        }
    }
}
