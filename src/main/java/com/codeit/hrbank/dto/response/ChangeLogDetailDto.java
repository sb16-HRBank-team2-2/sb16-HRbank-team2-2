package com.codeit.hrbank.dto.response;

import com.codeit.hrbank.entity.type.ChangeLogType;
import java.time.Instant;
import java.util.List;

public record ChangeLogDetailDto(
        Long id,
        ChangeLogType type,
        String employeeNumber,
        String memo,
        String ipAddress,
        Instant at,
        String employeeName,
        Long profileImageId,
        List<DiffDto> diffs) {
}
