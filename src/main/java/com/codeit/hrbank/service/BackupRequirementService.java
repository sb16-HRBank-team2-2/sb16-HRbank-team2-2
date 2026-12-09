package com.codeit.hrbank.service;

public interface BackupRequirementService {

  // 수동 백업과 자동 백업이 동일한 기준으로 실행 여부를 판단한다.
  boolean isBackupRequired();
}
