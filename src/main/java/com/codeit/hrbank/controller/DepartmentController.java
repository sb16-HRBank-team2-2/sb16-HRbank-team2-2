package com.codeit.hrbank.controller;

import com.codeit.hrbank.dto.request.DepartmentCreateRequest;
import com.codeit.hrbank.dto.response.DepartmentCreateResponse;
import com.codeit.hrbank.service.DepartmentService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/departments")
public class DepartmentController {

    private final DepartmentService departmentService;

    @PostMapping
    public ResponseEntity<DepartmentCreateResponse> createDepartment(
            @RequestBody @Valid DepartmentCreateRequest req
            ) {
        DepartmentCreateResponse response = departmentService.create(req);
        return ResponseEntity.ok().body(response);
    }


}
