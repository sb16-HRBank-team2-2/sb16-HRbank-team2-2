package com.codeit.hrbank.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.codeit.hrbank.dto.response.ChangeLogDetailDto;
import com.codeit.hrbank.dto.response.DiffDto;
import com.codeit.hrbank.entity.ChangeLog;
import com.codeit.hrbank.entity.ChangeLogDiff;
import com.codeit.hrbank.entity.type.ChangeLogType;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.mapper.ChangeLogMapper;
import com.codeit.hrbank.repository.ChangeLogRepository;
import com.codeit.hrbank.repository.EmployeeRepository;
import com.codeit.hrbank.service.basic.BasicChangeLogService;
import com.codeit.hrbank.util.EmployeeDiffCalculator.Snapshot;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class BasicChangeLogServiceTest {

    private static final String IP = "203.0.113.7";

    @Mock
    private ChangeLogRepository changeLogRepository;

    @Spy
    private ChangeLogMapper changeLogMapper = Mappers.getMapper(ChangeLogMapper.class);

    @Mock
    private EmployeeRepository employeeRepository;

    @InjectMocks
    private BasicChangeLogService changeLogService;

    private Snapshot employee(String position) {
        return new Snapshot("김철수", "kim@hrbank.com", "EMP-001", "개발팀", position,
                LocalDate.of(2024, 3, 2), "ACTIVE");
    }

    private ChangeLog savedChangeLog() {
        ArgumentCaptor<ChangeLog> captor = ArgumentCaptor.forClass(ChangeLog.class);
        verify(changeLogRepository).save(captor.capture());
        return captor.getValue();
    }

    // ---- record ----

    @Test
    @DisplayName("수정 시 바뀐 항목만 diff로 저장한다")
    void recordUpdated() {
        // when
        changeLogService.record(ChangeLogType.UPDATED, employee("사원"), employee("대리"),
                "승진", IP);

        // then
        ChangeLog saved = savedChangeLog();
        assertEquals(ChangeLogType.UPDATED, saved.getType());
        assertEquals("EMP-001", saved.getEmployeeNumber());
        assertEquals("김철수", saved.getEmployeeName());
        assertEquals("승진", saved.getMemo());
        assertEquals(IP, saved.getIpAddress());
        assertEquals(1, saved.getDiffs().size());

        ChangeLogDiff diff = saved.getDiffs().get(0);
        assertEquals("position", diff.getPropertyName());
        assertEquals("사원", diff.getBefore());
        assertEquals("대리", diff.getAfter());
    }

    @Test
    @DisplayName("수정했지만 바뀐 항목이 없으면 이력을 저장하지 않는다")
    void recordUpdatedWithoutChange() {
        // when
        changeLogService.record(ChangeLogType.UPDATED, employee("사원"), employee("사원"),
                null, IP);

        // then
        verify(changeLogRepository, never()).save(any());
    }

    @Test
    @DisplayName("등록 시 변경 후 정보로 이력과 모든 항목을 저장한다")
    void recordCreated() {
        // when
        changeLogService.record(ChangeLogType.CREATED, null, employee("사원"), "신규 입사", IP);

        // then
        ChangeLog saved = savedChangeLog();
        assertEquals(ChangeLogType.CREATED, saved.getType());
        assertEquals("EMP-001", saved.getEmployeeNumber());
        assertEquals(7, saved.getDiffs().size());
        assertNull(saved.getDiffs().get(0).getBefore());
    }

    @Test
    @DisplayName("삭제 시 변경 전 정보로 이력과 모든 항목을 저장한다")
    void recordDeleted() {
        // when
        changeLogService.record(ChangeLogType.DELETED, employee("사원"), null, null, IP);

        // then
        ChangeLog saved = savedChangeLog();
        assertEquals(ChangeLogType.DELETED, saved.getType());
        assertEquals("김철수", saved.getEmployeeName());
        assertEquals(7, saved.getDiffs().size());
        assertNull(saved.getDiffs().get(0).getAfter());
    }

    // ---- findDetail ----

    @Test
    @DisplayName("ID로 이력 상세와 변경 항목을 조회한다")
    void findDetail() {
        // given
        ChangeLog changeLog = ChangeLog.create(
                ChangeLogType.UPDATED, "EMP-001", "김철수", "승진", IP);
        changeLog.addDiff("position", "사원", "대리");
        ReflectionTestUtils.setField(changeLog, "id", 7L);
        given(changeLogRepository.findById(7L)).willReturn(Optional.of(changeLog));
        given(employeeRepository.findProfileImageIdByEmployeeNumber("EMP-001")).willReturn(Optional.of(3L));

        // when
        ChangeLogDetailDto detail = changeLogService.findDetail(7L);

        // then
        assertEquals(7L, detail.id());
        assertEquals(ChangeLogType.UPDATED, detail.type());
        assertEquals("EMP-001", detail.employeeNumber());
        assertEquals("김철수", detail.employeeName());
        assertEquals("승진", detail.memo());
        assertEquals(IP, detail.ipAddress());
        assertEquals(3L, detail.profileImageId());
        assertEquals(1, detail.diffs().size());
        assertEquals(new DiffDto("position", "사원", "대리"), detail.diffs().get(0));
    }

    @Test
    @DisplayName("없는 ID로 조회하면 CHANGE_LOG_NOT_FOUND 예외가 발생한다")
    void findDetailNotFound() {
        // given
        given(changeLogRepository.findById(999L)).willReturn(Optional.empty());

        // when & then
        BusinessException ex = assertThrows(BusinessException.class,
                () -> changeLogService.findDetail(999L));

        assertEquals(ErrorCode.CHANGE_LOG_NOT_FOUND, ex.getErrorCode());
    }
}
