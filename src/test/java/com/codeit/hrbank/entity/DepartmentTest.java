package com.codeit.hrbank.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DepartmentTest {

    @Test
    @DisplayName("생성자로 만들면 이름, 설명, 설립일이 설정되고 id와 생성/수정 시각은 비어 있다")
    void create() {
        // given
        String name = "개발팀";
        String description = "백엔드 개발을 담당한다";
        LocalDate establishedDate = LocalDate.of(2020, 3, 1);

        // when
        Department department = new Department(name, description, establishedDate);

        // then
        assertThat(department.getName()).isEqualTo(name);
        assertThat(department.getDescription()).isEqualTo(description);
        assertThat(department.getEstablishedDate()).isEqualTo(establishedDate);
        assertThat(department.getId()).isNull();
        assertThat(department.getCreatedAt()).isNull();
        assertThat(department.getUpdatedAt()).isNull();
    }

    @Test
    @DisplayName("update를 호출하면 이름, 설명, 설립일이 모두 변경된다")
    void update() {
        // given
        Department department = new Department("개발팀", "백엔드 개발을 담당한다", LocalDate.of(2020, 3, 1));

        // when
        department.update("기획팀", "서비스 기획을 담당한다", LocalDate.of(2021, 7, 15));

        // then
        assertThat(department.getName()).isEqualTo("기획팀");
        assertThat(department.getDescription()).isEqualTo("서비스 기획을 담당한다");
        assertThat(department.getEstablishedDate()).isEqualTo(LocalDate.of(2021, 7, 15));
    }
}
