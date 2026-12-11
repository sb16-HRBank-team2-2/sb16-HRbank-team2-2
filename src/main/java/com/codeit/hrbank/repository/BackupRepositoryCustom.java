package com.codeit.hrbank.repository;

import com.codeit.hrbank.dto.response.CursorPageResponse;
import com.codeit.hrbank.entity.Backup;
import com.codeit.hrbank.entity.type.BackupStatus;
import java.time.Instant;
import java.util.List;

public interface BackupRepositoryCustom {

    enum SortField {
        STARTED_AT,
        ENDED_AT,
        STATUS
    }

    enum SortDirection {
        ASC,
        DESC
    }

    // 기존 호출에도 기본 정렬을 적용하고, 정렬 조건을 받는 메서드로 위임한다.
    default List<Backup> searchByCondition(
            String worker, Instant startedAtFrom, Instant startedAtTo, BackupStatus status) {
        return searchByCondition(
                worker, startedAtFrom, startedAtTo, status, SortField.STARTED_AT, SortDirection.DESC);
    }

    // 검색 조건을 만족하는 이력을 지정된 필드와 방향으로 정렬한다.
    List<Backup> searchByCondition(
            String worker,
            Instant startedAtFrom,
            Instant startedAtTo,
            BackupStatus status,
            SortField sortField,
            SortDirection sortDirection);

    // 기존 검색·정렬 조건을 적용한 뒤 이전 페이지의 마지막 행 다음부터 조회한다.
    CursorPageResponse<Backup> searchByCursor(
            String worker,
            Instant startedAtFrom,
            Instant startedAtTo,
            BackupStatus status,
            SortField sortField,
            SortDirection sortDirection,
            String cursor,
            Long idAfter,
            int size);
}
