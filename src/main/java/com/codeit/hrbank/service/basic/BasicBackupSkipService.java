package com.codeit.hrbank.service.basic;

import com.codeit.hrbank.service.BackupHistoryService;
import com.codeit.hrbank.service.BackupRequirementService;
import com.codeit.hrbank.service.BackupSkipService;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BasicBackupSkipService implements BackupSkipService {

  private final BackupRequirementService backupRequirementService;
  private final BackupHistoryService backupHistoryService;

  @Override
  public Optional<Long> skipIfNotRequired(String worker, Instant startedAt) {
    // 변경이 있으면 호출부가 진행 이력 등록과 CSV 생성을 계속한다.
    if (backupRequirementService.isBackupRequired()) {
      return Optional.empty();
    }

    // 변경이 없으면 판단을 마친 시각을 기록하고 생략 이력의 ID를 반환한다.
    Long backupId = backupHistoryService.createSkipped(worker, startedAt, Instant.now());
    return Optional.of(backupId);
  }
}
