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

    /**
     * 이력 상세를 만든다.
     * profileImageId는 이력 대상 직원의 현재 프로필 이미지 id이며,
     * 직원이 삭제됐거나 프로필 이미지가 없으면 null이다.
     */
    @Mapping(target = "profileImageId", source = "profileImageId")
    ChangeLogDetailDto toDetailDto(ChangeLog changeLog, Long profileImageId);

    DiffDto toDiffDto(ChangeLogDiff diff);
}
