package com.codeit.hrbank.controller;

import com.codeit.hrbank.dto.request.ChangeLogSearchRequest;
import com.codeit.hrbank.dto.response.ChangeLogDetailDto;
import com.codeit.hrbank.dto.response.ChangeLogDto;
import com.codeit.hrbank.dto.response.CursorPageResponse;
import com.codeit.hrbank.service.ChangeLogService;
import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/change-logs")
public class ChangeLogController {

    private final ChangeLogService changeLogService;

    @GetMapping
    public ResponseEntity<CursorPageResponse<ChangeLogDto>> search(
            @Valid @ModelAttribute ChangeLogSearchRequest request) {
        return ResponseEntity.ok(changeLogService.search(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ChangeLogDetailDto> findDetail(@PathVariable Long id) {
        return ResponseEntity.ok(changeLogService.findDetail(id));
    }
}
