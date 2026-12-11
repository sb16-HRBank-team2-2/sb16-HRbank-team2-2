package com.codeit.hrbank.repository;

import com.codeit.hrbank.dto.request.ChangeLogSearchRequest;
import com.codeit.hrbank.entity.ChangeLog;
import java.util.List;

public interface ChangeLogRepositoryCustom {

    /**
     * 검색 조건에 맞는 이력의 전체 개수를 센다. 커서와 정렬은 적용하지 않는다.
     */
    long countByCondition(ChangeLogSearchRequest condition);

    /**
     * 검색 조건, 정렬, 커서를 적용해 size + 1개까지 조회한다.
     * 결과가 size보다 많으면 다음 페이지가 있다는 뜻이다.
     */
    List<ChangeLog> searchByCursor(ChangeLogSearchRequest condition);
}
