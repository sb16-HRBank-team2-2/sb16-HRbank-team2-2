package com.codeit.hrbank.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.time.LocalDate;
import java.util.Optional;

import com.codeit.hrbank.dto.request.DepartmentCreateRequest;
import com.codeit.hrbank.dto.request.DepartmentUpdateRequest;
import com.codeit.hrbank.dto.response.DepartmentDto;
import com.codeit.hrbank.entity.Department;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.mapper.DepartmentMapperImpl;
import com.codeit.hrbank.repository.DepartmentRepository;
import com.codeit.hrbank.repository.EmployeeRepository;
import com.codeit.hrbank.service.basic.BasicDepartmentService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * 매퍼는 실제 구현체(DepartmentMapperImpl)를 사용한다.
 * 매퍼를 목으로 두면 서비스가 반환하는 DTO가 테스트에서 정한 값 그대로라서
 * 요청 값이 엔티티와 응답까지 제대로 전달되는지 확인할 수 없다.
 */
@ExtendWith(MockitoExtension.class)
class DepartmentServiceImplTest {

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    private BasicDepartmentService departmentService;

    @BeforeEach
    void setUp() {
        departmentService = new BasicDepartmentService(
                departmentRepository, employeeRepository, new DepartmentMapperImpl());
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

    @Test
    @DisplayName("부서가 존재하고 소속 직원이 없으면 부서를 삭제한다")
    void delete() {
        // given
        Long id = 1L;
        given(departmentRepository.existsById(id)).willReturn(true);
        given(employeeRepository.existsByDepartmentId(id)).willReturn(false);

        // when
        departmentService.delete(id);

        // then
        verify(departmentRepository, times(1)).deleteById(id);
    }

    @Test
    @DisplayName("존재하지 않는 부서면 DEPARTMENT_NOT_FOUND 예외가 발생하고 직원 조회와 삭제를 하지 않는다")
    void deleteWithNotFound() {
        // given
        Long id = 1L;
        given(departmentRepository.existsById(id)).willReturn(false);

        // when & then
        assertThatThrownBy(() -> departmentService.delete(id))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.DEPARTMENT_NOT_FOUND);
        verify(employeeRepository, never()).existsByDepartmentId(anyLong());
        verify(departmentRepository, never()).deleteById(anyLong());
    }

    @Test
    @DisplayName("소속 직원이 있는 부서면 DEPARTMENT_HAS_EMPLOYEES 예외가 발생하고 삭제하지 않는다")
    void deleteWithEmployees() {
        // given
        Long id = 1L;
        given(departmentRepository.existsById(id)).willReturn(true);
        given(employeeRepository.existsByDepartmentId(id)).willReturn(true);

        // when & then
        assertThatThrownBy(() -> departmentService.delete(id))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.DEPARTMENT_HAS_EMPLOYEES);
        verify(departmentRepository, never()).deleteById(anyLong());
    }

    @Test
    @DisplayName("부서가 존재하면 부서 정보와 소속 직원 수를 담은 DTO를 반환한다")
    void find() {
        // given
        Long id = 1L;
        Department department = new Department("개발팀", "백엔드 개발을 담당한다", LocalDate.of(2020, 3, 1));
        ReflectionTestUtils.setField(department, "id", id);
        given(departmentRepository.findById(id)).willReturn(Optional.of(department));
        given(employeeRepository.countByDepartmentId(id)).willReturn(3L);

        // when
        DepartmentDto result = departmentService.find(id);

        // then
        assertThat(result).isEqualTo(new DepartmentDto(
                1L, "개발팀", "백엔드 개발을 담당한다", LocalDate.of(2020, 3, 1), 3L));
    }

    @Test
    @DisplayName("존재하지 않는 부서면 DEPARTMENT_NOT_FOUND 예외가 발생하고 직원 수를 조회하지 않는다")
    void findWithNotFound() {
        // given
        Long id = 1L;
        given(departmentRepository.findById(id)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> departmentService.find(id))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.DEPARTMENT_NOT_FOUND);
        verify(employeeRepository, never()).countByDepartmentId(anyLong());
    }

    @Test
    @DisplayName("부서가 존재하고 이름이 중복되지 않으면 요청 값으로 부서를 수정하고 직원 수를 담은 DTO를 반환한다")
    void update() {
        // given
        Long id = 1L;
        Department department = new Department("개발팀", "백엔드 개발을 담당한다", LocalDate.of(2020, 3, 1));
        ReflectionTestUtils.setField(department, "id", id);
        DepartmentUpdateRequest req = new DepartmentUpdateRequest(
                "기획팀", "서비스 기획을 담당한다", LocalDate.of(2021, 7, 15));
        given(departmentRepository.findById(id)).willReturn(Optional.of(department));
        given(departmentRepository.existsByNameAndIdNot("기획팀", id)).willReturn(false);
        given(employeeRepository.countByDepartmentId(id)).willReturn(3L);

        // when
        DepartmentDto result = departmentService.update(id, req);

        // then
        assertThat(result).isEqualTo(new DepartmentDto(
                1L, "기획팀", "서비스 기획을 담당한다", LocalDate.of(2021, 7, 15), 3L));
        assertThat(department.getName()).isEqualTo("기획팀");
        assertThat(department.getDescription()).isEqualTo("서비스 기획을 담당한다");
        assertThat(department.getEstablishedDate()).isEqualTo(LocalDate.of(2021, 7, 15));
        verify(departmentRepository, times(1)).save(department);
    }

    @Test
    @DisplayName("이름을 그대로 두고 수정하면 자기 자신은 중복 검사에서 제외되어 수정에 성공한다")
    void updateWithSameName() {
        // given
        Long id = 1L;
        Department department = new Department("개발팀", "백엔드 개발을 담당한다", LocalDate.of(2020, 3, 1));
        ReflectionTestUtils.setField(department, "id", id);
        DepartmentUpdateRequest req = new DepartmentUpdateRequest(
                "개발팀", "프론트엔드 개발도 담당한다", LocalDate.of(2020, 3, 1));
        given(departmentRepository.findById(id)).willReturn(Optional.of(department));
        given(departmentRepository.existsByNameAndIdNot("개발팀", id)).willReturn(false);
        given(employeeRepository.countByDepartmentId(id)).willReturn(0L);

        // when
        DepartmentDto result = departmentService.update(id, req);

        // then
        assertThat(result).isEqualTo(new DepartmentDto(
                1L, "개발팀", "프론트엔드 개발도 담당한다", LocalDate.of(2020, 3, 1), 0L));
        assertThat(department.getDescription()).isEqualTo("프론트엔드 개발도 담당한다");
        verify(departmentRepository, times(1)).existsByNameAndIdNot("개발팀", 1L);
        verify(departmentRepository, never()).existsByName(anyString());
        verify(departmentRepository, times(1)).save(department);
    }

    @Test
    @DisplayName("수정할 부서가 없으면 DEPARTMENT_NOT_FOUND 예외가 발생하고 중복 검사, 저장, 직원 수 조회를 하지 않는다")
    void updateWithNotFound() {
        // given
        Long id = 1L;
        DepartmentUpdateRequest req = new DepartmentUpdateRequest(
                "기획팀", "서비스 기획을 담당한다", LocalDate.of(2021, 7, 15));
        given(departmentRepository.findById(id)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> departmentService.update(id, req))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.DEPARTMENT_NOT_FOUND);
        verify(departmentRepository, never()).existsByNameAndIdNot(anyString(), anyLong());
        verify(departmentRepository, never()).save(any(Department.class));
        verify(employeeRepository, never()).countByDepartmentId(anyLong());
    }

    @Test
    @DisplayName("다른 부서가 같은 이름을 쓰고 있으면 DUPLICATE_DEPARTMENT_NAME 예외가 발생하고 부서를 바꾸지 않는다")
    void updateWithDuplicateName() {
        // given
        Long id = 1L;
        Department department = new Department("개발팀", "백엔드 개발을 담당한다", LocalDate.of(2020, 3, 1));
        ReflectionTestUtils.setField(department, "id", id);
        DepartmentUpdateRequest req = new DepartmentUpdateRequest(
                "기획팀", "서비스 기획을 담당한다", LocalDate.of(2021, 7, 15));
        given(departmentRepository.findById(id)).willReturn(Optional.of(department));
        given(departmentRepository.existsByNameAndIdNot("기획팀", id)).willReturn(true);

        // when & then
        assertThatThrownBy(() -> departmentService.update(id, req))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.DUPLICATE_DEPARTMENT_NAME);
        assertThat(department.getName()).isEqualTo("개발팀");
        assertThat(department.getDescription()).isEqualTo("백엔드 개발을 담당한다");
        assertThat(department.getEstablishedDate()).isEqualTo(LocalDate.of(2020, 3, 1));
        verify(departmentRepository, never()).save(any(Department.class));
        verify(employeeRepository, never()).countByDepartmentId(anyLong());
    }
}
