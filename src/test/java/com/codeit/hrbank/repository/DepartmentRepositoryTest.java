package com.codeit.hrbank.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;

import com.codeit.hrbank.entity.Department;

import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.DataException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class DepartmentRepositoryTest {

    private static final LocalDate ESTABLISHED_DATE = LocalDate.of(2020, 3, 1);

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    @DisplayName("부서를 저장하면 id가 생성되고 조회 시 저장한 값이 그대로 반환된다")
    void saveAndFindById() {
        // given
        Department department = new Department("개발팀", "백엔드 개발을 담당한다", ESTABLISHED_DATE);

        // when
        Department saved = departmentRepository.save(department);
        entityManager.flush();
        entityManager.clear();
        Department found = departmentRepository.findById(saved.getId()).orElseThrow();

        // then
        assertThat(saved.getId()).isNotNull();
        assertThat(found).isNotSameAs(saved);
        assertThat(found.getId()).isEqualTo(saved.getId());
        assertThat(found.getName()).isEqualTo("개발팀");
        assertThat(found.getDescription()).isEqualTo("백엔드 개발을 담당한다");
        assertThat(found.getEstablishedDate()).isEqualTo(ESTABLISHED_DATE);
    }

    @Test
    @DisplayName("부서를 저장하면 JPA Auditing으로 생성 시각과 수정 시각이 채워진다")
    void auditingOnSave() {
        // given
        Instant before = Instant.now();
        Department department = new Department("개발팀", "백엔드 개발을 담당한다", ESTABLISHED_DATE);

        // when
        Long id = departmentRepository.save(department).getId();
        entityManager.flush();
        entityManager.clear();
        Department found = departmentRepository.findById(id).orElseThrow();

        // then
        assertThat(found.getCreatedAt()).isNotNull();
        assertThat(found.getUpdatedAt()).isNotNull();
        assertThat(found.getCreatedAt()).isAfterOrEqualTo(before.minusMillis(1));
    }

    @Test
    @DisplayName("부서를 수정하면 수정 시각은 이전보다 뒤로 갱신되고 생성 시각은 유지된다")
    void auditingOnUpdate() throws InterruptedException {
        // given
        Long id = departmentRepository.save(new Department("개발팀", "백엔드 개발을 담당한다", ESTABLISHED_DATE)).getId();
        entityManager.flush();
        entityManager.clear();
        Department saved = departmentRepository.findById(id).orElseThrow();
        Instant createdAt = saved.getCreatedAt();
        Instant updatedAt = saved.getUpdatedAt();
        Thread.sleep(20);

        // when
        saved.update("기획팀", "서비스 기획을 담당한다", LocalDate.of(2021, 7, 15));
        entityManager.flush();
        entityManager.clear();
        Department updated = departmentRepository.findById(id).orElseThrow();

        // then
        assertThat(updated.getName()).isEqualTo("기획팀");
        assertThat(updated.getUpdatedAt()).isAfter(updatedAt);
        assertThat(updated.getCreatedAt()).isEqualTo(createdAt);
    }

    @Test
    @DisplayName("existsByName은 같은 이름의 부서가 있으면 true, 없으면 false를 반환한다")
    void existsByName() {
        // given
        entityManager.persist(new Department("개발팀", null, ESTABLISHED_DATE));
        entityManager.flush();
        entityManager.clear();

        // when
        boolean existing = departmentRepository.existsByName("개발팀");
        boolean unknown = departmentRepository.existsByName("없는팀");

        // then
        assertThat(existing).isTrue();
        assertThat(unknown).isFalse();
    }

    @Test
    @DisplayName("existsByNameAndIdNot은 같은 이름의 부서가 자기 자신뿐이면 false를 반환한다")
    void existsByNameAndIdNotOnlySelf() {
        // given
        Department self = entityManager.persist(new Department("개발팀", null, ESTABLISHED_DATE));
        entityManager.flush();
        entityManager.clear();

        // when
        boolean result = departmentRepository.existsByNameAndIdNot("개발팀", self.getId());

        // then
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("existsByNameAndIdNot은 다른 부서가 같은 이름을 쓰고 있으면 true를 반환한다")
    void existsByNameAndIdNotOther() {
        // given
        entityManager.persist(new Department("개발팀", null, ESTABLISHED_DATE));
        Department self = entityManager.persist(new Department("기획팀", null, ESTABLISHED_DATE));
        entityManager.flush();
        entityManager.clear();

        // when
        boolean result = departmentRepository.existsByNameAndIdNot("개발팀", self.getId());

        // then
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("existsByNameAndIdNot은 해당 이름의 부서가 없으면 false를 반환한다")
    void existsByNameAndIdNotUnknown() {
        // given
        Department self = entityManager.persist(new Department("개발팀", null, ESTABLISHED_DATE));
        entityManager.flush();
        entityManager.clear();

        // when
        boolean result = departmentRepository.existsByNameAndIdNot("없는팀", self.getId());

        // then
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("이미 존재하는 이름으로 부서를 저장하면 DataIntegrityViolationException이 발생한다")
    void duplicateName() {
        // given
        departmentRepository.saveAndFlush(new Department("개발팀", null, ESTABLISHED_DATE));
        Department duplicate = new Department("개발팀", "다른 설명", LocalDate.of(2022, 1, 1));

        // when & then
        assertThatThrownBy(() -> departmentRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasCauseInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("이름 없이 부서를 저장하면 DataIntegrityViolationException이 발생한다")
    void nullName() {
        // given
        Department department = new Department(null, "설명", ESTABLISHED_DATE);

        // when & then
        assertThatThrownBy(() -> departmentRepository.saveAndFlush(department))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasCauseInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("설립일 없이 부서를 저장하면 DataIntegrityViolationException이 발생한다")
    void nullEstablishedDate() {
        // given
        Department department = new Department("개발팀", "설명", null);

        // when & then
        assertThatThrownBy(() -> departmentRepository.saveAndFlush(department))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasCauseInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("이름이 101자이면 저장 시 DataIntegrityViolationException이 발생한다")
    void nameTooLong() {
        // given
        Department department = new Department("가".repeat(101), null, ESTABLISHED_DATE);

        // when & then
        assertThatThrownBy(() -> departmentRepository.saveAndFlush(department))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasCauseInstanceOf(DataException.class);
    }

    @Test
    @DisplayName("이름이 정확히 100자이면 정상적으로 저장된다")
    void nameMaxLength() {
        // given
        String name = "가".repeat(100);

        // when
        Long id = departmentRepository.saveAndFlush(new Department(name, null, ESTABLISHED_DATE)).getId();
        entityManager.clear();

        // then
        assertThat(departmentRepository.findById(id).orElseThrow().getName()).isEqualTo(name);
    }
}
