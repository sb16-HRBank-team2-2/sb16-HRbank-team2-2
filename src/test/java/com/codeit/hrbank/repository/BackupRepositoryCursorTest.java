package com.codeit.hrbank.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.codeit.hrbank.dto.response.CursorPageResponse;
import com.codeit.hrbank.entity.Backup;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.repository.BackupRepositoryCustom.SortDirection;
import com.codeit.hrbank.repository.BackupRepositoryCustom.SortField;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest(
        properties = {"spring.jpa.hibernate.ddl-auto=create-drop", "spring.sql.init.mode=never"})
class BackupRepositoryCursorTest {

    private static final Instant BASE = Instant.parse("2026-12-10T01:00:00Z");

    @Autowired private BackupRepository repository;
    @Autowired private EntityManager entityManager;

    private Long firstId;
    private Long secondId;
    private Long firstNullId;
    private Long secondNullId;

    @BeforeEach
    void setUp() {
        // 같은 시간의 이력과 종료 시간이 없는 이력이 각각 페이지 경계에 걸리도록 준비한다.
        firstId = repository.save(Backup.createSkipped("system", BASE, BASE.plusSeconds(10))).getId();
        secondId = repository.save(Backup.createSkipped("system", BASE, BASE.plusSeconds(10))).getId();
        firstNullId = repository.save(Backup.createInProgress("system", BASE.plusSeconds(20))).getId();
        secondNullId = repository.save(Backup.createInProgress("system", BASE.plusSeconds(30))).getId();
        repository.save(Backup.createSkipped("other", BASE, BASE.plusSeconds(10)));
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void pagesThroughTiedStartedAtDescending() {
        assertPages(SortField.STARTED_AT, SortDirection.DESC,
                List.of(secondNullId, firstNullId, secondId, firstId));
    }

    @Test
    void pagesThroughTiedEndedAtAndNullsAscending() {
        assertPages(SortField.ENDED_AT, SortDirection.ASC,
                List.of(firstId, secondId, firstNullId, secondNullId));
    }

    @Test
    void pagesThroughTiedEndedAtAndNullsDescending() {
        assertPages(SortField.ENDED_AT, SortDirection.DESC,
                List.of(secondId, firstId, secondNullId, firstNullId));
    }

    @Test
    void pagesThroughStatusGroupsInBothDirections() {
        assertPages(SortField.STATUS, SortDirection.ASC,
                List.of(firstNullId, secondNullId, firstId, secondId));
        assertPages(SortField.STATUS, SortDirection.DESC,
                List.of(secondId, firstId, secondNullId, firstNullId));
    }

    @Test
    void restoresNullEndedAtCursorFromIdAfterOnly() {
        var result = page(SortField.ENDED_AT, SortDirection.ASC, null, firstNullId);

        assertThat(result.content()).extracting(Backup::getId).containsExactly(secondNullId);
        assertThat(result.hasNext()).isFalse();
    }

    @Test
    void rejectsCursorWithoutIdAfter() {
        assertThatThrownBy(() -> page(SortField.STARTED_AT, SortDirection.ASC, BASE.toString(), null))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        exception -> assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INVALID_CURSOR));
    }

    // 마지막 페이지의 size는 요청 한도가 아니라 실제 남은 행 수를 반환해야 한다.
    @Test
    void reportsActualSizeOnPartialLastPage() {
        var first =
                repository.searchByCursor(
                        "system", null, null, null, SortField.STARTED_AT, SortDirection.DESC, null, null, 3);
        var last =
                repository.searchByCursor(
                        "system", null, null, null, SortField.STARTED_AT, SortDirection.DESC,
                        first.nextCursor(), first.nextIdAfter(), 3);

        assertThat(first.hasNext()).isTrue();
        assertThat(last.content()).extracting(Backup::getId).containsExactly(firstId);
        assertThat(last.size()).isEqualTo(1);
        assertThat(last.totalElements()).isEqualTo(4);
        assertThat(last.hasNext()).isFalse();
    }

    // 마지막 행 이후에는 검색 전체 건수가 있어도 현재 페이지 크기는 0이다.
    @Test
    void reportsZeroSizeOnEmptyPage() {
        var result =
                repository.searchByCursor(
                        "system", null, null, null, SortField.STARTED_AT, SortDirection.DESC,
                        BASE.toString(), firstId, 3);

        assertThat(result.content()).isEmpty();
        assertThat(result.size()).isZero();
        assertThat(result.totalElements()).isEqualTo(4);
        assertThat(result.hasNext()).isFalse();
    }

    // 응답 커서를 그대로 다시 보내며 각 페이지의 행과 필터 적용 후 전체 건수를 확인한다.
    private void assertPages(SortField field, SortDirection direction, List<Long> expectedIds) {
        String cursor = null;
        Long idAfter = null;
        for (int index = 0; index < expectedIds.size(); index++) {
            var result = page(field, direction, cursor, idAfter);
            Long expectedId = expectedIds.get(index);
            boolean hasNext = index < expectedIds.size() - 1;

            assertThat(result.content()).extracting(Backup::getId).containsExactly(expectedId);
            assertThat(result.totalElements()).isEqualTo(expectedIds.size());
            assertThat(result.hasNext()).isEqualTo(hasNext);
            if (hasNext) {
                assertThat(result.nextCursor()).isNotNull();
                assertThat(result.nextIdAfter()).isEqualTo(expectedId);
            } else {
                assertThat(result.nextCursor()).isNull();
                assertThat(result.nextIdAfter()).isNull();
            }
            cursor = result.nextCursor();
            idAfter = result.nextIdAfter();
        }
    }

    private CursorPageResponse<Backup> page(
            SortField field, SortDirection direction, String cursor, Long idAfter) {
        return repository.searchByCursor("system", null, null, null, field, direction, cursor, idAfter, 1);
    }
}
