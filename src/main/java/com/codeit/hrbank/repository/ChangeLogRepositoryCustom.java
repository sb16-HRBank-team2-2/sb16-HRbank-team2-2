package com.codeit.hrbank.repository;

import com.codeit.hrbank.dto.request.ChangeLogSearchRequest;

public interface ChangeLogRepositoryCustom {

    /**
     * 검색 조건에 맞는 이력의 전체 개수를 센다. 커서와 정렬은 적용하지 않는다.
     */
    long countByCondition(ChangeLogSearchRequest condition);
}
