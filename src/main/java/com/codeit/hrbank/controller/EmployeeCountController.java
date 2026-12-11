package com.codeit.hrbank.controller;

import com.codeit.hrbank.dto.response.EmployeeCountDto;
import com.codeit.hrbank.dto.response.EmployeeDistributionDto;
import com.codeit.hrbank.entity.type.EmployeeStatus;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.service.EmployeeCountService;
import com.codeit.hrbank.service.EmployeeCountUnit;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoField;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/employees")
public class EmployeeCountController {

    private static final int MAX_TREND_PERIODS = 366;

    private final EmployeeCountService employeeCountService;

    @GetMapping("/count")
    public long countEmployees(
            @RequestParam(name = "status", required = false) EmployeeStatus status,
            @RequestParam(name = "fromDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(name = "toDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        return employeeCountService.countEmployees(status, fromDate, toDate);
    }

    @GetMapping("/stats/distribution")
    public List<EmployeeDistributionDto> getDistribution(
            @RequestParam(name = "groupBy", defaultValue = "department") String groupBy,
            @RequestParam(name = "status", required = false) EmployeeStatus status
    ) {
        return employeeCountService.getDistribution(groupBy, status);
    }

    @GetMapping("/stats/trend")
    public List<EmployeeCountDto> getTrend(
            @RequestParam(name = "from", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(name = "unit", defaultValue = "month") String unit) {
        EmployeeCountUnit countUnit;
        try {
            countUnit = EmployeeCountUnit.valueOf(unit.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.INVALID_TIME_UNIT);
        }

        LocalDate endDate = to;
        if (endDate == null) {
            endDate = LocalDate.now();
        }

        LocalDate startDate = from;
        if (startDate == null) {
            startDate = switch (countUnit) {
                case DAY -> endDate.minusDays(11);
                case WEEK -> endDate.minusWeeks(11);
                case MONTH -> endDate.minusMonths(11);
                case QUARTER -> endDate.minusMonths(33);
                case YEAR -> endDate.minusYears(11);
            };
        }

        if (startDate.isAfter(endDate)) {
            throw new BusinessException(ErrorCode.INVALID_DATE_RANGE);
        }

        long periodCount =
                getPeriodIndex(endDate, countUnit) - getPeriodIndex(startDate, countUnit) + 1;
        if (periodCount > MAX_TREND_PERIODS) {
            throw new BusinessException(
                    ErrorCode.INVALID_DATE_RANGE,
                    "한 번에 최대 " + MAX_TREND_PERIODS + "개 구간까지 조회할 수 있습니다.");
        }

        return employeeCountService.getTrend(startDate, endDate, countUnit);
    }

    private long getPeriodIndex(LocalDate date, EmployeeCountUnit unit) {
        return switch (unit) {
            case DAY -> date.toEpochDay();
            case WEEK -> {
                LocalDate monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                yield Math.floorDiv(monday.toEpochDay(), 7);
            }
            case MONTH -> date.getLong(ChronoField.PROLEPTIC_MONTH);
            case QUARTER -> Math.floorDiv(date.getLong(ChronoField.PROLEPTIC_MONTH), 3);
            case YEAR -> date.getYear();
        };
    }
}
