package com.codeit.hrbank.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.time.LocalDate;

import com.codeit.hrbank.dto.request.DepartmentCreateRequest;
import com.codeit.hrbank.dto.response.DepartmentDto;
import com.codeit.hrbank.entity.Department;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.mapper.DepartmentMapperImpl;
import com.codeit.hrbank.repository.DepartmentRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 매퍼는 실제 구현체(DepartmentMapperImpl)를 사용한다.
 * 매퍼를 목으로 두면 서비스가 반환하는 DTO가 테스트에서 정한 값 그대로라서
 * 요청 값이 엔티티와 응답까지 제대로 전달되는지 확인할 수 없다.
 */
@ExtendWith(MockitoExtension.class)
class DepartmentServiceImplTest {

    @Mock
    private DepartmentRepository departmentRepository;

    private DepartmentServiceImpl departmentService;

    @BeforeEach
    void setUp() {
        departmentService = new DepartmentServiceImpl(departmentRepository, new DepartmentMapperImpl());
    }

    @Test
    @DisplayName("이름이 중복되지 않으면 요청 값으로 부서를 저장하고 직원 수 0인 DTO를 반환한다")
    void create() {
        // given
        DepartmentCreateRequest req = new DepartmentCreateRequest(
                "개발팀", "백엔드 개발을 담당한다", LocalDate.of(2020, 3, 1));
        given(departmentRepository.existsByName("개발팀")).willReturn(false);
        given(departmentRepository.save(any(Department.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        // when
        DepartmentDto result = departmentService.create(req);

        // then
        ArgumentCaptor<Department> captor = ArgumentCaptor.forClass(Department.class);
        verify(departmentRepository, times(1)).save(captor.capture());
        Department saved = captor.getValue();
        assertThat(saved.getName()).isEqualTo("개발팀");
        assertThat(saved.getDescription()).isEqualTo("백엔드 개발을 담당한다");
        assertThat(saved.getEstablishedDate()).isEqualTo(LocalDate.of(2020, 3, 1));

        assertThat(result.name()).isEqualTo("개발팀");
        assertThat(result.description()).isEqualTo("백엔드 개발을 담당한다");
        assertThat(result.establishedDate()).isEqualTo(LocalDate.of(2020, 3, 1));
        assertThat(result.employeeCount()).isZero();
    }

    @Test
    @DisplayName("이미 존재하는 부서 이름이면 DUPLICATE_DEPARTMENT_NAME 예외가 발생하고 저장하지 않는다")
    void createWithDuplicateName() {
        // given
        DepartmentCreateRequest req = new DepartmentCreateRequest(
                "개발팀", "백엔드 개발을 담당한다", LocalDate.of(2020, 3, 1));
        given(departmentRepository.existsByName("개발팀")).willReturn(true);

        // when & then
        assertThatThrownBy(() -> departmentService.create(req))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.DUPLICATE_DEPARTMENT_NAME);
        verify(departmentRepository, never()).save(any(Department.class));
    }
}
