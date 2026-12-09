package com.codeit.hrbank.mapper;

import com.codeit.hrbank.dto.response.ChangeLogDetailDto;
import com.codeit.hrbank.dto.response.ChangeLogDto;
import com.codeit.hrbank.dto.response.DiffDto;
import com.codeit.hrbank.entity.ChangeLog;
import com.codeit.hrbank.entity.ChangeLogDiff;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ChangeLogMapper {

    ChangeLogDto toDto(ChangeLog changeLog);

    // TODO: Employee 엔티티에 프로필 이미지가 추가되면 현재 직원의 profileImageId를 채운다.
    @Mapping(target = "profileImageId", ignore = true)
    ChangeLogDetailDto toDetailDto(ChangeLog changeLog);

    DiffDto toDiffDto(ChangeLogDiff diff);
}
