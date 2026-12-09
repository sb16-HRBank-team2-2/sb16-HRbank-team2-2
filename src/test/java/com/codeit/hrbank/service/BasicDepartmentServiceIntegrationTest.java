package com.codeit.hrbank.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;

import com.codeit.hrbank.dto.request.DepartmentUpdateRequest;
import com.codeit.hrbank.dto.response.DepartmentDto;
import com.codeit.hrbank.entity.Department;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.mapper.DepartmentMapperImpl;
import com.codeit.hrbank.repository.DepartmentRepository;
import com.codeit.hrbank.service.basic.BasicDepartmentService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 부서 수정이 실제로 DB에 반영되는지 확인하는 통합 테스트.
 * DataJpaTest는 테스트마다 트랜잭션을 열어 두기 때문에 서비스의 트랜잭션이 거기에 합류해 버려
 * update()에 @Transactional이 빠져 클래스의 readOnly = true가 적용되는 버그를 잡지 못한다.
 * 그래서 테스트 트랜잭션을 끄고(NOT_SUPPORTED) 서비스가 자기 트랜잭션을 커밋하게 한 뒤,
 * 서비스 밖에서 새로 조회해 값을 확인한다. 데이터는 테스트가 끝날 때 직접 지운다.
 */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@Import({BasicDepartmentService.class, DepartmentMapperImpl.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class BasicDepartmentServiceIntegrationTest {

    private static final LocalDate ESTABLISHED_DATE = LocalDate.of(2020, 3, 1);

    @Autowired
    private BasicDepartmentService departmentService;

    @Autowired
    private DepartmentRepository departmentRepository;

    @AfterEach
    void tearDown() {
        departmentRepository.deleteAll();
    }

    @Test
    @DisplayName("부서를 수정하면 변경한 이름, 설명, 설립일이 DB에 저장되고 수정 시각이 갱신된다")
    void updatePersistsToDatabase() throws InterruptedException {
        // given
        Long id = departmentRepository.save(
                new Department("개발팀", "백엔드 개발을 담당한다", ESTABLISHED_DATE)).getId();
        Department original = departmentRepository.findById(id).orElseThrow();
        Instant createdAt = original.getCreatedAt();
        Instant updatedAt = original.getUpdatedAt();
        Thread.sleep(20);
        DepartmentUpdateRequest req = new DepartmentUpdateRequest(
                "기획팀", "서비스 기획을 담당한다", LocalDate.of(2021, 7, 15));

        // when
        DepartmentDto result = departmentService.update(id, req);

        // then
        assertThat(result).isEqualTo(new DepartmentDto(
                id, "기획팀", "서비스 기획을 담당한다", LocalDate.of(2021, 7, 15), 0L));
        Department found = departmentRepository.findById(id).orElseThrow();
        assertThat(found.getName()).isEqualTo("기획팀");
        assertThat(found.getDescription()).isEqualTo("서비스 기획을 담당한다");
        assertThat(found.getEstablishedDate()).isEqualTo(LocalDate.of(2021, 7, 15));
        assertThat(found.getUpdatedAt()).isAfter(updatedAt);
        assertThat(found.getCreatedAt()).isEqualTo(createdAt);
    }

    @Test
    @DisplayName("다른 부서가 쓰는 이름으로 수정하면 DUPLICATE_DEPARTMENT_NAME 예외가 발생하고 DB 값은 그대로다")
    void updateWithDuplicateNameKeepsDatabase() {
        // given
        departmentRepository.save(new Department("기획팀", "서비스 기획을 담당한다", ESTABLISHED_DATE));
        Long id = departmentRepository.save(
                new Department("개발팀", "백엔드 개발을 담당한다", ESTABLISHED_DATE)).getId();
        DepartmentUpdateRequest req = new DepartmentUpdateRequest(
                "기획팀", "바뀐 설명", LocalDate.of(2021, 7, 15));

        // when & then
        assertThatThrownBy(() -> departmentService.update(id, req))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.DUPLICATE_DEPARTMENT_NAME);
        Department found = departmentRepository.findById(id).orElseThrow();
        assertThat(found.getName()).isEqualTo("개발팀");
        assertThat(found.getDescription()).isEqualTo("백엔드 개발을 담당한다");
        assertThat(found.getEstablishedDate()).isEqualTo(ESTABLISHED_DATE);
    }

    @Test
    @DisplayName("이름을 그대로 두고 수정하면 중복으로 보지 않고 바뀐 설명이 DB에 저장된다")
    void updateWithSameNamePersistsDescription() {
        // given
        Long id = departmentRepository.save(
                new Department("개발팀", "백엔드 개발을 담당한다", ESTABLISHED_DATE)).getId();
        DepartmentUpdateRequest req = new DepartmentUpdateRequest(
                "개발팀", "프론트엔드 개발도 담당한다", ESTABLISHED_DATE);

        // when
        departmentService.update(id, req);

        // then
        Department found = departmentRepository.findById(id).orElseThrow();
        assertThat(found.getName()).isEqualTo("개발팀");
        assertThat(found.getDescription()).isEqualTo("프론트엔드 개발도 담당한다");
        assertThat(found.getEstablishedDate()).isEqualTo(ESTABLISHED_DATE);
    }
}
