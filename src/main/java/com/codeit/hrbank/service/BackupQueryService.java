package com.codeit.hrbank.service;

import com.codeit.hrbank.dto.request.BackupSearchRequest;
import com.codeit.hrbank.dto.response.BackupDto;
import com.codeit.hrbank.dto.response.CursorPageResponse;
import java.util.Optional;

public interface BackupQueryService {

    // 백업 이력을 검색하고 API 응답에 필요한 필드와 커서를 반환한다.
    CursorPageResponse<BackupDto> search(BackupSearchRequest request);

    Optional<BackupDto> findLatest(String status);
}
