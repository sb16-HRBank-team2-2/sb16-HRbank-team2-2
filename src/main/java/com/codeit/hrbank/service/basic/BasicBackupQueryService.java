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
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BasicBackupQueryService implements BackupQueryService {

    private static final int MIN_PAGE_SIZE = 1;
    private static final int MAX_PAGE_SIZE = 100;

    private final BackupRepository backupRepository;

    // #37의 정렬 기준을 그대로 사용하고 조회 트랜잭션 안에서 파일 ID까지 변환한다.
    @Override
    @Transactional(readOnly = true)
    public Optional<BackupDto> findLatest(String status) {
        BackupStatus requestedStatus = status == null ? BackupStatus.COMPLETED : parseStatus(status);
        return backupRepository.findFirstByStatusOrderByStartedAtDescIdDesc(requestedStatus)
                .map(this::toDto);
    }

    // 조회 트랜잭션 안에서 파일 ID까지 읽고, 저장소의 커서와 전체 건수를 보존한다.
    @Override
    @Transactional(readOnly = true)
    public CursorPageResponse<BackupDto> search(BackupSearchRequest request) {
        validateSearchOptions(request);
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

    // 날짜 한쪽만 지정하거나 시작과 종료가 같은 범위는 허용한다.
    private void validateSearchOptions(BackupSearchRequest request) {
        if (request.startedAtFrom() != null
                && request.startedAtTo() != null
                && request.startedAtFrom().isAfter(request.startedAtTo())) {
            throw new BusinessException(
                    ErrorCode.INVALID_DATE_RANGE, "startedAtFrom은 startedAtTo 이하여야 합니다.");
        }

        if (request.size() < MIN_PAGE_SIZE || request.size() > MAX_PAGE_SIZE) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT_VALUE,
                    "size는 %d 이상 %d 이하여야 합니다.".formatted(MIN_PAGE_SIZE, MAX_PAGE_SIZE));
        }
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
