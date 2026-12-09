package com.codeit.hrbank.service;

import java.io.IOException;
import java.io.OutputStream;

public interface EmployeeCsvExportService {

  // 전체 직원 CSV를 호출자가 제공한 출력에 쓴다. 출력은 호출자가 닫는다.
  void writeEmployeeCsv(OutputStream output) throws IOException;
}
