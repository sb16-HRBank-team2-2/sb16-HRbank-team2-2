package com.codeit.hrbank.service;

import com.codeit.hrbank.dto.request.DepartmentCreateRequest;
import com.codeit.hrbank.dto.request.DepartmentUpdateRequest;
import com.codeit.hrbank.dto.response.CursorPageResponse;
import com.codeit.hrbank.dto.response.DepartmentDto;

public interface DepartmentService {

    DepartmentDto create(DepartmentCreateRequest req);

    void delete(Long id);

    DepartmentDto find(Long id);

    DepartmentDto update(Long id, DepartmentUpdateRequest req);

    CursorPageResponse<DepartmentDto> search(String nameOrDescription, Long idAfter,
                              String cursor, int size, String sortField, String sortDirection);
}
