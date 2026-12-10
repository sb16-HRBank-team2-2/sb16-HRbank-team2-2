package com.codeit.hrbank.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codeit.hrbank.entity.ChangeLog;
import com.codeit.hrbank.entity.type.ChangeLogType;
import com.codeit.hrbank.repository.ChangeLogRepository;
import com.codeit.hrbank.storage.FileStorage;
import com.jayway.jsonpath.JsonPath;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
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
  @Autowired private ChangeLogRepository changeLogRepository;
  @MockitoBean private FileStorage fileStorage;

  @Test
  void exposesCompletedSkippedAndFailedRunsThroughTheActualQueryService() throws Exception {
    // 컨트롤러부터 JPA까지 연결하고 파일 쓰기만 제어해 실패 경로를 재현한다.
    var mvc = MockMvcBuilders.webAppContextSetup(applicationContext).build();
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
    doThrow(new IOException("CSV 쓰기 실패")).doNothing()
        .when(fileStorage).put(anyString(), any());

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
}
