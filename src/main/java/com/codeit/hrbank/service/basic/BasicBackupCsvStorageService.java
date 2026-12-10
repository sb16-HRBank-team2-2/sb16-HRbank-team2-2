package com.codeit.hrbank.service.basic;

import com.codeit.hrbank.entity.StoredFile;
import com.codeit.hrbank.service.BackupCsvStorageService;
import com.codeit.hrbank.service.EmployeeCsvExportService;
import com.codeit.hrbank.service.StoredFileService;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class BasicBackupCsvStorageService implements BackupCsvStorageService {

  private static final byte[] UTF_8_BOM = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};

  private final EmployeeCsvExportService employeeCsvExportService;
  private final StoredFileService storedFileService;

  @Override
  public Long saveEmployeeCsv(String fileName) throws IOException {
    // 전체 CSV를 메모리에 담지 않고, 출력이 끝난 파일에서 실제 바이트 크기를 구한다.
    Path temporaryCsv = Files.createTempFile("hrbank-backup-", ".csv");
    try {
      try (OutputStream output = Files.newOutputStream(temporaryCsv)) {
        // Excel이 백업 CSV를 바로 열 때 UTF-8로 인식하도록 파일 시작에 표시를 기록한다.
        output.write(UTF_8_BOM);
        employeeCsvExportService.writeEmployeeCsv(output);
      }

      long size = Files.size(temporaryCsv);
      try (InputStream input = Files.newInputStream(temporaryCsv)) {
        return storedFileService.save(
            fileName, "text/csv", size, StoredFile.Purpose.BACKUP_CSV, input);
      }
    } finally {
      // 정리 실패는 로그에 남겨 저장 결과나 원래 발생한 예외를 가리지 않도록 한다.
      try {
        Files.deleteIfExists(temporaryCsv);
      } catch (IOException exception) {
        log.warn("백업용 임시 CSV를 삭제하지 못했습니다: {}", temporaryCsv, exception);
      }
    }
  }
}
