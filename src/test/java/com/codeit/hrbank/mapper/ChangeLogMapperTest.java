package com.codeit.hrbank.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.codeit.hrbank.dto.response.ChangeLogDto;
import com.codeit.hrbank.entity.ChangeLog;
import com.codeit.hrbank.entity.type.ChangeLogType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;

class ChangeLogMapperTest {

    private final ChangeLogMapper mapper = Mappers.getMapper(ChangeLogMapper.class);

    @Test
    @DisplayName("목록용 DTO로 변환하면 이력 기본 정보만 담는다")
    void toDto() {
        // given
        ChangeLog changeLog = ChangeLog.create(
                ChangeLogType.UPDATED, "EMP-001", "김철수", "승진", "203.0.113.7");
        changeLog.addDiff("position", "사원", "대리");
        ReflectionTestUtils.setField(changeLog, "id", 7L);

        // when
        ChangeLogDto dto = mapper.toDto(changeLog);

        // then
        assertEquals(7L, dto.id());
        assertEquals(ChangeLogType.UPDATED, dto.type());
        assertEquals("EMP-001", dto.employeeNumber());
        assertEquals("승진", dto.memo());
        assertEquals("203.0.113.7", dto.ipAddress());
    }
}
