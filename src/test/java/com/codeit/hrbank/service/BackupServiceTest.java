package com.codeit.hrbank.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.codeit.hrbank.dto.response.BackupDto;
import com.codeit.hrbank.entity.StoredFile;
import com.codeit.hrbank.entity.type.BackupStatus;
import com.codeit.hrbank.repository.BackupRepository;
import com.codeit.hrbank.repository.StoredFileRepository;
import com.codeit.hrbank.service.basic.BasicBackupFailureService;
import com.codeit.hrbank.service.basic.BasicBackupHistoryService;
import com.codeit.hrbank.service.basic.BasicBackupService;
import com.codeit.hrbank.service.basic.BasicBackupSkipService;
import com.codeit.hrbank.service.basic.BasicStoredFileService;
import com.codeit.hrbank.storage.FileStorage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

// 실제 Spring 프록시와 H2로 커밋을 검증하고 CSV 생성과 물리 저장 경계만 대체한다.
@DataJpaTest(properties = {"spring.jpa.hibernate.ddl-auto=create-drop", "spring.sql.init.mode=never"})
@Import({
        BasicBackupService.class,
        BasicBackupSkipService.class,
        BasicBackupHistoryService.class,
        BasicBackupFailureService.class,
        BasicStoredFileService.class
})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class BackupServiceTest {

    @Autowired private BackupService backupService;
    @Autowired private StoredFileService storedFileService;
    @Autowired private BackupRepository backupRepository;
    @Autowired private StoredFileRepository storedFileRepository;
    @Autowired private PlatformTransactionManager transactionManager;
    @MockitoBean private BackupRequirementService backupRequirementService;
    @MockitoBean private BackupCsvStorageService backupCsvStorageService;
    @MockitoBean private FileStorage fileStorage;

    @AfterEach
    void deleteCommittedFixtures() {
        // 별도 트랜잭션으로 커밋된 테스트 데이터는 FK 참조 순서에 맞춰 정리한다.
        backupRepository.deleteAll();
        storedFileRepository.deleteAll();
    }

    @Test
    void skipsWithoutGeneratingCsv() {
        when(backupRequirementService.isBackupRequired()).thenReturn(false);

        BackupDto result = backupService.runBackup("system");

        assertThat(result.status()).isEqualTo(BackupStatus.SKIPPED);
        assertThat(result.endedAt()).isNotNull();
        assertThat(result.fileId()).isNull();
        assertThat(backupRepository.findById(result.id()).orElseThrow().getEndedAt())
                .isEqualTo(result.endedAt());
        verifyNoInteractions(backupCsvStorageService, fileStorage);
    }

    @Test
    void commitsProgressBeforeCsvAndCompletionSurvivesCallerRollback() throws IOException {
        when(backupRequirementService.isBackupRequired()).thenReturn(true);
        when(backupCsvStorageService.saveEmployeeCsv(anyString()))
                .thenAnswer(invocation -> {
                    // CSV 작업 시점에 별도 조회로 진행 이력이 보이는지 확인한다.
                    assertThat(backupRepository.findFirstByStatusOrderByStartedAtDescIdDesc(
                            BackupStatus.IN_PROGRESS)).isPresent();
                    return saveFile(StoredFile.Purpose.BACKUP_CSV);
                });

        BackupDto result = new TransactionTemplate(transactionManager).execute(transaction -> {
            BackupDto completed = backupService.runBackup("system");
            transaction.setRollbackOnly();
            return completed;
        });

        assertThat(result.status()).isEqualTo(BackupStatus.COMPLETED);
        assertThat(backupRepository.findById(result.id()).orElseThrow().getStatus())
                .isEqualTo(BackupStatus.COMPLETED);
        assertThat(storedFileRepository.findById(result.fileId()).orElseThrow().getPurpose())
                .isEqualTo(StoredFile.Purpose.BACKUP_CSV);
    }

    @Test
    void recordsFailedHistoryWhenCsvGenerationThrows() throws IOException {
        when(backupRequirementService.isBackupRequired()).thenReturn(true);
        when(backupCsvStorageService.saveEmployeeCsv(anyString()))
                .thenThrow(new IOException("CSV 쓰기 실패"));

        BackupDto result = backupService.runBackup("system");

        assertFailedHistoryWithLog(result);
    }

    @Test
    void deletesUnlinkedFileWhenCompletionRollsBack() throws IOException {
        when(backupRequirementService.isBackupRequired()).thenReturn(true);
        // 잘못된 파일 유형을 반환해 완료 트랜잭션을 실제로 롤백시킨다.
        Long unlinkedFileId = saveFile(StoredFile.Purpose.BACKUP_LOG);
        String storagePath = storedFileRepository.findById(unlinkedFileId).orElseThrow().getStoragePath();
        when(backupCsvStorageService.saveEmployeeCsv(anyString())).thenReturn(unlinkedFileId);

        BackupDto result = backupService.runBackup("system");

        assertFailedHistoryWithLog(result);
        assertThat(result.fileId()).isNotEqualTo(unlinkedFileId);
        assertThat(storedFileRepository.findById(unlinkedFileId)).isEmpty();
        verify(fileStorage).delete(storagePath);
    }

    private Long saveFile(StoredFile.Purpose purpose) throws IOException {
        return storedFileService.save(
                "result", "text/plain", 1, purpose, new ByteArrayInputStream(new byte[] {1}));
    }

    private void assertFailedHistoryWithLog(BackupDto result) {
        assertThat(result.status()).isEqualTo(BackupStatus.FAILED);
        assertThat(result.endedAt()).isNotNull();
        assertThat(backupRepository.findById(result.id()).orElseThrow().getStatus())
                .isEqualTo(BackupStatus.FAILED);
        assertThat(storedFileRepository.findById(result.fileId()).orElseThrow().getPurpose())
                .isEqualTo(StoredFile.Purpose.BACKUP_LOG);
    }
}
