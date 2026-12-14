package com.codeit.hrbank.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import com.codeit.hrbank.entity.StoredFile;
import com.codeit.hrbank.service.basic.BasicBackupCsvStorageService;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BackupCsvStorageServiceTest {

    private static final String FILE_NAME = "employee-backup.csv";
    private static final String CSV =
            "employeeNumber,name,email,departmentName,position,hireDate,status\r\n"
                    + "EMP-260001,김하늘,employee@example.com,개발팀,매니저,2026-12-01,ACTIVE\r\n";
    private static final byte[] EXPECTED_BACKUP = ("\uFEFF" + CSV).getBytes(StandardCharsets.UTF_8);

    private final EmployeeCsvExportService exportService = mock(EmployeeCsvExportService.class);
    private final StoredFileService storedFileService = mock(StoredFileService.class);
    private final BackupCsvStorageService service =
            new BasicBackupCsvStorageService(exportService, storedFileService);

    @Test
    @DisplayName("UTF-8 BOM과 기존 7열 CSV의 바이트 및 전체 크기를 공통 파일 저장에 넘긴다")
    void savesCsvAndReturnsFileId() throws IOException {
        // given
        writeTestCsv();

        // 공통 서비스가 스트림을 읽는 시점에 UTF-8 데이터와 메타데이터가 일치하는지 확인한다.
        given(storedFileService.save(
                        eq(FILE_NAME), eq("text/csv"), eq((long) EXPECTED_BACKUP.length),
                        eq(StoredFile.Purpose.BACKUP_CSV), any(InputStream.class)))
                .willAnswer(invocation -> {
                    InputStream input = invocation.getArgument(4);
                    assertThat(input.readAllBytes()).isEqualTo(EXPECTED_BACKUP);
                    return 42L;
                });

        // when & then
        assertThat(service.saveEmployeeCsv(FILE_NAME)).isEqualTo(42L);
    }

    @Test
    @DisplayName("CSV 생성이 실패하면 공통 파일 저장을 호출하지 않는다")
    void doesNotSaveAnIncompleteCsv() throws IOException {
        // given
        IOException failure = new IOException("CSV 생성 실패");
        willThrow(failure).given(exportService).writeEmployeeCsv(any(OutputStream.class));

        // when & then
        assertThatThrownBy(() -> service.saveEmployeeCsv(FILE_NAME)).isSameAs(failure);
        verifyNoInteractions(storedFileService);
    }

    @Test
    @DisplayName("공통 파일 저장이 실패하면 원래 예외를 호출부에 전달한다")
    void propagatesStorageFailure() throws IOException {
        // given
        writeTestCsv();
        IOException failure = new IOException("공통 파일 저장 실패");
        given(storedFileService.save(
                        eq(FILE_NAME), eq("text/csv"), eq((long) EXPECTED_BACKUP.length),
                        eq(StoredFile.Purpose.BACKUP_CSV), any(InputStream.class)))
                .willThrow(failure);

        // when & then
        assertThatThrownBy(() -> service.saveEmployeeCsv(FILE_NAME)).isSameAs(failure);
    }

    // 실제 CSV 출력 대신 고정 바이트를 써 파일 서비스 연동만 검증한다.
    private void writeTestCsv() throws IOException {
        willAnswer(invocation -> {
            OutputStream output = invocation.getArgument(0);
            output.write(CSV.getBytes(StandardCharsets.UTF_8));
            return null;
        }).given(exportService).writeEmployeeCsv(any(OutputStream.class));
    }
}
