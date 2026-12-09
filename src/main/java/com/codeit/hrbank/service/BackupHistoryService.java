package com.codeit.hrbank.service;

import java.time.Instant;

public interface BackupHistoryService {

    // 진행 중 이력을 먼저 저장하고 이후 결과 갱신에 사용할 ID를 반환한다.
    Long createInProgress(String worker, Instant startedAt);

    // 변경이 없어 건너뛴 백업도 이력에 남기고, 저장된 이력의 ID를 반환한다.
    Long createSkipped(String worker, Instant startedAt, Instant endedAt);
}