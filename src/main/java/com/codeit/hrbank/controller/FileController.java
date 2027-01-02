package com.codeit.hrbank.controller;

import com.codeit.hrbank.dto.response.FileDownloadDto;
import com.codeit.hrbank.service.StoredFileService;

import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private final StoredFileService storedFileService;

    @GetMapping("/{id}/download")
    public ResponseEntity<InputStreamResource> download(@PathVariable("id") Long id) {
        FileDownloadDto file = storedFileService.download(id);

        MediaType contentType = MediaType.APPLICATION_OCTET_STREAM;
        try {
            MediaType storedType = MediaType.parseMediaType(file.contentType());
            if (storedType.isConcrete()) {
                contentType = storedType;
            }
        } catch (InvalidMediaTypeException ignored) {
            // 저장된 MIME 타입이 잘못되면 기본 바이너리 타입을 사용하기
        }

        String fileName = UriUtils.encode(file.fileName(), StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .contentType(contentType).contentLength(file.size())
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename*=UTF-8''" + fileName)
                .body(new InputStreamResource(file.inputStream()));
    }
}
