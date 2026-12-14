package com.codeit.hrbank.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.mapper.ChangeLogMapper;
import com.codeit.hrbank.repository.ChangeLogRepository;
import com.codeit.hrbank.repository.EmployeeRepository;
import com.codeit.hrbank.service.basic.BasicChangeLogService;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ChangeLogCountServiceTest {

    private ChangeLogRepository changeLogRepository;
    private BasicChangeLogService service;

    @BeforeEach
    void setUp() {
        changeLogRepository = mock(ChangeLogRepository.class);
        service = new BasicChangeLogService(
                changeLogRepository, mock(ChangeLogMapper.class), mock(EmployeeRepository.class));
    }

    @Test
    @DisplayName("기간을 생략하면 최근 7일(7일 전 ~ 현재)로 조회한다")
    void defaultPeriodIsLastSevenDays() {
        // given
        given(changeLogRepository.countByAtBetween(any(), any())).willReturn(5L);
        Instant before = Instant.now();

        // when
        long count = service.count(null, null);

        // then
        Instant after = Instant.now();
        ArgumentCaptor<Instant> from = ArgumentCaptor.forClass(Instant.class);
        ArgumentCaptor<Instant> to = ArgumentCaptor.forClass(Instant.class);
        verify(changeLogRepository).countByAtBetween(from.capture(), to.capture());

        assertThat(count).isEqualTo(5L);
        assertThat(to.getValue()).isBetween(before, after);
        assertThat(Duration.between(from.getValue(), to.getValue())).isEqualTo(Duration.ofDays(7));
    }

    @Test
    @DisplayName("기간을 모두 주면 그대로 조회한다")
    void givenPeriodIsUsedAsIs() {
        // given
        Instant from = Instant.parse("2026-12-01T00:00:00Z");
        Instant to = Instant.parse("2026-12-10T00:00:00Z");

        // when
        service.count(from, to);

        // then
        verify(changeLogRepository).countByAtBetween(from, to);
    }

    @Test
    @DisplayName("종료 시각만 주면 시작 시각은 그 7일 전이다")
    void onlyToDateGiven() {
        // given
        Instant to = Instant.parse("2026-12-10T00:00:00Z");

        // when
        service.count(null, to);

        // then
        verify(changeLogRepository).countByAtBetween(Instant.parse("2026-12-03T00:00:00Z"), to);
    }

    @Test
    @DisplayName("시작 시각이 종료 시각보다 늦으면 400 예외를 던지고 조회하지 않는다")
    void invalidRange() {
        // given
        Instant from = Instant.parse("2026-12-10T00:00:00Z");
        Instant to = Instant.parse("2026-12-01T00:00:00Z");

        // when & then
        assertThatThrownBy(() -> service.count(from, to))
                .isInstanceOf(BusinessException.class);
        verify(changeLogRepository, never()).countByAtBetween(any(), any());
    }
}
