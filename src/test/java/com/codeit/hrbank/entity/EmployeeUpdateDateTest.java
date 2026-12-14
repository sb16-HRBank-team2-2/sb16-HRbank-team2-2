package com.codeit.hrbank.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.codeit.hrbank.entity.type.EmployeeStatus;
import com.codeit.hrbank.exception.BusinessException;
import java.lang.reflect.Constructor;
import java.time.LocalDate;
import java.util.Arrays;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class EmployeeUpdateDateTest {

    private static final LocalDate HIRED = LocalDate.of(2020, 1, 1);
    private static final LocalDate RESIGNED_AT = LocalDate.of(2024, 6, 30);

    @Test
    @DisplayName("퇴사한 직원의 입사일을 퇴사일 이후로 바꾸면 거부하고 값은 그대로 둔다")
    void rejectHireDateAfterResignation() throws Exception {
        // given
        Employee employee = employee(HIRED, EmployeeStatus.RESIGNED, RESIGNED_AT);

        // when & then
        assertThatThrownBy(() -> employee.update(null, null, null, null, RESIGNED_AT.plusDays(1), null))
                .isInstanceOf(BusinessException.class);
        assertThat(employee.getHireDate()).isEqualTo(HIRED);
        assertThat(employee.getResignedAt()).isEqualTo(RESIGNED_AT);
    }

    @Test
    @DisplayName("퇴사한 직원의 입사일을 퇴사일과 같은 날로 바꾸는 것은 허용한다")
    void allowHireDateEqualToResignation() throws Exception {
        // given
        Employee employee = employee(HIRED, EmployeeStatus.RESIGNED, RESIGNED_AT);

        // when
        employee.update(null, null, null, null, RESIGNED_AT, null);

        // then
        assertThat(employee.getHireDate()).isEqualTo(RESIGNED_AT);
    }

    @Test
    @DisplayName("입사일이 미래인 직원을 퇴사 처리하면 거부하고 상태는 그대로 둔다")
    void rejectResignBeforeHireDate() throws Exception {
        // given
        EmployeeStatus working = notResigned();
        LocalDate futureHire = LocalDate.now().plusDays(10);
        Employee employee = employee(futureHire, working, null);

        // when & then
        assertThatThrownBy(() -> employee.update(null, null, null, null, null, EmployeeStatus.RESIGNED))
                .isInstanceOf(BusinessException.class);
        assertThat(employee.getStatus()).isEqualTo(working);
        assertThat(employee.getResignedAt()).isNull();
    }

    @Test
    @DisplayName("입사일을 미래로 바꾸면서 동시에 퇴사 처리하면 거부한다")
    void rejectFutureHireDateWithResignInSameRequest() throws Exception {
        // given
        Employee employee = employee(HIRED, notResigned(), null);

        // when & then
        assertThatThrownBy(() -> employee.update(null, null, null, null,
                LocalDate.now().plusDays(1), EmployeeStatus.RESIGNED))
                .isInstanceOf(BusinessException.class);
        assertThat(employee.getHireDate()).isEqualTo(HIRED);
    }

    @Test
    @DisplayName("입사일이 과거인 직원을 퇴사 처리하면 퇴사일을 오늘로 기록한다")
    void resignSetsResignedAtToday() throws Exception {
        // given
        Employee employee = employee(HIRED, notResigned(), null);

        // when
        employee.update(null, null, null, null, null, EmployeeStatus.RESIGNED);

        // then
        assertThat(employee.getStatus()).isEqualTo(EmployeeStatus.RESIGNED);
        assertThat(employee.getResignedAt()).isEqualTo(LocalDate.now());
    }

    @Test
    @DisplayName("퇴사한 직원을 다른 상태로 되돌리면 거부한다")
    void rejectReactivation() throws Exception {
        // given
        Employee employee = employee(HIRED, EmployeeStatus.RESIGNED, RESIGNED_AT);

        // when & then
        assertThatThrownBy(() -> employee.update(null, null, null, null, null, notResigned()))
                .isInstanceOf(BusinessException.class);
        assertThat(employee.getStatus()).isEqualTo(EmployeeStatus.RESIGNED);
    }

    private static EmployeeStatus notResigned() {
        return Arrays.stream(EmployeeStatus.values())
                .filter(status -> status != EmployeeStatus.RESIGNED)
                .findFirst()
                .orElseThrow();
    }

    private static Employee employee(LocalDate hireDate, EmployeeStatus status, LocalDate resignedAt)
            throws Exception {
        Constructor<Employee> constructor = Employee.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        Employee employee = constructor.newInstance();
        ReflectionTestUtils.setField(employee, "hireDate", hireDate);
        ReflectionTestUtils.setField(employee, "status", status);
        ReflectionTestUtils.setField(employee, "resignedAt", resignedAt);
        return employee;
    }
}
