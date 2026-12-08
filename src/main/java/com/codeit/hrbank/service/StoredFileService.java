package com.codeit.hrbank.service;

import com.codeit.hrbank.entity.StoredFile;
import com.codeit.hrbank.repository.StoredFileRepository;
import com.codeit.hrbank.storage.FileStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StoredFileService {

    private final FileStorage fileStorage;
    private final StoredFileRepository storedFileRepository;

    public Long save(
            String fileName,
            String contentType,
            long size,
            StoredFile.Purpose purpose,
            InputStream inputStream) throws IOException {
            String storagePath = UUID.randomUUID().toString();
            fileStorage.put(storagePath, inputStream);
            StoredFile storedFile = new StoredFile(fileName, contentType, size, storagePath, purpose);
            return storedFileRepository.save(storedFile).getId();
    }

}
