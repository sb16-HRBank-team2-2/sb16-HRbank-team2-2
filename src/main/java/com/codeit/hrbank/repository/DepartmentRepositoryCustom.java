package com.codeit.hrbank.repository;

import com.codeit.hrbank.dto.response.DepartmentDto;
import com.codeit.hrbank.entity.type.DepartmentSortField;

import java.util.List;

public interface DepartmentRepositoryCustom {

    List<DepartmentDto> searchByCursor(String keyword, DepartmentSortField sortField,
                                       boolean ascending, Object cursor, Long idAfter, long limit);

    long countByKeyword(String keyword);
}
