package com.codeit.hrbank.mapper;

import com.codeit.hrbank.dto.response.EmployeeDto;
import com.codeit.hrbank.entity.Employee;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface EmployeeMapper {

    @Mapping(target = "departmentId", source = "department.id")
    @Mapping(target = "departmentName", source = "department.name")
    @Mapping(target = "profileImageId", source = "storedFile.id")
    EmployeeDto toDto(Employee employee);
}
