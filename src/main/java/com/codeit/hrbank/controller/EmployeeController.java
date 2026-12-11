package com.codeit.hrbank.controller;

import com.codeit.hrbank.dto.request.EmployeeCreateRequest;
import com.codeit.hrbank.dto.request.EmployeePageRequest;
import com.codeit.hrbank.dto.request.EmployeeSearchRequest;
import com.codeit.hrbank.dto.request.EmployeeUpdateRequest;
import com.codeit.hrbank.dto.response.CursorPageResponse;
import com.codeit.hrbank.dto.response.EmployeeDto;
import com.codeit.hrbank.service.EmployeeService;
import com.codeit.hrbank.util.ClientIpExtractor;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/employees")
public class EmployeeController {

    private final EmployeeService employeeService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<EmployeeDto> createEmployee(
            @Valid @RequestPart("employee") EmployeeCreateRequest request,
            @RequestPart(value = "profile", required = false) MultipartFile profile,
            HttpServletRequest httpRequest
    ) {
        String ipAddress = ClientIpExtractor.extract(httpRequest);
        EmployeeDto response = employeeService.create(request,profile,ipAddress);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<EmployeeDto> getEmployee(@PathVariable Long id) {
        EmployeeDto response = employeeService.get(id);
        return ResponseEntity.ok().body(response);
    }

    // 프로필 이미지 교체는 #36에서 처리한다.
    @PatchMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<EmployeeDto> updateEmployee(
            @PathVariable Long id,
            @Valid @RequestPart("employee") EmployeeUpdateRequest request,
            @RequestPart(value = "profile", required = false) MultipartFile profile,
            HttpServletRequest httpRequest
    ) {
        String ipAddress = ClientIpExtractor.extract(httpRequest);
        EmployeeDto response = employeeService.update(id, request, profile, ipAddress);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEmployee(
            @PathVariable Long id,
            HttpServletRequest httpRequest
    ) {
        String ipAddress = ClientIpExtractor.extract(httpRequest);
        employeeService.delete(id, ipAddress);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<CursorPageResponse<EmployeeDto>> searchEmployee(
            @ModelAttribute EmployeeSearchRequest searchRequest,
            @Valid @ModelAttribute EmployeePageRequest pageRequest
    ) {
        CursorPageResponse<EmployeeDto> response =
                employeeService.search(searchRequest, pageRequest);

        return ResponseEntity.ok(response);
    }
}
