package com.codeit.hrbank.controller;

import com.codeit.hrbank.dto.response.BackupDto;
import com.codeit.hrbank.entity.type.BackupStatus;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.service.BackupService;
import com.codeit.hrbank.util.ClientIpExtractor;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/backups")
public class BackupController {

  private final BackupService backupService;

  // 공통 IP 추출 기준을 적용하고 백업 실행은 수동·자동 공통 서비스에 맡긴다.
  @PostMapping
  public ResponseEntity<BackupDto> createBackup(HttpServletRequest request) {
    BackupDto result = backupService.runBackup(ClientIpExtractor.extract(request));

    // 서비스에서 실패 이력을 기록한 뒤 반환하므로 HTTP 오류 변환은 여기서 한다.
    if (result.status() == BackupStatus.FAILED) {
      throw new BusinessException(ErrorCode.BACKUP_FAILED);
    }
    return ResponseEntity.ok(result);
  }
}
