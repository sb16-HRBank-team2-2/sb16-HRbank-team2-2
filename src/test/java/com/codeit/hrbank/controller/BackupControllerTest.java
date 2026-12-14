package com.codeit.hrbank.controller;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codeit.hrbank.dto.response.BackupDto;
import com.codeit.hrbank.entity.type.BackupStatus;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.exception.GlobalExceptionHandler;
import com.codeit.hrbank.service.BackupQueryService;
import com.codeit.hrbank.service.BackupService;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class BackupControllerTest {

    private static final String URL = "/api/backups";
    private static final String CLIENT_IP = "203.0.113.10";
    private static final Instant STARTED_AT = Instant.parse("2026-12-09T03:00:00Z");

    private final BackupService backupService = mock(BackupService.class);
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        // 실제 HTTP 매핑과 공통 예외 응답을 검증하고 백업 실행만 대역으로 대체한다.
        mockMvc = MockMvcBuilders.standaloneSetup(new BackupController(backupService, mock(BackupQueryService.class)))
                .setControllerAdvice(new GlobalExceptionHandler())
                .defaultResponseCharacterEncoding(StandardCharsets.UTF_8)
                .build();
    }

    @Test
    void returnsCompletedBackupAndPassesExtractedIp() throws Exception {
        given(backupService.runBackup(CLIENT_IP)).willReturn(backup(BackupStatus.COMPLETED, 30L));

        mockMvc.perform(post(URL).header("X-Forwarded-For", CLIENT_IP + ", 192.0.2.1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.worker").value(CLIENT_IP))
                .andExpect(jsonPath("$.startedAt").isString())
                .andExpect(jsonPath("$.endedAt").isString())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.fileId").value(30));

        verify(backupService).runBackup(CLIENT_IP);
    }

    @Test
    void returnsSkippedBackupAndUsesRemoteAddressWithoutForwardedHeader() throws Exception {
        given(backupService.runBackup(CLIENT_IP)).willReturn(backup(BackupStatus.SKIPPED, null));

        mockMvc.perform(post(URL).with(request -> {
                    request.setRemoteAddr(CLIENT_IP);
                    return request;
                }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SKIPPED"))
                .andExpect(jsonPath("$.fileId").value(nullValue()));

        verify(backupService).runBackup(CLIENT_IP);
    }

    @Test
    void returnsCommonErrorResponseForFailedBackup() throws Exception {
        given(backupService.runBackup(CLIENT_IP)).willReturn(backup(BackupStatus.FAILED, 31L));

        mockMvc.perform(post(URL).header("X-Forwarded-For", CLIENT_IP))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value(ErrorCode.BACKUP_FAILED.getMessage()))
                .andExpect(jsonPath("$.timestamp").isString())
                .andExpect(jsonPath("$.fileId").doesNotExist());
    }

    private BackupDto backup(BackupStatus status, Long fileId) {
        return new BackupDto(10L, CLIENT_IP, STARTED_AT, STARTED_AT.plusSeconds(1), status, fileId);
    }

    // 공통 서비스의 충돌 예외가 수동 API에서 409로 매핑되는지 검증한다.
    @Test
    void returnsConflictWhenBackupIsAlreadyRunning() throws Exception {
        given(backupService.runBackup(CLIENT_IP))
                .willThrow(new BusinessException(ErrorCode.BACKUP_ALREADY_IN_PROGRESS));

        mockMvc.perform(post(URL).header("X-Forwarded-For", CLIENT_IP))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(ErrorCode.BACKUP_ALREADY_IN_PROGRESS.getMessage()));
    }
}
