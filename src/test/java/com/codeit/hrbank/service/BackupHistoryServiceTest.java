package com.codeit.hrbank.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.codeit.hrbank.entity.type.BackupStatus;
import com.codeit.hrbank.repository.BackupRepository;
import com.codeit.hrbank.service.basic.BasicBackupHistoryService;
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
    private final TransactionTemplate transactionTemplate;

    @Autowired
    BackupHistoryServiceTest(
            BackupHistoryService backupHistoryService,
            BackupRepository backupRepository,
            PlatformTransactionManager transactionManager) {
        this.backupHistoryService = backupHistoryService;
        this.backupRepository = backupRepository;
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
}
