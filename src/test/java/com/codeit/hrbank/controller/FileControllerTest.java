package com.codeit.hrbank.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.codeit.hrbank.dto.response.FileDownloadDto;
import com.codeit.hrbank.service.StoredFileService;
import java.io.ByteArrayInputStream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class FileControllerTest {
    @ParameterizedTest
    @CsvSource({"profile.png, image/png", "backup.csv, text/csv", "failure.log, text/plain"})
    void downloadsWithNosniffAndPreservesContent(String name, String mime) throws Exception {
        StoredFileService service = mock(StoredFileService.class);
        byte[] bytes = {1, 2, 3, 4};
        when(service.download(1L)).thenReturn(
                new FileDownloadDto(name, mime, bytes.length, new ByteArrayInputStream(bytes)));
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new FileController(service)).build();

        mvc.perform(get("/api/files/1/download"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Content-Disposition", "attachment; filename*=UTF-8''" + name))
                .andExpect(header().longValue("Content-Length", bytes.length))
                .andExpect(content().contentType(mime))
                .andExpect(content().bytes(bytes));
    }
}
