package com.codeit.hrbank.dto.request;

import java.time.Instant;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;

public record BackupSearchRequest(
        String worker,
        String status,
        @DateTimeFormat(iso = ISO.DATE_TIME) Instant startedAtFrom,
        @DateTimeFormat(iso = ISO.DATE_TIME) Instant startedAtTo,
        Long idAfter,
        String cursor,
        Integer size,
        String sortField,
        String sortDirection) {

    // 파라미터를 생략하면 명세의 기본 페이지 크기와 정렬을 적용한다.
    public BackupSearchRequest {
        size = size == null ? 10 : size;
        sortField = sortField == null ? "startedAt" : sortField;
        sortDirection = sortDirection == null ? "DESC" : sortDirection;
    }
}