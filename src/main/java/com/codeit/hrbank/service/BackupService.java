package com.codeit.hrbank.service;

import com.codeit.hrbank.dto.response.BackupDto;

public interface BackupService {

  // 수동 요청과 스케줄러가 같은 백업 실행 단계를 사용한다.
  BackupDto runBackup(String worker);
}
