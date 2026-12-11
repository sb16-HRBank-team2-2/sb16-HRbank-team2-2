package com.codeit.hrbank.service;

import java.time.Instant;
import java.util.Optional;

public interface BackupSkipService {

  // 저장된 ID가 있으면 생략 처리가 끝났고, 비어 있으면 백업을 계속 진행한다.
  Optional<Long> skipIfNotRequired(String worker, Instant startedAt);
}
