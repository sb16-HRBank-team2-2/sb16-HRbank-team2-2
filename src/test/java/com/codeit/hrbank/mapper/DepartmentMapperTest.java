package com.codeit.hrbank.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import com.codeit.hrbank.dto.request.DepartmentCreateRequest;
import com.codeit.hrbank.dto.response.DepartmentDto;
import com.codeit.hrbank.entity.Department;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class DepartmentMapperTest {

    private final DepartmentMapper departmentMapper = new DepartmentMapperImpl();

    @Test
    @DisplayName("toEntity는 요청의 이름, 설명, 설립일을 엔티티로 옮기고 id는 비워 둔다")
    void toEntity() {
        // given
        DepartmentCreateRequest req = new DepartmentCreateRequest(
                "개발팀", "백엔드 개발을 담당한다", LocalDate.of(2020, 3, 1));

        // when
        Department department = departmentMapper.toEntity(req);

        // then
        assertThat(department.getName()).isEqualTo("개발팀");
        assertThat(department.getDescription()).isEqualTo("백엔드 개발을 담당한다");
        assertThat(department.getEstablishedDate()).isEqualTo(LocalDate.of(2020, 3, 1));
        assertThat(department.getId()).isNull();
    }

    @Test
    @DisplayName("toEntity는 설명이 null이면 엔티티의 설명도 null로 둔다")
    void toEntityWithoutDescription() {
        // given
        DepartmentCreateRequest req = new DepartmentCreateRequest(
                "개발팀", null, LocalDate.of(2020, 3, 1));

        // when
        Department department = departmentMapper.toEntity(req);

        // then
        assertThat(department.getName()).isEqualTo("개발팀");
        assertThat(department.getDescription()).isNull();
        assertThat(department.getEstablishedDate()).isEqualTo(LocalDate.of(2020, 3, 1));
    }

    @Test
    @DisplayName("toEntity에 null을 넘기면 null을 반환한다")
    void toEntityWithNull() {
        // given
        DepartmentCreateRequest req = null;

        // when
        Department department = departmentMapper.toEntity(req);

        // then
        assertThat(department).isNull();
    }

    @Test
    @DisplayName("toResponse는 엔티티의 id, 이름, 설명, 설립일을 옮기고 직원 수는 0으로 채운다")
    void toResponse() {
        // given
        Department department = new Department("개발팀", "백엔드 개발을 담당한다", LocalDate.of(2020, 3, 1));
        ReflectionTestUtils.setField(department, "id", 7L);

        // when
        DepartmentDto dto = departmentMapper.toResponse(department);

        // then
        assertThat(dto).isEqualTo(new DepartmentDto(
                7L, "개발팀", "백엔드 개발을 담당한다", LocalDate.of(2020, 3, 1), 0L));
    }

    @Test
    @DisplayName("toResponse에 null을 넘기면 null을 반환한다")
    void toResponseWithNull() {
        // given
        Department department = null;

        // when
        DepartmentDto dto = departmentMapper.toResponse(department);

        // then
        assertThat(dto).isNull();
    }

    @Test
    @DisplayName("직원 수를 받는 toResponse는 엔티티의 id, 이름, 설명, 설립일과 전달받은 직원 수를 옮긴다")
    void toResponseWithEmployeeCount() {
        // given
        Department department = new Department("개발팀", "백엔드 개발을 담당한다", LocalDate.of(2020, 3, 1));
        ReflectionTestUtils.setField(department, "id", 7L);

        // when
        DepartmentDto dto = departmentMapper.toResponse(department, 5L);

        // then
        assertThat(dto).isEqualTo(new DepartmentDto(
                7L, "개발팀", "백엔드 개발을 담당한다", LocalDate.of(2020, 3, 1), 5L));
    }

    @Test
    @DisplayName("직원 수를 받는 toResponse에 부서로 null을 넘기면 null을 반환한다")
    void toResponseWithEmployeeCountAndNull() {
        // given
        Department department = null;

        // when
        DepartmentDto dto = departmentMapper.toResponse(department, 5L);

        // then
        assertThat(dto).isNull();
    }
}
