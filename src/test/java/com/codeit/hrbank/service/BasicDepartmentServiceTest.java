package com.codeit.hrbank.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.codeit.hrbank.dto.request.DepartmentCreateRequest;
import com.codeit.hrbank.dto.request.DepartmentUpdateRequest;
import com.codeit.hrbank.dto.response.CursorPageResponse;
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
import org.springframework.data.domain.Limit;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * 매퍼는 실제 구현체(DepartmentMapperImpl)를 사용한다.
 * 매퍼를 목으로 두면 서비스가 반환하는 DTO가 테스트에서 정한 값 그대로라서
 * 요청 값이 엔티티와 응답까지 제대로 전달되는지 확인할 수 없다.
 */
@ExtendWith(MockitoExtension.class)
class BasicDepartmentServiceTest {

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

    @Test
    @DisplayName("설립일 오름차순이면 searchOrderByEstablishedDateAsc를 size + 1 limit으로 호출하고 다른 검색 메서드는 호출하지 않는다")
    void searchRoutesToEstablishedDateAsc() {
        // when
        departmentService.search(null, null, null, 10, "establishedDate", "asc");

        // then
        verify(departmentRepository, times(1))
                .searchOrderByEstablishedDateAsc(isNull(), isNull(), isNull(), eq(Limit.of(11)));
        verify(departmentRepository, never()).searchOrderByEstablishedDateDesc(any(), any(), any(), any());
        verify(departmentRepository, never()).searchOrderByNameAsc(any(), any(), any(), any());
        verify(departmentRepository, never()).searchOrderByNameDesc(any(), any(), any(), any());
    }

    @Test
    @DisplayName("설립일 내림차순(대문자 DESC)이면 searchOrderByEstablishedDateDesc를 size + 1 limit으로 호출한다")
    void searchRoutesToEstablishedDateDesc() {
        // when
        departmentService.search(null, null, null, 5, "establishedDate", "DESC");

        // then
        verify(departmentRepository, times(1))
                .searchOrderByEstablishedDateDesc(isNull(), isNull(), isNull(), eq(Limit.of(6)));
        verify(departmentRepository, never()).searchOrderByEstablishedDateAsc(any(), any(), any(), any());
        verify(departmentRepository, never()).searchOrderByNameAsc(any(), any(), any(), any());
        verify(departmentRepository, never()).searchOrderByNameDesc(any(), any(), any(), any());
    }

    @Test
    @DisplayName("이름 오름차순이면 searchOrderByNameAsc를 size + 1 limit으로 호출한다")
    void searchRoutesToNameAsc() {
        // when
        departmentService.search(null, null, null, 3, "name", "asc");

        // then
        verify(departmentRepository, times(1))
                .searchOrderByNameAsc(isNull(), isNull(), isNull(), eq(Limit.of(4)));
        verify(departmentRepository, never()).searchOrderByNameDesc(any(), any(), any(), any());
        verify(departmentRepository, never()).searchOrderByEstablishedDateAsc(any(), any(), any(), any());
        verify(departmentRepository, never()).searchOrderByEstablishedDateDesc(any(), any(), any(), any());
    }

    @Test
    @DisplayName("이름 내림차순이면 searchOrderByNameDesc를 size + 1 limit으로 호출한다")
    void searchRoutesToNameDesc() {
        // when
        departmentService.search(null, null, null, 1, "name", "desc");

        // then
        verify(departmentRepository, times(1))
                .searchOrderByNameDesc(isNull(), isNull(), isNull(), eq(Limit.of(2)));
        verify(departmentRepository, never()).searchOrderByNameAsc(any(), any(), any(), any());
        verify(departmentRepository, never()).searchOrderByEstablishedDateAsc(any(), any(), any(), any());
        verify(departmentRepository, never()).searchOrderByEstablishedDateDesc(any(), any(), any(), any());
    }

    @Test
    @DisplayName("조회 결과가 size 이하이면 hasNext는 false, 다음 커서는 null이고 전체 개수는 countByKeyword 값이다")
    void searchLastPage() {
        // given
        List<DepartmentDto> rows = List.of(
                dto(1L, "개발팀", LocalDate.of(2020, 3, 1), 3L),
                dto(2L, "기획팀", LocalDate.of(2021, 7, 15), 0L));
        given(departmentRepository.searchOrderByEstablishedDateAsc(null, null, null, Limit.of(3)))
                .willReturn(rows);
        given(departmentRepository.countByKeyword(null)).willReturn(7L);

        // when
        CursorPageResponse<DepartmentDto> result =
                departmentService.search(null, null, null, 2, "establishedDate", "asc");

        // then
        assertThat(result.content()).containsExactlyElementsOf(rows);
        assertThat(result.hasNext()).isFalse();
        assertThat(result.nextCursor()).isNull();
        assertThat(result.nextIdAfter()).isNull();
        assertThat(result.size()).isEqualTo(2);
        assertThat(result.totalElements()).isEqualTo(7L);
    }

    @Test
    @DisplayName("조회 결과가 없으면 빈 content, size 0, hasNext false로 응답한다")
    void searchEmpty() {
        // given
        given(departmentRepository.searchOrderByNameAsc(null, null, null, Limit.of(11)))
                .willReturn(List.of());
        given(departmentRepository.countByKeyword(null)).willReturn(0L);

        // when
        CursorPageResponse<DepartmentDto> result =
                departmentService.search(null, null, null, 10, "name", "asc");

        // then
        assertThat(result.content()).isEmpty();
        assertThat(result.hasNext()).isFalse();
        assertThat(result.nextCursor()).isNull();
        assertThat(result.nextIdAfter()).isNull();
        assertThat(result.size()).isZero();
        assertThat(result.totalElements()).isZero();
    }

    @Test
    @DisplayName("설립일 정렬에서 size + 1개가 조회되면 size개만 담고 마지막 행의 설립일과 id를 다음 커서로 준다")
    void searchHasNextByEstablishedDate() {
        // given
        DepartmentDto first = dto(4L, "개발팀", LocalDate.of(2020, 3, 1), 3L);
        DepartmentDto second = dto(2L, "기획팀", LocalDate.of(2021, 7, 15), 0L);
        DepartmentDto extra = dto(9L, "인사팀", LocalDate.of(2022, 1, 10), 1L);
        given(departmentRepository.searchOrderByEstablishedDateAsc(null, null, null, Limit.of(3)))
                .willReturn(List.of(first, second, extra));
        given(departmentRepository.countByKeyword(null)).willReturn(5L);

        // when
        CursorPageResponse<DepartmentDto> result =
                departmentService.search(null, null, null, 2, "establishedDate", "asc");

        // then
        assertThat(result.content()).containsExactly(first, second);
        assertThat(result.hasNext()).isTrue();
        assertThat(result.nextCursor()).isEqualTo("2021-07-15");
        assertThat(result.nextIdAfter()).isEqualTo(2L);
        assertThat(result.size()).isEqualTo(2);
        assertThat(result.totalElements()).isEqualTo(5L);
    }

    @Test
    @DisplayName("이름 정렬에서 size + 1개가 조회되면 size개만 담고 마지막 행의 이름과 id를 다음 커서로 준다")
    void searchHasNextByName() {
        // given
        DepartmentDto first = dto(7L, "인사팀", LocalDate.of(2022, 1, 10), 1L);
        DepartmentDto second = dto(3L, "기획팀", LocalDate.of(2021, 7, 15), 0L);
        DepartmentDto extra = dto(5L, "개발팀", LocalDate.of(2020, 3, 1), 3L);
        given(departmentRepository.searchOrderByNameDesc(null, null, null, Limit.of(3)))
                .willReturn(List.of(first, second, extra));
        given(departmentRepository.countByKeyword(null)).willReturn(3L);

        // when
        CursorPageResponse<DepartmentDto> result =
                departmentService.search(null, null, null, 2, "name", "desc");

        // then
        assertThat(result.content()).containsExactly(first, second);
        assertThat(result.hasNext()).isTrue();
        assertThat(result.nextCursor()).isEqualTo("기획팀");
        assertThat(result.nextIdAfter()).isEqualTo(3L);
        assertThat(result.size()).isEqualTo(2);
        assertThat(result.totalElements()).isEqualTo(3L);
    }

    @Test
    @DisplayName("설립일 정렬의 커서 문자열은 LocalDate로 변환되어 idAfter와 함께 리포지토리에 전달된다")
    void searchWithEstablishedDateCursor() {
        // when
        departmentService.search(null, 5L, "2020-03-01", 10, "establishedDate", "asc");

        // then
        verify(departmentRepository, times(1)).searchOrderByEstablishedDateAsc(
                isNull(), eq(LocalDate.of(2020, 3, 1)), eq(5L), eq(Limit.of(11)));
    }

    @Test
    @DisplayName("이름 정렬의 커서 문자열은 그대로 idAfter와 함께 리포지토리에 전달된다")
    void searchWithNameCursor() {
        // when
        departmentService.search(null, 5L, "기획팀", 10, "name", "asc");

        // then
        verify(departmentRepository, times(1)).searchOrderByNameAsc(
                isNull(), eq("기획팀"), eq(5L), eq(Limit.of(11)));
    }

    @Test
    @DisplayName("검색어는 앞뒤 공백을 제거해 검색과 전체 개수 조회에 전달된다")
    void searchWithKeyword() {
        // given
        given(departmentRepository.countByKeyword("개발")).willReturn(1L);

        // when
        CursorPageResponse<DepartmentDto> result =
                departmentService.search("  개발  ", null, null, 10, "establishedDate", "asc");

        // then
        verify(departmentRepository, times(1)).searchOrderByEstablishedDateAsc(
                eq("개발"), isNull(), isNull(), eq(Limit.of(11)));
        verify(departmentRepository, times(1)).countByKeyword("개발");
        assertThat(result.totalElements()).isEqualTo(1L);
    }

    @Test
    @DisplayName("검색어가 공백뿐이면 null로 바꿔 검색과 전체 개수 조회에 전달된다")
    void searchWithBlankKeyword() {
        // when
        departmentService.search("   ", null, null, 10, "establishedDate", "asc");

        // then
        verify(departmentRepository, times(1)).searchOrderByEstablishedDateAsc(
                isNull(), isNull(), isNull(), eq(Limit.of(11)));
        verify(departmentRepository, times(1)).countByKeyword(isNull());
    }

    @Test
    @DisplayName("지원하지 않는 정렬 기준이면 INVALID_SORT_FIELD 예외가 발생하고 리포지토리를 조회하지 않는다")
    void searchWithInvalidSortField() {
        // when & then
        assertThatThrownBy(() -> departmentService.search(null, null, null, 10, "employeeCount", "asc"))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_SORT_FIELD);
        verifyNoSearch();
    }

    @Test
    @DisplayName("지원하지 않는 정렬 방향이면 INVALID_INPUT_VALUE 예외가 발생하고 details에 입력값이 담긴다")
    void searchWithInvalidSortDirection() {
        // when & then
        assertThatThrownBy(() -> departmentService.search(null, null, null, 10, "name", "up"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getErrorCode()).isEqualTo(ErrorCode.INVALID_INPUT_VALUE);
                    assertThat(be.getDetails()).isEqualTo("sortDirection: up");
                });
        verifyNoSearch();
    }

    @Test
    @DisplayName("cursor만 있고 idAfter가 없으면 INVALID_CURSOR 예외가 발생하고 리포지토리를 조회하지 않는다")
    void searchWithCursorWithoutIdAfter() {
        // when & then
        assertThatThrownBy(() -> departmentService.search(null, null, "기획팀", 10, "name", "asc"))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_CURSOR);
        verifyNoSearch();
    }

    @Test
    @DisplayName("idAfter만 있고 cursor가 없으면(공백 포함) INVALID_CURSOR 예외가 발생하고 리포지토리를 조회하지 않는다")
    void searchWithIdAfterWithoutCursor() {
        // when & then
        assertThatThrownBy(() -> departmentService.search(null, 5L, null, 10, "name", "asc"))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_CURSOR);
        assertThatThrownBy(() -> departmentService.search(null, 5L, "  ", 10, "name", "asc"))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_CURSOR);
        verifyNoSearch();
    }

    @Test
    @DisplayName("설립일 정렬에서 커서가 날짜 형식이 아니면 INVALID_CURSOR 예외가 발생하고 리포지토리를 조회하지 않는다")
    void searchWithUnparsableDateCursor() {
        // when & then
        assertThatThrownBy(() -> departmentService.search(
                null, 5L, "2020-13-01", 10, "establishedDate", "asc"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getErrorCode()).isEqualTo(ErrorCode.INVALID_CURSOR);
                    assertThat(be.getDetails()).isEqualTo("cursor: 2020-13-01");
                });
        verifyNoSearch();
    }

    private DepartmentDto dto(Long id, String name, LocalDate establishedDate, long employeeCount) {
        return new DepartmentDto(id, name, name + " 설명", establishedDate, employeeCount);
    }

    private void verifyNoSearch() {
        verify(departmentRepository, never()).searchOrderByEstablishedDateAsc(any(), any(), any(), any());
        verify(departmentRepository, never()).searchOrderByEstablishedDateDesc(any(), any(), any(), any());
        verify(departmentRepository, never()).searchOrderByNameAsc(any(), any(), any(), any());
        verify(departmentRepository, never()).searchOrderByNameDesc(any(), any(), any(), any());
        verify(departmentRepository, never()).countByKeyword(any());
    }
}
