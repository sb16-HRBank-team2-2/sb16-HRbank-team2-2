package com.codeit.hrbank.dto.response;

import com.codeit.hrbank.entity.type.ChangeLogType;
import java.time.Instant;

public record ChangeLogDto(
        Long id,
        ChangeLogType type,
        String employeeNumber,
        String memo,
        String ipAddress,
        Instant at) {
}
