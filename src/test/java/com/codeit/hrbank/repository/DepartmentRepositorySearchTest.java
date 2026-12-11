package com.codeit.hrbank.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

import com.codeit.hrbank.dto.response.DepartmentDto;
import com.codeit.hrbank.entity.Department;
import com.codeit.hrbank.entity.Employee;
import com.codeit.hrbank.entity.type.DepartmentSortField;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * 부서 목록 커서 페이지네이션 쿼리를 H2에서 실제로 실행해 검증한다.
 * id는 IDENTITY로 생성되므로 값을 가정하지 않고 저장 후 받은 id를 사용한다.
 */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class DepartmentRepositorySearchTest {

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    @DisplayName("설립일이 같은 두 부서가 페이지 경계에 걸쳐도 다음 페이지에서 중복이나 누락 없이 이어서 조회된다")
    void establishedDateCursorAtBoundaryWithSameDate() {
        // given
        Department first = persist("가팀", "설명", LocalDate.of(2020, 1, 1));
        Department sameDateA = persist("나팀", "설명", LocalDate.of(2020, 2, 1));
        Department sameDateB = persist("다팀", "설명", LocalDate.of(2020, 2, 1));
        Department last = persist("라팀", "설명", LocalDate.of(2020, 3, 1));
        flushAndClear();

        // when
        List<DepartmentDto> page1 = departmentRepository.searchByCursor(
                null, DepartmentSortField.ESTABLISHED_DATE, true, null, null, 3);
        List<DepartmentDto> page2 = departmentRepository.searchByCursor(
                null, DepartmentSortField.ESTABLISHED_DATE, true,
                LocalDate.of(2020, 2, 1), sameDateA.getId(), 3);

        // then
        assertThat(page1).extracting(DepartmentDto::id)
                .containsExactly(first.getId(), sameDateA.getId(), sameDateB.getId());
        assertThat(page2).extracting(DepartmentDto::id)
                .containsExactly(sameDateB.getId(), last.getId());
    }

    @Test
    @DisplayName("설립일 오름차순으로 모든 페이지를 순회하면 (설립일, id) 순서로 빠짐없이 한 번씩 조회된다")
    void traverseEstablishedDateAsc() {
        // given
        List<Department> departments = persistTraversalFixture();
        List<Long> expected = sortedIds(departments, Comparator
                .comparing(Department::getEstablishedDate)
                .thenComparing(Department::getId));

        // when
        List<Long> actual = traverse(
                (cursor, idAfter, limit) -> departmentRepository.searchByCursor(
                        null, DepartmentSortField.ESTABLISHED_DATE, true,
                        cursor == null ? null : LocalDate.parse(cursor), idAfter, limit),
                dto -> dto.establishedDate().toString());

        // then
        assertThat(actual).containsExactlyElementsOf(expected);
    }

    @Test
    @DisplayName("설립일 내림차순으로 모든 페이지를 순회하면 (설립일 desc, id desc) 순서로 빠짐없이 한 번씩 조회된다")
    void traverseEstablishedDateDesc() {
        // given
        List<Department> departments = persistTraversalFixture();
        List<Long> expected = sortedIds(departments, Comparator
                .comparing(Department::getEstablishedDate)
                .thenComparing(Department::getId)
                .reversed());

        // when
        List<Long> actual = traverse(
                (cursor, idAfter, limit) -> departmentRepository.searchByCursor(
                        null, DepartmentSortField.ESTABLISHED_DATE, false,
                        cursor == null ? null : LocalDate.parse(cursor), idAfter, limit),
                dto -> dto.establishedDate().toString());

        // then
        assertThat(actual).containsExactlyElementsOf(expected);
    }

    @Test
    @DisplayName("이름 오름차순으로 모든 페이지를 순회하면 (이름, id) 순서로 빠짐없이 한 번씩 조회된다")
    void traverseNameAsc() {
        // given
        List<Department> departments = persistTraversalFixture();
        List<Long> expected = sortedIds(departments, Comparator
                .comparing(Department::getName)
                .thenComparing(Department::getId));

        // when
        List<Long> actual = traverse(
                (cursor, idAfter, limit) -> departmentRepository.searchByCursor(
                        null, DepartmentSortField.NAME, true, cursor, idAfter, limit),
                DepartmentDto::name);

        // then
        assertThat(actual).containsExactlyElementsOf(expected);
    }

    @Test
    @DisplayName("이름 내림차순으로 모든 페이지를 순회하면 (이름 desc, id desc) 순서로 빠짐없이 한 번씩 조회된다")
    void traverseNameDesc() {
        // given
        List<Department> departments = persistTraversalFixture();
        List<Long> expected = sortedIds(departments, Comparator
                .comparing(Department::getName)
                .thenComparing(Department::getId)
                .reversed());

        // when
        List<Long> actual = traverse(
                (cursor, idAfter, limit) -> departmentRepository.searchByCursor(
                        null, DepartmentSortField.NAME, false, cursor, idAfter, limit),
                DepartmentDto::name);

        // then
        assertThat(actual).containsExactlyElementsOf(expected);
    }

    @Test
    @DisplayName("설립일 내림차순 커서는 같은 설립일의 더 작은 id와 더 이른 설립일만 큰 순서대로 조회한다")
    void establishedDateDescCursor() {
        // given
        Department oldest = persist("가팀", "설명", LocalDate.of(2020, 1, 1));
        Department sameDateA = persist("나팀", "설명", LocalDate.of(2020, 2, 1));
        Department sameDateB = persist("다팀", "설명", LocalDate.of(2020, 2, 1));
        Department sameDateC = persist("라팀", "설명", LocalDate.of(2020, 2, 1));
        persist("마팀", "설명", LocalDate.of(2020, 3, 1));
        flushAndClear();

        // when
        List<DepartmentDto> result = departmentRepository.searchByCursor(
                null, DepartmentSortField.ESTABLISHED_DATE, false,
                LocalDate.of(2020, 2, 1), sameDateC.getId(), 10);

        // then
        assertThat(result).extracting(DepartmentDto::id)
                .containsExactly(sameDateB.getId(), sameDateA.getId(), oldest.getId());
    }

    @Test
    @DisplayName("이름 내림차순 커서는 커서 행 자신과 더 큰 이름을 제외하고 더 작은 이름만 큰 순서대로 조회한다")
    void nameDescCursor() {
        // given
        Department ga = persist("가팀", "설명", LocalDate.of(2020, 1, 1));
        Department na = persist("나팀", "설명", LocalDate.of(2020, 1, 1));
        Department da = persist("다팀", "설명", LocalDate.of(2020, 1, 1));
        Department ra = persist("라팀", "설명", LocalDate.of(2020, 1, 1));
        persist("마팀", "설명", LocalDate.of(2020, 1, 1));
        flushAndClear();

        // when
        List<DepartmentDto> result = departmentRepository.searchByCursor(
                null, DepartmentSortField.NAME, false, "라팀", ra.getId(), 10);

        // then
        assertThat(result).extracting(DepartmentDto::id)
                .containsExactly(da.getId(), na.getId(), ga.getId());
    }

    @Test
    @DisplayName("검색어는 이름 또는 설명에 부분 일치하는 부서만 조회하고 전체 개수도 같은 조건으로 센다")
    void searchByKeyword() {
        // given
        Department byName = persist("개발팀", "서비스를 만든다", LocalDate.of(2020, 1, 1));
        Department byDescription = persist("플랫폼팀", "사내 개발 인프라를 담당한다", LocalDate.of(2020, 2, 1));
        persist("인사팀", "채용을 담당한다", LocalDate.of(2020, 3, 1));
        flushAndClear();

        // when
        List<DepartmentDto> result = departmentRepository.searchByCursor(
                "개발", DepartmentSortField.ESTABLISHED_DATE, true, null, null, 10);
        long count = departmentRepository.countByKeyword("개발");

        // then
        assertThat(result).extracting(DepartmentDto::id)
                .containsExactly(byName.getId(), byDescription.getId());
        assertThat(count).isEqualTo(2L);
    }

    @Test
    @DisplayName("검색어와 일치하는 부서가 없으면 빈 목록과 0개를 반환한다")
    void searchByKeywordNoMatch() {
        // given
        persist("개발팀", "서비스를 만든다", LocalDate.of(2020, 1, 1));
        persist("인사팀", "채용을 담당한다", LocalDate.of(2020, 3, 1));
        flushAndClear();

        // when
        List<DepartmentDto> result = departmentRepository.searchByCursor(
                "재무", DepartmentSortField.NAME, true, null, null, 10);
        long count = departmentRepository.countByKeyword("재무");

        // then
        assertThat(result).isEmpty();
        assertThat(count).isZero();
    }

    @Test
    @DisplayName("조회 결과의 employeeCount는 부서별 소속 직원 수이고 직원이 없으면 0이다")
    void employeeCount() {
        // given
        Department withEmployees = persist("개발팀", "서비스를 만든다", LocalDate.of(2020, 1, 1));
        Department withoutEmployees = persist("인사팀", "채용을 담당한다", LocalDate.of(2020, 2, 1));
        Department otherWithEmployee = persist("재무팀", "회계를 담당한다", LocalDate.of(2020, 3, 1));
        persistEmployee("김개발", "dev1@example.com", withEmployees);
        persistEmployee("이개발", "dev2@example.com", withEmployees);
        persistEmployee("박개발", "dev3@example.com", withEmployees);
        persistEmployee("최재무", "fin1@example.com", otherWithEmployee);
        flushAndClear();

        // when
        List<DepartmentDto> result = departmentRepository.searchByCursor(
                null, DepartmentSortField.ESTABLISHED_DATE, true, null, null, 10);

        // then
        assertThat(result).containsExactly(
                new DepartmentDto(withEmployees.getId(), "개발팀", "서비스를 만든다",
                        LocalDate.of(2020, 1, 1), 3L),
                new DepartmentDto(withoutEmployees.getId(), "인사팀", "채용을 담당한다",
                        LocalDate.of(2020, 2, 1), 0L),
                new DepartmentDto(otherWithEmployee.getId(), "재무팀", "회계를 담당한다",
                        LocalDate.of(2020, 3, 1), 1L));
    }

    @Test
    @DisplayName("countByKeyword는 검색어가 null이면 전체 부서 수를, 있으면 일치하는 부서 수를 센다")
    void countByKeyword() {
        // given
        persist("개발팀", "서비스를 만든다", LocalDate.of(2020, 1, 1));
        persist("개발지원팀", "개발 도구를 관리한다", LocalDate.of(2020, 2, 1));
        persist("인사팀", "채용을 담당한다", LocalDate.of(2020, 3, 1));
        persist("재무팀", "회계를 담당한다", LocalDate.of(2020, 4, 1));
        flushAndClear();

        // when
        long all = departmentRepository.countByKeyword(null);
        long matched = departmentRepository.countByKeyword("개발");

        // then
        assertThat(all).isEqualTo(4L);
        assertThat(matched).isEqualTo(2L);
    }

    @FunctionalInterface
    private interface PageQuery {
        List<DepartmentDto> find(String cursor, Long idAfter, long limit);
    }

    /**
     * 서비스와 같은 방식(size + 1 조회, 마지막 행으로 다음 커서 생성)으로 모든 페이지를 순회한다.
     */
    private List<Long> traverse(PageQuery query, Function<DepartmentDto, String> cursorOf) {
        int size = 2;
        List<Long> ids = new ArrayList<>();
        String cursor = null;
        Long idAfter = null;
        for (int page = 0; page < 100; page++) {
            List<DepartmentDto> rows = query.find(cursor, idAfter, size + 1);
            assertThat(rows).hasSizeLessThanOrEqualTo(size + 1);
            boolean hasNext = rows.size() > size;
            List<DepartmentDto> content = hasNext ? rows.subList(0, size) : rows;
            content.forEach(dto -> ids.add(dto.id()));
            if (!hasNext) {
                return ids;
            }
            DepartmentDto last = content.get(content.size() - 1);
            cursor = cursorOf.apply(last);
            idAfter = last.id();
        }
        throw new AssertionError("페이지 순회가 끝나지 않는다");
    }

    /**
     * 설립일이 같은 부서가 여러 페이지 경계에 걸치도록 7개 부서를 저장한다.
     * 이름 순서와 저장(id) 순서가 다르도록 섞어서 저장한다.
     */
    private List<Department> persistTraversalFixture() {
        List<Department> departments = List.of(
                persist("마케팅팀", "설명", LocalDate.of(2021, 5, 1)),
                persist("개발팀", "설명", LocalDate.of(2020, 3, 1)),
                persist("인사팀", "설명", LocalDate.of(2021, 5, 1)),
                persist("기획팀", "설명", LocalDate.of(2021, 5, 1)),
                persist("재무팀", "설명", LocalDate.of(2019, 12, 31)),
                persist("디자인팀", "설명", LocalDate.of(2020, 3, 1)),
                persist("법무팀", "설명", LocalDate.of(2022, 1, 1)));
        flushAndClear();
        return departments;
    }

    private List<Long> sortedIds(List<Department> departments, Comparator<Department> comparator) {
        return departments.stream()
                .sorted(comparator)
                .map(Department::getId)
                .toList();
    }

    private Department persist(String name, String description, LocalDate establishedDate) {
        return entityManager.persist(new Department(name, description, establishedDate));
    }

    private void persistEmployee(String name, String email, Department department) {
        Employee employee = new Employee();
        ReflectionTestUtils.setField(employee, "name", name);
        ReflectionTestUtils.setField(employee, "email", email);
        ReflectionTestUtils.setField(employee, "employeeNumber", "TEST-" + email);
        ReflectionTestUtils.setField(employee, "department", department);
        ReflectionTestUtils.setField(employee, "position", "사원");
        ReflectionTestUtils.setField(employee, "hireDate", LocalDate.of(2023, 1, 2));
        entityManager.persist(employee);
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
