package com.codeit.hrbank.controller;

import com.codeit.hrbank.service.EmployeeCountService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.codeit.hrbank.dto.response.EmployeeCountDto;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.service.EmployeeCountUnit;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/employees/stats")
public class EmployeeCountController {

    private final EmployeeCountService employeeCountService;

    @GetMapping("/trend")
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

        return employeeCountService.getTrend(startDate, endDate, countUnit);
    }
}
