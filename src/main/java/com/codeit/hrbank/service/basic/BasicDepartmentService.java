package com.codeit.hrbank.service.basic;

import com.codeit.hrbank.dto.request.DepartmentCreateRequest;
import com.codeit.hrbank.dto.request.DepartmentUpdateRequest;
import com.codeit.hrbank.dto.response.CursorPageResponse;
import com.codeit.hrbank.dto.response.DepartmentDto;
import com.codeit.hrbank.entity.Department;
import com.codeit.hrbank.entity.type.DepartmentSortField;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.mapper.DepartmentMapper;
import com.codeit.hrbank.repository.DepartmentRepository;
import com.codeit.hrbank.repository.EmployeeRepository;
import com.codeit.hrbank.service.DepartmentService;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BasicDepartmentService implements DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final DepartmentMapper departmentMapper;

    @Override
    @Transactional
    public DepartmentDto create(DepartmentCreateRequest req) {
        Department department = departmentMapper.toEntity(req);
        if (departmentRepository.existsByName(department.getName())) {
            throw new BusinessException(ErrorCode.DUPLICATE_DEPARTMENT_NAME);
        }
        departmentRepository.save(department);
        return departmentMapper.toResponse(department);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (!departmentRepository.existsById(id)) {
            throw new BusinessException(ErrorCode.DEPARTMENT_NOT_FOUND);
        }

        if (employeeRepository.existsByDepartmentId(id)) {
            throw new BusinessException(ErrorCode.DEPARTMENT_HAS_EMPLOYEES);
        }
        departmentRepository.deleteById(id);
    }

    @Override
    @Transactional
    public DepartmentDto update(Long id, DepartmentUpdateRequest req) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.DEPARTMENT_NOT_FOUND));

        if (departmentRepository.existsByNameAndIdNot(req.name(), id)) {
            throw new BusinessException(ErrorCode.DUPLICATE_DEPARTMENT_NAME);
        }

        department.update(req.name(), req.description(), req.establishedDate());
        departmentRepository.save(department);
        long employeeCount = employeeRepository.countByDepartmentId(id);
        return departmentMapper.toResponse(department, employeeCount);
    }

    @Override
    public CursorPageResponse<DepartmentDto> search(String nameOrDescription, Long idAfter,
                                                    String cursor, int size, String sortField,
                                                    String sortDirection) {
        // ① 검증과 변환
        DepartmentSortField field = DepartmentSortField.from(sortField);
        boolean ascending = parseDirection(sortDirection);
        Object cursorValue = parseCursor(field, cursor, idAfter);
        String keyword = (nameOrDescription == null || nameOrDescription.isBlank())
                ? null : nameOrDescription.strip();

        // ② size + 1개를 조회해 다음 페이지가 있는지 판단한다
        List<DepartmentDto> rows =
                findRows(field, ascending, keyword, cursorValue, idAfter, Limit.of(size + 1));

        boolean hasNext = rows.size() > size;
        List<DepartmentDto> content = hasNext ? rows.subList(0, size) : rows;

        // ③ 다음 커서는 이번 페이지 마지막 행의 정렬 값과 id
        String nextCursor = null;
        Long nextIdAfter = null;
        if (hasNext) {
            DepartmentDto last = content.get(content.size() - 1);
            nextCursor = cursorOf(field, last);
            nextIdAfter = last.id();
        }

        // ④ 전체 개수는 커서 조건 없이 검색어 조건만으로 센다
        long totalElements = departmentRepository.countByKeyword(keyword);

        return new CursorPageResponse<>(content, nextCursor, nextIdAfter, content.size(),
                totalElements, hasNext);
    }

    private List<DepartmentDto> findRows(DepartmentSortField field, boolean ascending, String keyword,
                                         Object cursorValue, Long idAfter, Limit limit) {
        return switch (field) {
            case NAME -> ascending
                    ? departmentRepository.searchOrderByNameAsc(keyword, (String) cursorValue, idAfter, limit)
                    : departmentRepository.searchOrderByNameDesc(keyword, (String) cursorValue, idAfter, limit);
            case ESTABLISHED_DATE -> ascending
                    ? departmentRepository.searchOrderByEstablishedDateAsc(
                            keyword, (LocalDate) cursorValue, idAfter, limit)
                    : departmentRepository.searchOrderByEstablishedDateDesc(
                            keyword, (LocalDate) cursorValue, idAfter, limit);
        };
    }

    private boolean parseDirection(String sortDirection) {
        if ("asc".equalsIgnoreCase(sortDirection)) {
            return true;
        }
        if ("desc".equalsIgnoreCase(sortDirection)) {
            return false;
        }
        throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE, "sortDirection: " + sortDirection);
    }

    private Object parseCursor(DepartmentSortField field, String cursor, Long idAfter) {
        boolean hasCursor = cursor != null && !cursor.isBlank();
        if (hasCursor != (idAfter != null)) {
            throw new BusinessException(ErrorCode.INVALID_CURSOR,
                    "cursor와 idAfter는 함께 전달해야 합니다.");
        }
        if (!hasCursor) {
            return null;
        }
        return switch (field) {
            case NAME -> cursor;
            case ESTABLISHED_DATE -> {
                try {
                    yield LocalDate.parse(cursor);
                } catch (DateTimeParseException e) {
                    throw new BusinessException(ErrorCode.INVALID_CURSOR, "cursor: " + cursor);
                }
            }
        };
    }

    private String cursorOf(DepartmentSortField field, DepartmentDto dto) {
        return switch (field) {
            case NAME -> dto.name();
            case ESTABLISHED_DATE -> dto.establishedDate().toString();
        };
    }

    @Override
    public DepartmentDto find(Long id) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.DEPARTMENT_NOT_FOUND));

        long employeeCount = employeeRepository.countByDepartmentId(id);
        return departmentMapper.toResponse(department, employeeCount);
    }
}
