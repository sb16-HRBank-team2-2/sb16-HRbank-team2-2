package com.codeit.hrbank.dto.response;

import com.codeit.hrbank.entity.type.BackupStatus;
import java.time.Instant;

// OpenAPI의 백업 응답 필드와 이름을 맞춘다.
public record BackupDto(
        Long id,
        String worker,
        Instant startedAt,
        Instant endedAt,
        BackupStatus status,
        Long fileId) {}