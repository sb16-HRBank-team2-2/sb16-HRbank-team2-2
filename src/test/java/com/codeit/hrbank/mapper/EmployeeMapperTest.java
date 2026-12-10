package com.codeit.hrbank.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import com.codeit.hrbank.dto.response.EmployeeDto;
import com.codeit.hrbank.entity.Department;
import com.codeit.hrbank.entity.Employee;
import com.codeit.hrbank.entity.StoredFile;
import com.codeit.hrbank.entity.type.EmployeeStatus;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class EmployeeMapperTest {

    private final EmployeeMapper employeeMapper = new EmployeeMapperImpl();

    @Test
    @DisplayName("toDto는 직원 정보와 부서 id, 부서 이름, 프로필 이미지 id를 옮긴다")
    void toDto() {
        // given
        Department department = new Department("개발팀", "백엔드 개발을 담당한다", LocalDate.of(2020, 3, 1));
        ReflectionTestUtils.setField(department, "id", 10L);
        StoredFile storedFile = new StoredFile(
                "profile.png", "image/png", 1024L, "path-1", StoredFile.Purpose.PROFILE_IMAGE);
        ReflectionTestUtils.setField(storedFile, "id", 5L);
        Employee employee = new Employee("홍길동", "test@gmail.com", "EMP-260001",
                department, "개발자", LocalDate.of(2026, 12, 8), storedFile);
        ReflectionTestUtils.setField(employee, "id", 1L);

        // when
        EmployeeDto dto = employeeMapper.toDto(employee);

        // then
        assertThat(dto).isEqualTo(new EmployeeDto(
                1L, "홍길동", "test@gmail.com", "EMP-260001", 10L, "개발팀",
                "개발자", LocalDate.of(2026, 12, 8), EmployeeStatus.ACTIVE, 5L));
    }

    @Test
    @DisplayName("toDto는 프로필 이미지가 없으면 profileImageId를 null로 둔다")
    void toDtoWithoutStoredFile() {
        // given
        Department department = new Department("개발팀", "백엔드 개발을 담당한다", LocalDate.of(2020, 3, 1));
        ReflectionTestUtils.setField(department, "id", 10L);
        Employee employee = new Employee("홍길동", "test@gmail.com", "EMP-260001",
                department, "개발자", LocalDate.of(2026, 12, 8), null);
        ReflectionTestUtils.setField(employee, "id", 1L);

        // when
        EmployeeDto dto = employeeMapper.toDto(employee);

        // then
        assertThat(dto.profileImageId()).isNull();
        assertThat(dto.departmentId()).isEqualTo(10L);
        assertThat(dto.departmentName()).isEqualTo("개발팀");
    }

    @Test
    @DisplayName("toDto에 null을 넘기면 null을 반환한다")
    void toDtoWithNull() {
        // given
        Employee employee = null;

        // when
        EmployeeDto dto = employeeMapper.toDto(employee);

        // then
        assertThat(dto).isNull();
    }
}
