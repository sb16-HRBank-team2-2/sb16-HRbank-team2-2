package com.codeit.hrbank.service.basic;

import com.codeit.hrbank.dto.request.ChangeLogSearchRequest;
import com.codeit.hrbank.dto.response.ChangeLogDetailDto;
import com.codeit.hrbank.dto.response.ChangeLogDto;
import com.codeit.hrbank.dto.response.CursorPageResponse;
import com.codeit.hrbank.entity.ChangeLog;
import com.codeit.hrbank.entity.type.ChangeLogType;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.mapper.ChangeLogMapper;
import com.codeit.hrbank.repository.ChangeLogRepository;
import com.codeit.hrbank.repository.EmployeeRepository;
import com.codeit.hrbank.service.ChangeLogService;
import com.codeit.hrbank.util.EmployeeDiffCalculator;
import com.codeit.hrbank.util.EmployeeDiffCalculator.Diff;
import com.codeit.hrbank.util.EmployeeDiffCalculator.Snapshot;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BasicChangeLogService implements ChangeLogService {

    private final ChangeLogRepository changeLogRepository;
    private final ChangeLogMapper changeLogMapper;
    private final EmployeeRepository employeeRepository;

    @Override
    @Transactional
    public void record(ChangeLogType type, Snapshot before, Snapshot after,
            String memo, String ipAddress) {
        Objects.requireNonNull(type, "type은 필수입니다.");
        Snapshot target = (type == ChangeLogType.DELETED) ? before : after;
        Objects.requireNonNull(target, type + " 이력에는 대상 직원 정보가 필요합니다.");
        if (type == ChangeLogType.UPDATED) {
            Objects.requireNonNull(before, "UPDATED 이력에는 변경 전 정보가 필요합니다.");
        }

        List<Diff> diffs = EmployeeDiffCalculator.calculate(type, before, after);
        if (type == ChangeLogType.UPDATED && diffs.isEmpty()) {
            return;
        }

        ChangeLog changeLog = ChangeLog.create(
                type, target.employeeNumber(), target.name(), memo, ipAddress);
        diffs.forEach(diff -> changeLog.addDiff(diff.propertyName(), diff.before(), diff.after()));
        changeLogRepository.save(changeLog);
    }

    @Override
    public ChangeLogDetailDto findDetail(Long id) {
        ChangeLog changeLog = changeLogRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.CHANGE_LOG_NOT_FOUND));
        Long profileImageId = findCurrentProfileImageId(changeLog.getEmployeeNumber());
        return changeLogMapper.toDetailDto(changeLog, profileImageId);
    }

    // 이력 대상 직원의 현재 프로필 이미지 id. 직원이 삭제됐거나 프로필이 없으면 null이다.
    private Long findCurrentProfileImageId(String employeeNumber) {
        if (employeeNumber == null) {
            return null;
        }
        return employeeRepository.findProfileImageIdByEmployeeNumber(employeeNumber).orElse(null);
    }

    @Override
    public long count(Instant fromDate, Instant toDate) {
        // 대시보드는 파라미터 없이 호출하므로 기본값은 최근 7일이다.
        Instant to = toDate != null ? toDate : Instant.now();
        Instant from = fromDate != null ? fromDate : to.minus(Duration.ofDays(7));
        if (from.isAfter(to)) {
            throw new BusinessException(ErrorCode.INVALID_DATE_RANGE);
        }
        return changeLogRepository.countByAtBetween(from, to);
    }

    @Override
    public CursorPageResponse<ChangeLogDto> search(ChangeLogSearchRequest request) {
        request.validate();

        List<ChangeLog> rows = changeLogRepository.searchByCursor(request);
        boolean hasNext = rows.size() > request.size();
        List<ChangeLog> page = hasNext ? rows.subList(0, request.size()) : rows;

        String nextCursor = null;
        Long nextIdAfter = null;
        if (hasNext) {
            ChangeLog last = page.get(page.size() - 1);
            nextCursor = switch (request.resolveSortField()) {
                case AT -> last.getAt().toString();
                case IP_ADDRESS -> last.getIpAddress();
            };
            nextIdAfter = last.getId();
        }

        List<ChangeLogDto> content = page.stream().map(changeLogMapper::toDto).toList();
        long totalElements = changeLogRepository.countByCondition(request);
        return new CursorPageResponse<>(content, nextCursor, nextIdAfter, content.size(),
                totalElements, hasNext);
    }
}
