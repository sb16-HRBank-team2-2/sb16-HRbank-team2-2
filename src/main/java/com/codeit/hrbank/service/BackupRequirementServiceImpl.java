package com.codeit.hrbank.service;

import com.codeit.hrbank.entity.type.BackupStatus;
import com.codeit.hrbank.repository.BackupRepository;
import com.codeit.hrbank.repository.ChangeLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BackupRequirementServiceImpl implements BackupRequirementService {

  private final BackupRepository backupRepository;
  private final ChangeLogRepository changeLogRepository;

  @Override
  public boolean isBackupRequired() {
    // 성공 이력이 없으면 최초 백업을 수행한다.
    // 성공 이력이 있으면 백업 도중의 변경도 다시 확인할 수 있도록 시작 시각부터 조회한다.
    return backupRepository
        .findFirstByStatusOrderByStartedAtDescIdDesc(BackupStatus.COMPLETED)
        .map(backup -> changeLogRepository.existsByChangedAtGreaterThanEqual(backup.getStartedAt()))
        .orElse(true);
  }
}
