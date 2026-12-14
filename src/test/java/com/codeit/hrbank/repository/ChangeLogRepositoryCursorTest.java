package com.codeit.hrbank.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.codeit.hrbank.dto.request.ChangeLogSearchRequest;
import com.codeit.hrbank.entity.ChangeLog;
import com.codeit.hrbank.entity.type.ChangeLogType;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.util.ReflectionTestUtils;

// 정렬 값이 같은 이력이 페이지 경계에 걸려도 누락·중복 없이 끝까지 조회되는지 확인한다.
// size=1로 넘기면 동률 그룹이 항상 페이지 사이에서 나뉘므로 id 보조 조건의 회귀를 잡을 수 있다.
@DataJpaTest(
        properties = {"spring.jpa.hibernate.ddl-auto=create-drop", "spring.sql.init.mode=never"})
class ChangeLogRepositoryCursorTest {

    private final ChangeLogRepository changeLogRepository;
    private final EntityManager entityManager;

    private Long r1;
    private Long r2;
    private Long r3;
    private Long r4;
    private Long r5;
    private Long r6;

    @Autowired
    ChangeLogRepositoryCursorTest(ChangeLogRepository changeLogRepository,
            EntityManager entityManager) {
        this.changeLogRepository = changeLogRepository;
        this.entityManager = entityManager;
    }

    @BeforeEach
    void setUp() {
        // r2와 r3는 시각이 같고, r1·r4와 r2·r5는 IP가 같다.
        r1 = save("2026-12-01T00:00:00Z", "10.0.0.2");
        r2 = save("2026-12-02T00:00:00Z", "10.0.0.1");
        r3 = save("2026-12-02T00:00:00Z", "10.0.0.3");
        r4 = save("2026-12-03T00:00:00Z", "10.0.0.2");
        r5 = save("2026-12-04T00:00:00Z", "10.0.0.1");
        r6 = save("2026-12-05T00:00:00Z", "192.168.0.1");
        entityManager.flush();
        entityManager.clear();
    }

    private Long save(String at, String ipAddress) {
        ChangeLog changeLog = ChangeLog.create(
                ChangeLogType.UPDATED, "EMP-001", "김철수", null, ipAddress);
        ReflectionTestUtils.setField(changeLog, "at", Instant.parse(at));
        entityManager.persist(changeLog);
        return changeLog.getId();
    }

    private ChangeLogSearchRequest request(String sortField, String sortDirection, int size,
            String cursor, Long idAfter) {
        return new ChangeLogSearchRequest(null, null, null, null, null, null,
                idAfter, cursor, size, sortField, sortDirection);
    }

    /**
     * 마지막 페이지까지 조회한다.
     * withCursor가 true면 cursor와 idAfter를 함께, false면 idAfter만 다음 요청에 보낸다.
     */
    private List<Long> pageThrough(String sortField, String sortDirection, int size,
            boolean withCursor) {
        List<Long> ids = new ArrayList<>();
        String cursor = null;
        Long idAfter = null;
        for (int guard = 0; guard < 20; guard++) {
            List<ChangeLog> rows = changeLogRepository.searchByCursor(
                    request(sortField, sortDirection, size, cursor, idAfter));
            boolean hasNext = rows.size() > size;
            List<ChangeLog> page = hasNext ? rows.subList(0, size) : rows;
            page.forEach(row -> ids.add(row.getId()));
            if (!hasNext) {
                return ids;
            }
            ChangeLog last = page.get(page.size() - 1);
            if (withCursor) {
                cursor = "at".equals(sortField) ? last.getAt().toString() : last.getIpAddress();
            }
            idAfter = last.getId();
        }
        throw new AssertionError("페이지가 끝나지 않습니다.");
    }

    @Test
    @DisplayName("기본 정렬(시각 내림차순)에서 size보다 하나 더 조회해 다음 페이지 여부를 알 수 있다")
    void fetchesSizePlusOne() {
        // when
        List<ChangeLog> rows = changeLogRepository.searchByCursor(
                request(null, null, 2, null, null));

        // then
        assertThat(rows).extracting(ChangeLog::getId).containsExactly(r6, r5, r4);
    }

    @Test
    @DisplayName("시각 내림차순으로 한 건씩 끝까지 넘기면 같은 시각의 이력도 누락·중복 없이 조회된다")
    void pageThroughAtDesc() {
        // when & then
        assertThat(pageThrough("at", "desc", 1, true)).containsExactly(r6, r5, r4, r3, r2, r1);
    }

    @Test
    @DisplayName("시각 오름차순으로 한 건씩 끝까지 넘기면 같은 시각은 id 오름차순으로 조회된다")
    void pageThroughAtAsc() {
        // when & then
        assertThat(pageThrough("at", "asc", 1, true)).containsExactly(r1, r2, r3, r4, r5, r6);
    }

    @Test
    @DisplayName("IP 오름차순으로 한 건씩 끝까지 넘기면 같은 IP의 이력도 누락·중복 없이 조회된다")
    void pageThroughIpAsc() {
        // when & then
        assertThat(pageThrough("ipAddress", "asc", 1, true))
                .containsExactly(r2, r5, r1, r4, r3, r6);
    }

    @Test
    @DisplayName("IP 내림차순으로 한 건씩 끝까지 넘기면 같은 IP는 id 내림차순으로 조회된다")
    void pageThroughIpDesc() {
        // when & then
        assertThat(pageThrough("ipAddress", "desc", 1, true))
                .containsExactly(r6, r3, r4, r1, r5, r2);
    }

    @Test
    @DisplayName("cursor 없이 idAfter만 보내도 IP 오름차순에서 누락·중복 없이 조회된다")
    void pageThroughIpAscWithIdAfterOnly() {
        // when & then
        assertThat(pageThrough("ipAddress", "asc", 1, false))
                .containsExactly(r2, r5, r1, r4, r3, r6);
    }

    @Test
    @DisplayName("cursor 없이 idAfter만 보내도 IP 내림차순에서 누락·중복 없이 조회된다")
    void pageThroughIpDescWithIdAfterOnly() {
        // when & then
        assertThat(pageThrough("ipAddress", "desc", 1, false))
                .containsExactly(r6, r3, r4, r1, r5, r2);
    }

    @Test
    @DisplayName("cursor 없이 idAfter만 보내도 시각 정렬에서 누락·중복 없이 조회된다")
    void pageThroughAtDescWithIdAfterOnly() {
        // when & then
        assertThat(pageThrough("at", "desc", 1, false))
                .containsExactly(r6, r5, r4, r3, r2, r1);
    }

    @Test
    @DisplayName("시각 정렬에서 커서가 시각 형식이 아니면 INVALID_CURSOR 예외가 발생한다")
    void invalidAtCursor() {
        // when & then
        assertThatThrownBy(() -> changeLogRepository.searchByCursor(
                request("at", "desc", 2, "not-a-time", 1L)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_CURSOR);
    }

    @Test
    @DisplayName("cursor 없이 존재하지 않는 idAfter를 보내면 INVALID_CURSOR 예외가 발생한다")
    void unknownIdAfter() {
        // when & then
        assertThatThrownBy(() -> changeLogRepository.searchByCursor(
                request("ipAddress", "asc", 2, null, 999_999L)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_CURSOR);
    }

    @Test
    @DisplayName("idAfter 없이 cursor만 보내면 동률 누락을 막기 위해 INVALID_INPUT_VALUE 예외가 발생한다")
    void cursorWithoutIdAfter() {
        // when & then
        assertThatThrownBy(() -> changeLogRepository.searchByCursor(
                request("ipAddress", "asc", 1, "10.0.0.1", null)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT_VALUE);
    }
}
