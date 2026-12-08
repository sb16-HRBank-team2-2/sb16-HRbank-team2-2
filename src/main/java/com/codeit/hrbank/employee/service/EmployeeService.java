package com.codeit.hrbank.employee.service;

import com.codeit.hrbank.changelog.entity.ChangeLog;
import com.codeit.hrbank.changelog.entity.ChangeLogDiff;
import com.codeit.hrbank.changelog.entity.ChangeType;
import com.codeit.hrbank.changelog.repository.ChangeLogDiffRepository;
import com.codeit.hrbank.changelog.repository.ChangeLogRepository;
import com.codeit.hrbank.department.repository.DepartmentRepository;
import com.codeit.hrbank.employee.entity.Employee;
import com.codeit.hrbank.employee.repository.EmployeeRepository;
import com.codeit.hrbank.global.exception.ResourceNotFoundException;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final ChangeLogRepository changeLogRepository;
    private final ChangeLogDiffRepository changeLogDiffRepository;

    @Transactional
    public Employee create(
            String name,
            String email,
            String employeeNumber,
            Long departmentId,
            String position,
            LocalDate hireDate,
            Long profileImageId,
            String memo,
            HttpServletRequest request
    ) {
        validateDepartment(departmentId);

        if (employeeRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("이미 존재하는 이메일입니다.");
        }

        if (employeeRepository.existsByEmployeeNumber(employeeNumber)) {
            throw new IllegalArgumentException("이미 존재하는 사번입니다.");
        }

        Employee employee = new Employee(
                name,
                email,
                employeeNumber,
                departmentId,
                position,
                hireDate,
                profileImageId
        );

        employeeRepository.save(employee);

        ChangeLog changeLog = saveChangeLog(
                ChangeType.CREATED,
                employee,
                memo,
                extractIp(request)
        );

        addDiff(changeLog, "name", null, name);
        addDiff(changeLog, "email", null, email);
        addDiff(changeLog, "employeeNumber", null, employeeNumber);
        addDiff(changeLog, "departmentId", null, departmentId);
        addDiff(changeLog, "position", null, position);
        addDiff(changeLog, "hireDate", null, hireDate);
        addDiff(changeLog, "status", null, "ACTIVE");
        addDiff(changeLog, "profileImageId", null, profileImageId);

        return employee;
    }

    @Transactional
    public Employee update(
            Long id,
            String name,
            String email,
            Long departmentId,
            String position,
            LocalDate hireDate,
            Long profileImageId,
            String memo,
            HttpServletRequest request
    ) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("직원을 찾을 수 없습니다."));

        validateDepartment(departmentId);

        if (!employee.getEmail().equals(email)
                && employeeRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("이미 존재하는 이메일입니다.");
        }

        boolean hasChanges =
                !Objects.equals(employee.getName(), name)
                        || !Objects.equals(employee.getEmail(), email)
                        || !Objects.equals(employee.getDepartmentId(), departmentId)
                        || !Objects.equals(employee.getPosition(), position)
                        || !Objects.equals(employee.getHireDate(), hireDate)
                        || !Objects.equals(employee.getProfileImageId(), profileImageId);

        if (hasChanges) {
            ChangeLog changeLog = saveChangeLog(
                    ChangeType.UPDATED,
                    employee,
                    memo,
                    extractIp(request)
            );

            addDiff(changeLog, "name", employee.getName(), name);
            addDiff(changeLog, "email", employee.getEmail(), email);
            addDiff(changeLog, "departmentId", employee.getDepartmentId(), departmentId);
            addDiff(changeLog, "position", employee.getPosition(), position);
            addDiff(changeLog, "hireDate", employee.getHireDate(), hireDate);
            addDiff(changeLog, "profileImageId", employee.getProfileImageId(), profileImageId);
        }

        employee.update(
                name,
                email,
                departmentId,
                position,
                hireDate,
                profileImageId
        );

        return employee;
    }

    @Transactional
    public void delete(
            Long id,
            String memo,
            HttpServletRequest request
    ) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("직원을 찾을 수 없습니다."));

        ChangeLog changeLog = saveChangeLog(
                ChangeType.DELETED,
                employee,
                memo,
                extractIp(request)
        );

        addDiff(changeLog, "name", employee.getName(), null);
        addDiff(changeLog, "email", employee.getEmail(), null);
        addDiff(changeLog, "employeeNumber", employee.getEmployeeNumber(), null);
        addDiff(changeLog, "departmentId", employee.getDepartmentId(), null);
        addDiff(changeLog, "position", employee.getPosition(), null);
        addDiff(changeLog, "hireDate", employee.getHireDate(), null);
        addDiff(changeLog, "status", employee.getStatus(), null);
        addDiff(changeLog, "profileImageId", employee.getProfileImageId(), null);

        employeeRepository.delete(employee);
    }

    private ChangeLog saveChangeLog(
            ChangeType type,
            Employee employee,
            String memo,
            String ipAddress
    ) {
        ChangeLog changeLog = new ChangeLog(
                type.name(),
                employee.getEmployeeNumber(),
                employee.getName(),
                memo,
                ipAddress
        );

        return changeLogRepository.save(changeLog);
    }

    private void addDiff(
            ChangeLog changeLog,
            String propertyName,
            Object before,
            Object after
    ) {
        if (Objects.equals(before, after)) {
            return;
        }

        ChangeLogDiff diff = new ChangeLogDiff(
                changeLog,
                propertyName,
                stringify(before),
                stringify(after)
        );

        changeLogDiffRepository.save(diff);
    }

    private String stringify(Object value) {
        return value == null ? null : value.toString();
    }

    private void validateDepartment(Long departmentId) {
        if (!departmentRepository.existsById(departmentId)) {
            throw new IllegalArgumentException("부서를 찾을 수 없습니다.");
        }
    }

    private String extractIp(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");

        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }

        return request.getRemoteAddr();
    }
}