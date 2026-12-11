package com.codeit.hrbank.mapper;

import com.codeit.hrbank.dto.request.DepartmentCreateRequest;
import com.codeit.hrbank.dto.response.DepartmentDto;
import com.codeit.hrbank.entity.Department;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface DepartmentMapper {

    @Mapping(target = "employeeCount", constant = "0L")
    DepartmentDto toResponse(Department department);

    DepartmentDto toResponse(Department department, long employeeCount);

    Department toEntity(DepartmentCreateRequest req);

}
