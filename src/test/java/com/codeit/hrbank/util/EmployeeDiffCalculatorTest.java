package com.codeit.hrbank.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codeit.hrbank.entity.type.ChangeLogType;
import com.codeit.hrbank.util.EmployeeDiffCalculator.Diff;
import com.codeit.hrbank.util.EmployeeDiffCalculator.Snapshot;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EmployeeDiffCalculatorTest {

    private Snapshot base() {
        return new Snapshot("김철수", "kim@hrbank.com", "EMP-001", "개발팀", "사원",
                LocalDate.of(2024, 3, 2), "ACTIVE");
    }

    @Test
    @DisplayName("수정 시 바뀐 항목 하나만 반환한다")
    void updatedSingle() {
        // given
        Snapshot after = new Snapshot("김철수", "kim@hrbank.com", "EMP-001", "개발팀", "대리",
                LocalDate.of(2024, 3, 2), "ACTIVE");

        // when
        List<Diff> diffs = EmployeeDiffCalculator.updated(base(), after);

        // then
        assertEquals(List.of(new Diff("position", "사원", "대리")), diffs);
    }

    @Test
    @DisplayName("수정 시 여러 항목이 바뀌면 정해진 순서대로 모두 반환한다")
    void updatedMultiple() {
        // given
        Snapshot after = new Snapshot("김철수", "kim@hrbank.com", "EMP-001", "기획팀", "대리",
                LocalDate.of(2024, 3, 2), "ON_LEAVE");

        // when
        List<Diff> diffs = EmployeeDiffCalculator.updated(base(), after);

        // then
        assertEquals(List.of(
                new Diff("department", "개발팀", "기획팀"),
                new Diff("position", "사원", "대리"),
                new Diff("status", "ACTIVE", "ON_LEAVE")), diffs);
    }

    @Test
    @DisplayName("수정 시 바뀐 항목이 없으면 빈 목록을 반환한다")
    void updatedNoChange() {
        // when & then
        assertTrue(EmployeeDiffCalculator.updated(base(), base()).isEmpty());
    }

    @Test
    @DisplayName("값이 null에서 값으로, 값에서 null로 바뀌는 것도 변경으로 본다")
    void updatedNullTransition() {
        // given
        Snapshot withoutPosition = new Snapshot("김철수", "kim@hrbank.com", "EMP-001", "개발팀",
                null, LocalDate.of(2024, 3, 2), "ACTIVE");

        // when & then
        assertEquals(List.of(new Diff("position", null, "사원")),
                EmployeeDiffCalculator.updated(withoutPosition, base()));
        assertEquals(List.of(new Diff("position", "사원", null)),
                EmployeeDiffCalculator.updated(base(), withoutPosition));
    }

    @Test
    @DisplayName("등록 시 모든 항목을 before 없이 반환한다")
    void created() {
        // when
        List<Diff> diffs = EmployeeDiffCalculator.created(base());

        // then
        assertEquals(7, diffs.size());
        assertEquals(new Diff("name", null, "김철수"), diffs.get(0));
        assertEquals(new Diff("hireDate", null, "2024-03-02"), diffs.get(5));
    }

    @Test
    @DisplayName("삭제 시 모든 항목을 after 없이 반환한다")
    void deleted() {
        // when
        List<Diff> diffs = EmployeeDiffCalculator.deleted(base());

        // then
        assertEquals(7, diffs.size());
        assertEquals(new Diff("name", "김철수", null), diffs.get(0));
    }

    @Test
    @DisplayName("유형에 맞는 계산 방식을 선택한다")
    void calculateByType() {
        // when & then
        assertEquals(EmployeeDiffCalculator.created(base()),
                EmployeeDiffCalculator.calculate(ChangeLogType.CREATED, null, base()));
        assertEquals(EmployeeDiffCalculator.deleted(base()),
                EmployeeDiffCalculator.calculate(ChangeLogType.DELETED, base(), null));
        assertTrue(EmployeeDiffCalculator.calculate(ChangeLogType.UPDATED, base(), base()).isEmpty());
    }
}
