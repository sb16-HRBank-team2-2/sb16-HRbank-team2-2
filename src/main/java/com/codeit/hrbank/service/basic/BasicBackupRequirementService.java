package com.codeit.hrbank.service.basic;

import com.codeit.hrbank.entity.StoredFile;
import com.codeit.hrbank.entity.type.BackupStatus;
import com.codeit.hrbank.repository.BackupRepository;
import com.codeit.hrbank.repository.ChangeLogRepository;
import com.codeit.hrbank.repository.EmployeeRepository;
import com.codeit.hrbank.service.BackupRequirementService;
import com.codeit.hrbank.storage.FileStorage;
import java.io.IOException;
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
  private final FileStorage fileStorage;

  @Override
  public boolean isBackupRequired() {
    // 직원 변경은 커밋 후 처리 여부로 판단하고, 부서는 기존 감사 시각을 사용한다.
    if (changeLogRepository.existsByBackupProcessedFalse()) {
      return true;
    }
    return backupRepository
        .findFirstByStatusOrderByStartedAtDescIdDesc(BackupStatus.COMPLETED)
        .map(backup -> employeeRepository.existsByDepartment_UpdatedAtGreaterThanEqual(
            backup.getStartedAt()) || !isReadable(backup.getStoredFile()))
        .orElse(true);
  }

  private boolean isReadable(StoredFile file) {
    if (file == null) {
      return false;
    }
    // 메타데이터가 남아도 실제 CSV를 열 수 있는지는 저장소에서 확인한다.
    try (var input = fileStorage.get(file.getStoragePath())) {
      return input.read() != -1;
    } catch (IOException | IllegalArgumentException exception) {
      return false;
    }
  }
}
