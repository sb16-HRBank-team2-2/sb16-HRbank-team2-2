package com.codeit.hrbank.employee.controller;

import com.codeit.hrbank.employee.dto.request.EmployeeCreateRequest;
import com.codeit.hrbank.employee.dto.request.EmployeeUpdateRequest;
import com.codeit.hrbank.employee.service.EmployeeService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;

    @PostMapping
    public ResponseEntity<Void> create(
            @Valid @RequestBody EmployeeCreateRequest request,
            HttpServletRequest httpServletRequest
    ) {
        employeeService.create(
                request.name(),
                request.email(),
                request.employeeNumber(),
                request.departmentId(),
                request.position(),
                request.hireDate(),
                request.profileImageId(),
                request.memo(),
                httpServletRequest
        );

        return ResponseEntity.status(201).build();
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> update(
            @PathVariable Long id,
            @Valid @RequestBody EmployeeUpdateRequest request,
            HttpServletRequest httpServletRequest
    ) {
        employeeService.update(
                id,
                request.name(),
                request.email(),
                request.departmentId(),
                request.position(),
                request.hireDate(),
                request.profileImageId(),
                request.memo(),
                httpServletRequest
        );

        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @RequestParam(required = false) String memo,
            HttpServletRequest httpServletRequest
    ) {
        employeeService.delete(
                id,
                memo,
                httpServletRequest
        );

        return ResponseEntity.noContent().build();
    }
}