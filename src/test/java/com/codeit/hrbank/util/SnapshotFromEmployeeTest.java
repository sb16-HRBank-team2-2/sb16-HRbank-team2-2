package com.codeit.hrbank.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import com.codeit.hrbank.entity.Department;
import com.codeit.hrbank.entity.Employee;
import com.codeit.hrbank.entity.type.ChangeLogType;
import com.codeit.hrbank.util.EmployeeDiffCalculator.Diff;
import com.codeit.hrbank.util.EmployeeDiffCalculator.Snapshot;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class SnapshotFromEmployeeTest {

    private Employee employee(String departmentName, String position) {
        Department department = mock(Department.class);
        given(department.getName()).willReturn(departmentName);
        return new Employee("김철수", "kim@hrbank.com", "EMP-260001", department, position,
                LocalDate.of(2026, 3, 2), null);
    }

    @Test
    @DisplayName("직원 엔티티로 이력용 스냅샷을 만든다")
    void from() {
        // when
        Snapshot snapshot = Snapshot.from(employee("개발팀", "사원"));

        // then
        assertThat(snapshot).isEqualTo(new Snapshot("김철수", "kim@hrbank.com", "EMP-260001",
                "개발팀", "사원", LocalDate.of(2026, 3, 2), "ACTIVE"));
    }

    @Test
    @DisplayName("값을 바꾸기 전과 후의 스냅샷으로 수정 diff를 계산할 수 있다")
    void beforeAndAfterUpdate() {
        // given
        Employee employee = employee("개발팀", "사원");

        // when
        Snapshot before = Snapshot.from(employee);
        ReflectionTestUtils.setField(employee, "position", "대리");
        Snapshot after = Snapshot.from(employee);

        List<Diff> diffs = EmployeeDiffCalculator.calculate(ChangeLogType.UPDATED, before, after);

        // then
        assertThat(diffs).containsExactly(new Diff("position", "사원", "대리"));
    }
}
