package com.codeit.hrbank.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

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
  private static final byte[] CSV = "name\r\n김하늘\r\n".getBytes(StandardCharsets.UTF_8);

  private final EmployeeCsvExportService exportService = mock(EmployeeCsvExportService.class);
  private final StoredFileService storedFileService = mock(StoredFileService.class);
  private final BackupCsvStorageService service =
      new BasicBackupCsvStorageService(exportService, storedFileService);

  @Test
  @DisplayName("CSV 바이트와 크기를 공통 파일 저장에 넘기고 파일 ID를 반환한다")
  void savesCsvAndReturnsFileId() throws IOException {
    writeTestCsv();

    // 공통 서비스가 스트림을 읽는 시점에 UTF-8 데이터와 메타데이터가 일치하는지 확인한다.
    when(storedFileService.save(
            eq(FILE_NAME), eq("text/csv"), eq((long) CSV.length),
            eq(StoredFile.Purpose.BACKUP_CSV), any(InputStream.class)))
        .thenAnswer(invocation -> {
          InputStream input = invocation.getArgument(4);
          assertThat(input.readAllBytes()).isEqualTo(CSV);
          return 42L;
        });

    assertThat(service.saveEmployeeCsv(FILE_NAME)).isEqualTo(42L);
  }

  @Test
  @DisplayName("CSV 생성이 실패하면 공통 파일 저장을 호출하지 않는다")
  void doesNotSaveAnIncompleteCsv() throws IOException {
    IOException failure = new IOException("CSV 생성 실패");
    doThrow(failure).when(exportService).writeEmployeeCsv(any(OutputStream.class));

    assertThatThrownBy(() -> service.saveEmployeeCsv(FILE_NAME)).isSameAs(failure);
    verifyNoInteractions(storedFileService);
  }

  @Test
  @DisplayName("공통 파일 저장이 실패하면 원래 예외를 호출부에 전달한다")
  void propagatesStorageFailure() throws IOException {
    writeTestCsv();
    IOException failure = new IOException("공통 파일 저장 실패");
    when(storedFileService.save(
            eq(FILE_NAME), eq("text/csv"), eq((long) CSV.length),
            eq(StoredFile.Purpose.BACKUP_CSV), any(InputStream.class)))
        .thenThrow(failure);

    assertThatThrownBy(() -> service.saveEmployeeCsv(FILE_NAME)).isSameAs(failure);
  }

  // 실제 CSV 출력 대신 고정 바이트를 써 파일 서비스 연동만 검증한다.
  private void writeTestCsv() throws IOException {
    doAnswer(invocation -> {
      OutputStream output = invocation.getArgument(0);
      output.write(CSV);
      return null;
    }).when(exportService).writeEmployeeCsv(any(OutputStream.class));
  }
}
