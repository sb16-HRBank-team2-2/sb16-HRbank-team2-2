package com.codeit.hrbank.controller;

import com.codeit.hrbank.dto.request.DepartmentCreateRequest;
import com.codeit.hrbank.dto.request.DepartmentUpdateRequest;
import com.codeit.hrbank.dto.response.CursorPageResponse;
import com.codeit.hrbank.dto.response.DepartmentDto;
import com.codeit.hrbank.service.DepartmentService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/departments")
public class DepartmentController {

    private final DepartmentService departmentService;

    @GetMapping("/{id}")
    public ResponseEntity<DepartmentDto> get(@PathVariable Long id) {
        DepartmentDto departmentDto = departmentService.find(id);
        return ResponseEntity.ok().body(departmentDto);
    }

    @PostMapping
    public ResponseEntity<DepartmentDto> create(
            @RequestBody @Valid DepartmentCreateRequest req) {
        DepartmentDto response = departmentService.create(req);
        return ResponseEntity.ok().body(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        departmentService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}")
    public ResponseEntity<DepartmentDto> update(
            @PathVariable Long id,
            @RequestBody @Valid DepartmentUpdateRequest req) {
        DepartmentDto response = departmentService.update(id, req);
        return ResponseEntity.ok().body(response);
    }

    @GetMapping
    public ResponseEntity<CursorPageResponse<DepartmentDto>> search(
            @RequestParam(required = false) String nameOrDescription,
            @RequestParam(required = false) Long idAfter,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "establishedDate") String sortField,
            @RequestParam(defaultValue = "asc") String sortDirection) {

        return ResponseEntity.ok()
                .body(departmentService.search(nameOrDescription, idAfter, cursor,
                        size, sortField, sortDirection));
    }
}
