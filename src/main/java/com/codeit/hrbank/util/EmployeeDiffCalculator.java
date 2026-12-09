package com.codeit.hrbank.util;

import com.codeit.hrbank.entity.type.ChangeLogType;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class EmployeeDiffCalculator {

    private EmployeeDiffCalculator() {
    }

    public record Snapshot(
            String name,
            String email,
            String employeeNumber,
            String department,
            String position,
            LocalDate hireDate,
            String status) {

        private Map<String, String> toMap() {
            Map<String, String> values = new LinkedHashMap<>();
            values.put("name", name);
            values.put("email", email);
            values.put("employeeNumber", employeeNumber);
            values.put("department", department);
            values.put("position", position);
            values.put("hireDate", hireDate == null ? null : hireDate.toString());
            values.put("status", status);
            return values;
        }
    }

    public record Diff(String propertyName, String before, String after) {
    }

    public static List<Diff> calculate(ChangeLogType type, Snapshot before, Snapshot after) {
        return switch (type) {
            case CREATED -> created(after);
            case UPDATED -> updated(before, after);
            case DELETED -> deleted(before);
        };
    }

    public static List<Diff> created(Snapshot after) {
        List<Diff> diffs = new ArrayList<>();
        after.toMap().forEach((property, value) -> {
            if (value != null) {
                diffs.add(new Diff(property, null, value));
            }
        });
        return diffs;
    }

    public static List<Diff> updated(Snapshot before, Snapshot after) {
        Map<String, String> beforeValues = before.toMap();
        Map<String, String> afterValues = after.toMap();
        List<Diff> diffs = new ArrayList<>();
        beforeValues.forEach((property, beforeValue) -> {
            String afterValue = afterValues.get(property);
            if (!Objects.equals(beforeValue, afterValue)) {
                diffs.add(new Diff(property, beforeValue, afterValue));
            }
        });
        return diffs;
    }

    public static List<Diff> deleted(Snapshot before) {
        List<Diff> diffs = new ArrayList<>();
        before.toMap().forEach((property, value) -> {
            if (value != null) {
                diffs.add(new Diff(property, value, null));
            }
        });
        return diffs;
    }
}
