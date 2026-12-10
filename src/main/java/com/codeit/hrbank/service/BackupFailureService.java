package com.codeit.hrbank.service;

import com.codeit.hrbank.dto.response.BackupDto;
import java.time.Instant;

public interface BackupFailureService {

    // 실패 로그 저장을 시도한 뒤 같은 백업 이력을 FAILED로 갱신한다.
    BackupDto recordFailure(Long backupId, Instant endedAt, Exception cause);
}
