package com.codeit.hrbank.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.codeit.hrbank.entity.ChangeLog;
import com.codeit.hrbank.entity.ChangeLogDiff;
import com.codeit.hrbank.entity.type.ChangeLogType;
import com.codeit.hrbank.repository.ChangeLogRepository;
import com.codeit.hrbank.service.basic.BasicChangeLogService;
import com.codeit.hrbank.util.EmployeeDiffCalculator.Snapshot;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BasicChangeLogServiceTest {

    private static final String IP = "203.0.113.7";

    @Mock
    private ChangeLogRepository changeLogRepository;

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

    @Test
    @DisplayName("수정 시 바뀐 항목만 diff로 저장한다")
    void recordUpdated() {
        changeLogService.record(ChangeLogType.UPDATED, employee("사원"), employee("대리"),
                "승진", IP);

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
        changeLogService.record(ChangeLogType.UPDATED, employee("사원"), employee("사원"),
                null, IP);

        verify(changeLogRepository, never()).save(any());
    }

    @Test
    @DisplayName("등록 시 변경 후 정보로 이력과 모든 항목을 저장한다")
    void recordCreated() {
        changeLogService.record(ChangeLogType.CREATED, null, employee("사원"), "신규 입사", IP);

        ChangeLog saved = savedChangeLog();
        assertEquals(ChangeLogType.CREATED, saved.getType());
        assertEquals("EMP-001", saved.getEmployeeNumber());
        assertEquals(7, saved.getDiffs().size());
        assertNull(saved.getDiffs().get(0).getBefore());
    }

    @Test
    @DisplayName("삭제 시 변경 전 정보로 이력과 모든 항목을 저장한다")
    void recordDeleted() {
        changeLogService.record(ChangeLogType.DELETED, employee("사원"), null, null, IP);

        ChangeLog saved = savedChangeLog();
        assertEquals(ChangeLogType.DELETED, saved.getType());
        assertEquals("김철수", saved.getEmployeeName());
        assertEquals(7, saved.getDiffs().size());
        assertNull(saved.getDiffs().get(0).getAfter());
    }
}
