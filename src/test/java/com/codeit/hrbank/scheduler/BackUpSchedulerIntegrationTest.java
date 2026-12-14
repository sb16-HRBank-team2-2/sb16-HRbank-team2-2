package com.codeit.hrbank.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;

import com.codeit.hrbank.entity.type.BackupStatus;
import com.codeit.hrbank.repository.BackupRepository;
import com.codeit.hrbank.storage.FileStorage;
import java.io.IOException;
import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:backup-scheduler-integration;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=never",
        "hrbank.backup.cron=*/1 * * * * *"
})
class BackUpSchedulerIntegrationTest {

    @Autowired private BackupRepository backupRepository;
    @MockitoBean private FileStorage fileStorage;

    @Test
    @DisplayName("cron 스케줄 실행은 완료 이력과 건너뜀 이력을 system 작업자로 커밋한다")
    void scheduledRunsCommitCompletedAndSkippedHistoriesAsSystem()
            throws InterruptedException, IOException {
        // given
        given(fileStorage.isReadable(anyString(), anyLong())).willReturn(true);

        // when
        // 스케줄러를 직접 호출하지 않고 실제 cron 실행이 이력을 커밋할 때까지 기다린다.
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        var skipped = backupRepository.findFirstByStatusOrderByStartedAtDescIdDesc(BackupStatus.SKIPPED);
        while (skipped.isEmpty() && System.nanoTime() < deadline) {
            Thread.sleep(50);
            skipped = backupRepository.findFirstByStatusOrderByStartedAtDescIdDesc(BackupStatus.SKIPPED);
        }

        // then
        var completed = backupRepository.findFirstByStatusOrderByStartedAtDescIdDesc(BackupStatus.COMPLETED);
        assertThat(completed).hasValueSatisfying(history -> assertThat(history.getWorker()).isEqualTo("system"));
        assertThat(skipped).hasValueSatisfying(history -> {
            assertThat(history.getWorker()).isEqualTo("system");
            assertThat(history.getEndedAt()).isNotNull();
            assertThat(history.getStoredFile()).isNull();
        });
    }
}
