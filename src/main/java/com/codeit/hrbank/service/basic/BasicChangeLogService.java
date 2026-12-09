package com.codeit.hrbank.service.basic;

import com.codeit.hrbank.dto.response.ChangeLogDetailDto;
import com.codeit.hrbank.entity.ChangeLog;
import com.codeit.hrbank.entity.type.ChangeLogType;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.mapper.ChangeLogMapper;
import com.codeit.hrbank.repository.ChangeLogRepository;
import com.codeit.hrbank.service.ChangeLogService;
import com.codeit.hrbank.util.EmployeeDiffCalculator;
import com.codeit.hrbank.util.EmployeeDiffCalculator.Diff;
import com.codeit.hrbank.util.EmployeeDiffCalculator.Snapshot;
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
        return changeLogMapper.toDetailDto(changeLog);
    }
}
