package com.codeit.hrbank.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codeit.hrbank.entity.Backup;
import com.codeit.hrbank.entity.ChangeLog;
import com.codeit.hrbank.entity.StoredFile;
import com.codeit.hrbank.entity.type.ChangeLogType;
import com.codeit.hrbank.repository.BackupRepository;
import com.codeit.hrbank.repository.ChangeLogRepository;
import com.codeit.hrbank.repository.StoredFileRepository;
import com.codeit.hrbank.storage.FileStorage;
import com.jayway.jsonpath.JsonPath;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:backup-api-integration;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=never",
        "hrbank.backup.cron=-"
})
class BackupApiIntegrationTest {

    @Autowired private WebApplicationContext applicationContext;
    @Autowired private BackupRepository backupRepository;
    @Autowired private ChangeLogRepository changeLogRepository;
    @Autowired private StoredFileRepository storedFileRepository;
    @MockitoBean private FileStorage fileStorage;

    private MockMvc mvc;

    @BeforeEach
    void setUp() throws IOException {
        // 서비스가 별도로 커밋한 이력과 파일은 각 시나리오가 시작하기 전에 정리한다.
        backupRepository.deleteAll();
        storedFileRepository.deleteAll();
        changeLogRepository.deleteAll();
        given(fileStorage.get(anyString())).willAnswer(
                invocation -> new ByteArrayInputStream(new byte[] {1}));
        given(fileStorage.isReadable(anyString(), anyLong())).willReturn(true);
        mvc = MockMvcBuilders.webAppContextSetup(applicationContext).build();
    }

    @Test
    @DisplayName("최신 백업 CSV 파일이 유실되면 직원 변경이 없어도 백업 파일을 다시 생성한다")
    void recreatesMissingLatestCsvWithoutEmployeeChanges() throws Exception {
        // given
        var first = mvc.perform(post("/api/backups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andReturn();
        Number fileId = JsonPath.read(first.getResponse().getContentAsString(), "$.fileId");
        String lostPath = storedFileRepository.findById(fileId.longValue()).orElseThrow().getStoragePath();
        given(fileStorage.get(lostPath)).willThrow(new NoSuchFileException(lostPath));
        given(fileStorage.isReadable(eq(lostPath), anyLong())).willReturn(false);

        // when & then
        mvc.perform(get("/api/files/" + fileId + "/download")).andExpect(status().isNotFound());
        var recovered = mvc.perform(post("/api/backups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andReturn();
        Number newId = JsonPath.read(recovered.getResponse().getContentAsString(), "$.fileId");
        assertThat(newId.longValue()).isNotEqualTo(fileId.longValue());
        mvc.perform(get("/api/files/" + newId + "/download")).andExpect(status().isOk());
        mvc.perform(post("/api/backups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SKIPPED"));
    }

    @Test
    @DisplayName("완료된 백업이 없으면 최신 백업 조회 시 JSON null을 응답한다")
    void returnsJsonNullWhenNoCompletedBackupExists() throws Exception {
        // given
        saveFailedBackup("192.0.2.10", Instant.parse("2026-12-10T01:00:00Z"));

        // when & then
        mvc.perform(get("/api/backups/latest"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(content().string("null"));
    }

    @Test
    @DisplayName("최신 백업 조회는 기본으로 완료된 백업을 반환하고 status를 지정하면 해당 상태로 조회한다")
    void defaultsToCompletedAndSupportsAnExplicitStatus() throws Exception {
        // given
        var completed = mvc.perform(post("/api/backups"))
                .andExpect(status().isOk())
                .andReturn();
        Number completedId = JsonPath.read(completed.getResponse().getContentAsString(), "$.id");
        Long failedId = saveFailedBackup("192.0.2.10", Instant.now().plusSeconds(60));

        // when & then
        mvc.perform(get("/api/backups/latest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(completedId.intValue()))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.endedAt").isString())
                .andExpect(jsonPath("$.fileId").isNumber());

        mvc.perform(get("/api/backups/latest").param("status", "FAILED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(failedId.intValue()))
                .andExpect(jsonPath("$.status").value("FAILED"));

        mvc.perform(get("/api/backups/latest").param("status", "UNKNOWN"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("백업에 성공했을 때만 백업 시작 시점에 캡처한 변경 이력을 반영 완료로 처리한다")
    void acknowledgesOnlyCapturedChangesAndOnlyAfterSuccessfulBackup() throws Exception {
        // given
        var earlierChange = changeLogRepository.save(ChangeLog.create(
                ChangeLogType.UPDATED, "EMP-TEST-001", "테스트 직원", null, "127.0.0.1"));
        // 첫 파일 저장은 실패하고, 다음 파일 저장 도중 커밋된 변경은 다음 회차에 남긴다.
        willThrow(new IOException("CSV 쓰기 실패")).willDoNothing().willAnswer(invocation -> {
            changeLogRepository.save(ChangeLog.create(
                    ChangeLogType.UPDATED, "EMP-TEST-002", "나중 변경", null, "127.0.0.1"));
            return null;
        }).willDoNothing().given(fileStorage).put(anyString(), any());

        // when & then
        mvc.perform(post("/api/backups")).andExpect(status().isInternalServerError());
        assertThat(changeLogRepository.findPendingBackupIds())
                .containsExactly(earlierChange.getId());

        mvc.perform(post("/api/backups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
        assertThat(changeLogRepository.findPendingBackupIds())
                .hasSize(1)
                .doesNotContain(earlierChange.getId());

        mvc.perform(post("/api/backups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
        mvc.perform(post("/api/backups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SKIPPED"));
    }

    @Test
    @DisplayName("완료·건너뜀·실패한 백업 이력을 실제 조회 서비스로 필터링하고 커서 페이지로 조회한다")
    void exposesCompletedSkippedAndFailedRunsThroughTheActualQueryService() throws Exception {
        // given
        // 컨트롤러부터 JPA까지 연결하고 파일 쓰기만 제어해 실패 경로를 재현한다.
        mvc.perform(post("/api/backups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.fileId").isNumber());

        mvc.perform(post("/api/backups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SKIPPED"));

        changeLogRepository.save(ChangeLog.create(
                ChangeLogType.UPDATED, "EMP-TEST-001", "테스트 직원", null, "127.0.0.1"));
        // 이번 CSV 쓰기만 실패시키고, 이어지는 실패 로그 저장은 허용한다.
        willThrow(new IOException("CSV 쓰기 실패")).willDoNothing()
                .given(fileStorage).put(anyString(), any());

        // when & then
        mvc.perform(post("/api/backups"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500));

        mvc.perform(get("/api/backups").param("status", "FAILED").param("worker", "127.0.0.1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.content[0].status").value("FAILED"))
                .andExpect(jsonPath("$.content[0].endedAt").isString())
                .andExpect(jsonPath("$.content[0].fileId").isNumber());

        var first = mvc.perform(get("/api/backups").param("sortField", "status")
                        .param("sortDirection", "ASC").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.hasNext").value(true))
                .andExpect(jsonPath("$.nextCursor").value("COMPLETED"))
                .andReturn();
        String json = first.getResponse().getContentAsString();
        String nextId = JsonPath.read(json, "$.nextIdAfter").toString();

        mvc.perform(get("/api/backups").param("sortField", "status")
                        .param("sortDirection", "ASC").param("size", "1")
                        .param("cursor", "COMPLETED").param("idAfter", nextId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].status").value("FAILED"));
    }

    @Test
    @DisplayName("작업자와 상태 필터를 함께 주면 두 조건을 모두 만족하는 실패 이력만 조회한다")
    void returnsOnlyFailedHistoryMatchingTheWorkerFilter() throws Exception {
        // given
        Instant startedAt = Instant.parse("2026-12-10T01:00:00Z");
        String worker = "192.0.2.10";
        Long expectedId = saveFailedBackup(worker, startedAt);
        saveFailedBackup("192.0.2.20", startedAt);

        // 같은 작업자의 다른 상태와 다른 작업자의 같은 상태를 넣어 AND 조건을 검증한다.
        StoredFile csv = storedFileRepository.save(
                new StoredFile("backup.csv", "text/csv", 1L, "fixture.csv", StoredFile.Purpose.BACKUP_CSV));
        Backup completed = Backup.createInProgress(worker, startedAt);
        completed.complete(csv, startedAt.plusSeconds(1));
        backupRepository.save(completed);

        // when & then
        mvc.perform(get("/api/backups").param("worker", worker).param("status", "FAILED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(expectedId.intValue()))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @DisplayName("정렬값이 같은 백업도 응답의 cursor와 idAfter로 누락·중복 없이 다음 페이지를 조회한다")
    void walksTiedStatusPagesUsingReturnedCursorAndId() throws Exception {
        // given
        Instant startedAt = Instant.parse("2026-12-10T01:00:00Z");
        var inputIds = List.of(
                backupRepository.save(Backup.createSkipped("system", startedAt, startedAt.plusSeconds(1))).getId(),
                backupRepository.save(Backup.createSkipped("system", startedAt, startedAt.plusSeconds(1))).getId(),
                backupRepository.save(Backup.createSkipped("system", startedAt, startedAt.plusSeconds(1))).getId());

        String cursor = null;
        String idAfter = null;

        // when & then
        // 모든 정렬값이 같으므로 반환 ID 순서가 맞아야 누락·중복 없이 이동한 것이다.
        for (int index = 0; index < inputIds.size(); index++) {
            MockHttpServletRequestBuilder request = get("/api/backups")
                    .param("sortField", "status").param("sortDirection", "ASC").param("size", "1");
            if (cursor != null) {
                request.param("cursor", cursor).param("idAfter", idAfter);
            }

            Long expectedId = inputIds.get(index);
            boolean hasNext = index < inputIds.size() - 1;
            var page = mvc.perform(request)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(1))
                    .andExpect(jsonPath("$.content[0].id").value(expectedId.intValue()))
                    .andExpect(jsonPath("$.totalElements").value(inputIds.size()))
                    .andExpect(jsonPath("$.hasNext").value(hasNext));
            if (hasNext) {
                String json = page
                        .andExpect(jsonPath("$.nextCursor").value("SKIPPED"))
                        .andExpect(jsonPath("$.nextIdAfter").value(expectedId.intValue()))
                        .andReturn().getResponse().getContentAsString();
                cursor = JsonPath.read(json, "$.nextCursor");
                idAfter = JsonPath.read(json, "$.nextIdAfter").toString();
            } else {
                page.andExpect(jsonPath("$.nextCursor").doesNotExist())
                        .andExpect(jsonPath("$.nextIdAfter").doesNotExist());
            }
        }
    }

    private Long saveFailedBackup(String worker, Instant startedAt) {
        Backup backup = Backup.createInProgress(worker, startedAt);
        backup.fail(null, startedAt.plusSeconds(1));
        return backupRepository.save(backup).getId();
    }
}
