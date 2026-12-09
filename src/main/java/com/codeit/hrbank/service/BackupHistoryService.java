package com.codeit.hrbank.service;

import java.time.Instant;

public interface BackupHistoryService {

    // 진행 중 이력을 먼저 저장하고 이후 결과 갱신에 사용할 ID를 반환한다.
    Long createInProgress(String worker, Instant startedAt);
}