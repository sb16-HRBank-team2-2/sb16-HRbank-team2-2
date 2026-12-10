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
    // 성공 이력이 없으면 최초 백업을 수행한다.
    // 백업 도중의 변경을 놓치지 않도록 시작 시각과 같은 변경부터 조회한다.
    return backupRepository
        .findFirstByStatusOrderByStartedAtDescIdDesc(BackupStatus.COMPLETED)
        .map(backup -> changeLogRepository.existsByAtGreaterThanEqual(backup.getStartedAt())
            || employeeRepository.existsByDepartment_NameChangedAtGreaterThanEqual(
                backup.getStartedAt()))
        .orElse(true);
  }
}
