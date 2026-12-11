package com.codeit.hrbank.service.basic;

import com.codeit.hrbank.entity.type.BackupStatus;
import com.codeit.hrbank.repository.BackupRepository;
import com.codeit.hrbank.repository.ChangeLogRepository;
import com.codeit.hrbank.repository.EmployeeRepository;
import com.codeit.hrbank.service.BackupRequirementService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BasicBackupRequirementService implements BackupRequirementService {

  private final BackupRepository backupRepository;
  private final ChangeLogRepository changeLogRepository;
  private final EmployeeRepository employeeRepository;

  @Override
  public boolean isBackupRequired() {
    // 직원 변경은 커밋 후 처리 여부로 판단하고, 부서는 기존 감사 시각을 사용한다.
    if (changeLogRepository.existsByBackupProcessedFalse()) {
      return true;
    }
    return backupRepository
        .findFirstByStatusOrderByStartedAtDescIdDesc(BackupStatus.COMPLETED)
        .map(backup -> employeeRepository.existsByDepartment_UpdatedAtGreaterThanEqual(
            backup.getStartedAt()))
        .orElse(true);
  }
}
