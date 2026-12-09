package com.codeit.hrbank.service.basic;

import com.codeit.hrbank.repository.EmployeeRepository;
import com.codeit.hrbank.repository.EmployeeRepository.EmployeeCsvRow;
import com.codeit.hrbank.service.EmployeeCsvExportService;
import com.codeit.hrbank.service.EmployeeCsvWriter;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

@Service
public class BasicEmployeeCsvExportService implements EmployeeCsvExportService {

  private static final int BATCH_SIZE = 500;

  // 데이터 행도 이 순서에 맞춘다. 헤더가 바뀌면 두 곳을 함께 변경한다.
  private static final List<String> HEADERS =
      List.of(
          "employeeNumber", "name", "email", "departmentName", "position", "hireDate", "status");

  private final EmployeeRepository employeeRepository;
  private final EmployeeCsvWriter csvWriter = new EmployeeCsvWriter();

  public BasicEmployeeCsvExportService(EmployeeRepository employeeRepository) {
    this.employeeRepository = employeeRepository;
  }

  @Override
  public void writeEmployeeCsv(OutputStream output) throws IOException {
    // 시스템 기본 인코딩과 상관없이 한글을 UTF-8 바이트로 기록한다.
    BufferedWriter writer =
        new BufferedWriter(new OutputStreamWriter(output, StandardCharsets.UTF_8));

    // 직원이 없어도 CSV 헤더는 한 번 기록한다.
    csvWriter.writeRow(writer, HEADERS);

    PageRequest batch = PageRequest.of(0, BATCH_SIZE);
    long lastId = 0L;
    List<EmployeeCsvRow> rows = employeeRepository.findCsvRowsAfter(lastId, batch);

    // 직원을 최대 500명씩 읽고, 출력한 마지막 ID를 다음 조회의 기준으로 삼는다.
    while (!rows.isEmpty()) {
      for (EmployeeCsvRow row : rows) {
        csvWriter.writeRow(
            writer,
            Arrays.asList(
                row.getEmployeeNumber(),
                row.getName(),
                row.getEmail(),
                row.getDepartmentName(),
                row.getPosition(),
                Objects.toString(row.getHireDate(), ""),
                row.getStatus() == null ? "" : row.getStatus().name()));
      }
      lastId = rows.getLast().getId();
      rows = employeeRepository.findCsvRowsAfter(lastId, batch);
    }

    // 버퍼에 남은 내용을 내보낸다. 출력 닫기는 호출부에 맡긴다.
    writer.flush();
  }
}
