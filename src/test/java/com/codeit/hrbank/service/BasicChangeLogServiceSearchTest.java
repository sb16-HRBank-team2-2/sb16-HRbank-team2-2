package com.codeit.hrbank.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.codeit.hrbank.dto.request.ChangeLogSearchRequest;
import com.codeit.hrbank.dto.response.ChangeLogDto;
import com.codeit.hrbank.dto.response.CursorPageResponse;
import com.codeit.hrbank.entity.ChangeLog;
import com.codeit.hrbank.entity.type.ChangeLogType;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.mapper.ChangeLogMapper;
import com.codeit.hrbank.repository.ChangeLogRepository;
import com.codeit.hrbank.service.basic.BasicChangeLogService;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class BasicChangeLogServiceSearchTest {

    @Mock
    private ChangeLogRepository changeLogRepository;

    @Spy
    private ChangeLogMapper changeLogMapper = Mappers.getMapper(ChangeLogMapper.class);

    @InjectMocks
    private BasicChangeLogService changeLogService;

    private ChangeLog changeLog(long id, String at, String ipAddress) {
        ChangeLog changeLog = ChangeLog.create(
                ChangeLogType.UPDATED, "EMP-001", "김철수", null, ipAddress);
        ReflectionTestUtils.setField(changeLog, "id", id);
        ReflectionTestUtils.setField(changeLog, "at", Instant.parse(at));
        return changeLog;
    }

    private ChangeLogSearchRequest request(int size, String sortField) {
        return new ChangeLogSearchRequest(null, null, null, null, null, null,
                null, null, size, sortField, "desc");
    }

    @Test
    @DisplayName("size보다 많이 조회되면 size만큼 반환하고 마지막 항목으로 다음 커서를 만든다")
    void hasNextWithAtCursor() {
        // given
        ChangeLogSearchRequest request = request(2, "at");
        given(changeLogRepository.searchByCursor(request)).willReturn(List.of(
                changeLog(9, "2026-12-09T00:00:00Z", "10.0.0.9"),
                changeLog(8, "2026-12-08T00:00:00Z", "10.0.0.8"),
                changeLog(7, "2026-12-07T00:00:00Z", "10.0.0.7")));
        given(changeLogRepository.countByCondition(request)).willReturn(5L);

        // when
        CursorPageResponse<ChangeLogDto> response = changeLogService.search(request);

        // then
        assertThat(response.content()).extracting(ChangeLogDto::id).containsExactly(9L, 8L);
        assertThat(response.hasNext()).isTrue();
        assertThat(response.nextCursor()).isEqualTo("2026-12-08T00:00:00Z");
        assertThat(response.nextIdAfter()).isEqualTo(8L);
        assertThat(response.size()).isEqualTo(2);
        assertThat(response.totalElements()).isEqualTo(5L);
    }

    @Test
    @DisplayName("IP 정렬이면 마지막 항목의 IP를 다음 커서로 사용한다")
    void hasNextWithIpCursor() {
        // given
        ChangeLogSearchRequest request = request(1, "ipAddress");
        given(changeLogRepository.searchByCursor(request)).willReturn(List.of(
                changeLog(3, "2026-12-03T00:00:00Z", "192.168.0.1"),
                changeLog(2, "2026-12-02T00:00:00Z", "10.0.0.1")));
        given(changeLogRepository.countByCondition(request)).willReturn(2L);

        // when
        CursorPageResponse<ChangeLogDto> response = changeLogService.search(request);

        // then
        assertThat(response.nextCursor()).isEqualTo("192.168.0.1");
        assertThat(response.nextIdAfter()).isEqualTo(3L);
    }

    @Test
    @DisplayName("마지막 페이지면 다음 커서 없이 hasNext=false를 반환한다")
    void lastPage() {
        // given
        ChangeLogSearchRequest request = request(2, "at");
        given(changeLogRepository.searchByCursor(request)).willReturn(List.of(
                changeLog(1, "2026-12-01T00:00:00Z", "10.0.0.1")));
        given(changeLogRepository.countByCondition(request)).willReturn(1L);

        // when
        CursorPageResponse<ChangeLogDto> response = changeLogService.search(request);

        // then
        assertThat(response.content()).hasSize(1);
        assertThat(response.hasNext()).isFalse();
        assertThat(response.nextCursor()).isNull();
        assertThat(response.nextIdAfter()).isNull();
        assertThat(response.size()).isEqualTo(1);
    }

    @Test
    @DisplayName("지원하지 않는 정렬 필드면 조회하지 않고 INVALID_SORT_FIELD 예외가 발생한다")
    void invalidSortField() {
        // given
        ChangeLogSearchRequest request = request(2, "memo");

        // when & then
        assertThatThrownBy(() -> changeLogService.search(request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_SORT_FIELD);
        verify(changeLogRepository, never()).searchByCursor(any());
    }
}
