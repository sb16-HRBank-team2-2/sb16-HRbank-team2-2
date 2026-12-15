package com.codeit.hrbank.service.basic;

import com.codeit.hrbank.dto.request.EmployeeSearchRequest;
import com.codeit.hrbank.dto.response.EmployeeCountDto;
import com.codeit.hrbank.dto.response.EmployeeDistributionDto;
import com.codeit.hrbank.entity.type.EmployeeStatus;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.repository.EmployeeRepository;
import com.codeit.hrbank.service.EmployeeCountService;
import com.codeit.hrbank.service.EmployeeCountUnit;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.temporal.TemporalAdjusters;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BasicEmployeeCountService implements EmployeeCountService {

    private final EmployeeRepository employeeRepository;

    @Override
    public List<EmployeeCountDto> getTrend(
            LocalDate from, LocalDate to, EmployeeCountUnit unit) {
        List<EmployeeCountDto> result = new ArrayList<>();
        LocalDate periodStart = from;
        long previousCount = 0;

        while (!periodStart.isAfter(to)) {
            LocalDate periodEnd = getPeriodEnd(periodStart, unit);
            if (periodEnd.isAfter(to)) {
                periodEnd = to;
            }

            long count = employeeRepository.countEmployeesOn(periodEnd);
            long change = result.isEmpty() ? 0 : count - previousCount;
            double changeRate = previousCount == 0 ? 0.0 : change * 100.0 / previousCount;
            result.add(new EmployeeCountDto(periodEnd, count, change, changeRate));

            if (periodEnd.equals(to)) {
                break;
            }
            previousCount = count;
            periodStart = periodEnd.plusDays(1);
        }

        return result;
    }

    @Override
    public long countEmployees(EmployeeStatus status, LocalDate fromDate, LocalDate toDate) {
        LocalDate endDate = null;

        if (fromDate != null) {
            endDate = toDate == null ? LocalDate.now() : toDate;

            if (fromDate.isAfter(endDate)) {
                throw new BusinessException(ErrorCode.INVALID_DATE_RANGE);
            }
        }

        EmployeeSearchRequest searchRequest = new EmployeeSearchRequest(
                null, null, null, null, fromDate, endDate, status
        );

        return employeeRepository.countBySearchConditions(searchRequest);
    }

    @Override
    public List<EmployeeDistributionDto> getDistribution(
            String groupBy,
            EmployeeStatus status
    ) {
        List<EmployeeRepository.DistributionCount> groups = switch (groupBy) {
            case "department" -> employeeRepository.countGroupedByDepartment(status);
            case "position" -> employeeRepository.countGroupedByPosition(status);
            default -> throw new BusinessException(ErrorCode.INVALID_GROUP_BY);
        };

        long total = groups.stream()
                .mapToLong(EmployeeRepository.DistributionCount::getCount)
                .sum();

        return groups.stream()
                .map(group -> new EmployeeDistributionDto(
                        group.getGroupKey(),
                        group.getCount(),
                        group.getCount() * 100.0 / total
                ))
                .toList();
    }

    private LocalDate getPeriodEnd(LocalDate date, EmployeeCountUnit unit) {
        return switch (unit) {
            case DAY -> date;
            case WEEK -> date.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
            case MONTH -> date.with(TemporalAdjusters.lastDayOfMonth());
            case QUARTER -> {
                int lastMonth = date.getMonth().firstMonthOfQuarter().getValue() + 2;
                yield date.withMonth(lastMonth).with(TemporalAdjusters.lastDayOfMonth());
            }
            case YEAR -> date.with(TemporalAdjusters.lastDayOfYear());
        };
    }
}