package com.codeit.hrbank.service;

import com.codeit.hrbank.dto.request.ChangeLogSearchRequest;
import com.codeit.hrbank.dto.response.ChangeLogDetailDto;
import com.codeit.hrbank.dto.response.ChangeLogDto;
import com.codeit.hrbank.dto.response.CursorPageResponse;
import com.codeit.hrbank.entity.type.ChangeLogType;
import com.codeit.hrbank.util.EmployeeDiffCalculator.Snapshot;
import java.time.Instant;

public interface ChangeLogService {

    /**
     * 직원 변경 이력을 저장한다. 호출한 쪽의 트랜잭션에 참여한다.
     *
     * @param type      변경 유형
     * @param before    변경 전 직원 정보 (CREATED는 null)
     * @param after     변경 후 직원 정보 (DELETED는 null)
     * @param memo      화면에서 입력한 메모 (선택)
     * @param ipAddress 요청자 IP
     */
    void record(ChangeLogType type, Snapshot before, Snapshot after, String memo, String ipAddress);

    /**
     * 이력 한 건과 변경 상세 내용(diffs)을 조회한다.
     *
     * @param id 이력 ID
     * @return 이력 상세
     */
    ChangeLogDetailDto findDetail(Long id);

    /**
     * 검색 조건, 정렬, 커서를 적용해 이력 목록을 조회한다. 목록에는 diffs를 포함하지 않는다.
     *
     * @param request 검색 조건
     * @return 커서 페이지 응답
     */
    CursorPageResponse<ChangeLogDto> search(ChangeLogSearchRequest request);

    /**
     * 기간 안의 이력 건수를 조회한다.
     * toDate를 생략하면 현재 시각, fromDate를 생략하면 toDate의 7일 전을 사용한다.
     *
     * @param fromDate 시작 시각 (선택, 포함)
     * @param toDate   종료 시각 (선택, 포함)
     * @return 이력 건수
     */
    long count(Instant fromDate, Instant toDate);
}
