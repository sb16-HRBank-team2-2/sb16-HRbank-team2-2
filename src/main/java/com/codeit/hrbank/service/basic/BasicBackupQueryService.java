package com.codeit.hrbank.service.basic;

import com.codeit.hrbank.dto.request.BackupSearchRequest;
import com.codeit.hrbank.dto.response.BackupDto;
import com.codeit.hrbank.dto.response.CursorPageResponse;
import com.codeit.hrbank.entity.Backup;
import com.codeit.hrbank.entity.StoredFile;
import com.codeit.hrbank.entity.type.BackupStatus;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.repository.BackupRepository;
import com.codeit.hrbank.repository.BackupRepositoryCustom.SortDirection;
import com.codeit.hrbank.repository.BackupRepositoryCustom.SortField;
import com.codeit.hrbank.service.BackupQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BasicBackupQueryService implements BackupQueryService {

    private final BackupRepository backupRepository;

    // 조회 트랜잭션 안에서 파일 ID까지 읽고, 저장소의 커서와 전체 건수를 보존한다.
    @Override
    @Transactional(readOnly = true)
    public CursorPageResponse<BackupDto> search(BackupSearchRequest request) {
        CursorPageResponse<Backup> page =
                backupRepository.searchByCursor(
                        request.worker(),
                        request.startedAtFrom(),
                        request.startedAtTo(),
                        parseStatus(request.status()),
                        parseSortField(request.sortField()),
                        parseSortDirection(request.sortDirection()),
                        request.cursor(),
                        request.idAfter(),
                        request.size());

        return new CursorPageResponse<>(
                page.content().stream().map(this::toDto).toList(),
                page.nextCursor(),
                page.nextIdAfter(),
                page.size(),
                page.totalElements(),
                page.hasNext());
    }

    // 파일이 없는 이력도 응답할 수 있도록 파일 ID를 null로 변환한다.
    private BackupDto toDto(Backup backup) {
        StoredFile file = backup.getStoredFile();
        return new BackupDto(
                backup.getId(),
                backup.getWorker(),
                backup.getStartedAt(),
                backup.getEndedAt(),
                backup.getStatus(),
                file == null ? null : file.getId());
    }

    // 외부 API의 필드 이름을 저장소의 정렬 기준에 연결한다.
    private SortField parseSortField(String value) {
        return switch (value) {
            case "startedAt" -> SortField.STARTED_AT;
            case "endedAt" -> SortField.ENDED_AT;
            case "status" -> SortField.STATUS;
            default -> throw new BusinessException(ErrorCode.INVALID_SORT_FIELD);
        };
    }

    private BackupStatus parseStatus(String value) {
        if (value == null) {
            return null;
        }
        try {
            return BackupStatus.valueOf(value);
        } catch (IllegalArgumentException exception) {
            throw new BusinessException(ErrorCode.INVALID_BACKUP_STATUS);
        }
    }

    private SortDirection parseSortDirection(String value) {
        try {
            return SortDirection.valueOf(value);
        } catch (IllegalArgumentException exception) {
            throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE, "sortDirection은 ASC 또는 DESC여야 합니다.");
        }
    }
}