package com.codeit.hrbank.service;

import java.io.IOException;

public interface BackupCsvStorageService {

  // 전체 직원 CSV를 공통 파일 저장소에 등록하고 백업 이력에 연결할 ID를 반환한다.
  Long saveEmployeeCsv(String fileName) throws IOException;
}
