package com.codeit.hrbank.service;

import com.codeit.hrbank.dto.response.FileDownloadDto;
import com.codeit.hrbank.entity.StoredFile;
import java.io.IOException;
import java.io.InputStream;

public interface StoredFileService {

    Long save(
            String fileName,
            String contentType,
            long size,
            StoredFile.Purpose purpose,
            InputStream inputStream) throws IOException;

    FileDownloadDto download(Long id);
    void delete(Long id);
    void deleteTemporaryFile(String storagePath) throws IOException;
}