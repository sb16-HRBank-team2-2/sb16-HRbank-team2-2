package com.codeit.hrbank.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.codeit.hrbank.service.basic.BasicBackupSkipService;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BackupSkipServiceTest {

    private static final Instant STARTED_AT = Instant.parse("2026-12-09T03:00:00Z");

    private final BackupRequirementService requirementService = mock(BackupRequirementService.class);
    private final BackupHistoryService historyService = mock(BackupHistoryService.class);
    private final BackupSkipService skipService =
            new BasicBackupSkipService(requirementService, historyService);

    @Test
    @DisplayName("변경이 없으면 생략 이력을 저장하고 저장된 ID를 반환한다")
    void savesSkippedHistoryWhenBackupIsNotRequired() {
        // given
        given(requirementService.isBackupRequired()).willReturn(false);
        given(historyService.createSkipped(eq("system"), eq(STARTED_AT), any(Instant.class)))
                .willReturn(42L);

        // when & then
        assertThat(skipService.skipIfNotRequired("system", STARTED_AT)).contains(42L);

        // 작업자와 이번 요청의 시작 시각이 이력 저장에 전달됐는지 확인한다.
        verify(historyService).createSkipped(eq("system"), eq(STARTED_AT), any(Instant.class));
    }

    @Test
    @DisplayName("백업이 필요하면 생략 이력을 저장하지 않는다")
    void continuesWhenBackupIsRequired() {
        // given
        given(requirementService.isBackupRequired()).willReturn(true);

        // when & then
        assertThat(skipService.skipIfNotRequired("system", STARTED_AT)).isEmpty();

        // 백업을 계속할 분기에서는 생략 이력을 만들지 않는다.
        verifyNoInteractions(historyService);
    }
}
