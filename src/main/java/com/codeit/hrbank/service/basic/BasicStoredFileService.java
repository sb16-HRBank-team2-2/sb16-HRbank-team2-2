package com.codeit.hrbank.service.basic;

import com.codeit.hrbank.dto.response.FileDownloadDto;
import com.codeit.hrbank.entity.StoredFile;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.repository.StoredFileRepository;
import com.codeit.hrbank.service.StoredFileService;
import com.codeit.hrbank.storage.FileStorage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.NoSuchFileException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BasicStoredFileService implements StoredFileService {

    private final FileStorage fileStorage;
    private final StoredFileRepository storedFileRepository;

    @Override
    @Transactional
    public Long save(
            String fileName,
            String contentType,
            long size,
            StoredFile.Purpose purpose,
            InputStream inputStream) throws IOException {
        String storagePath = UUID.randomUUID().toString();
        fileStorage.put(storagePath, inputStream);
        deleteFileOnRollback(storagePath);

        StoredFile storedFile = new StoredFile(fileName, contentType, size, storagePath, purpose);
        return storedFileRepository.save(storedFile).getId();
    }

    @Override
    public FileDownloadDto download(Long id) {
        StoredFile storedFile = storedFileRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.FILE_NOT_FOUND));

        try {
            InputStream inputStream = fileStorage.get(storedFile.getStoragePath());
            return new FileDownloadDto(
                    storedFile.getFileName(),
                    storedFile.getContentType(),
                    storedFile.getSize(),
                    inputStream);
        } catch (NoSuchFileException e) {
            throw new BusinessException(ErrorCode.FILE_NOT_FOUND);
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.FILE_DOWNLOAD_FAILED);
        }
    }

    private void deleteFileOnRollback(String storagePath) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == TransactionSynchronization.STATUS_ROLLED_BACK) {
                    try {
                        fileStorage.delete(storagePath);
                    } catch (IOException e) {
                        log.error("저장 롤백 후 파일 삭제 실패: {}", storagePath, e);
                    }
                }
            }
        });
    }

    @Override
    @Transactional
    public void delete(Long id) {
        StoredFile storedFile = storedFileRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.FILE_NOT_FOUND));
        String storagePath = storedFile.getStoragePath();
        storedFileRepository.delete(storedFile);

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    fileStorage.delete(storagePath);
                } catch (IOException e) {
                    throw new UncheckedIOException("파일 삭제 실패: " + storagePath, e);
                }
            }
        });
    }

    @Override
    public void deleteTemporaryFile(String storagePath) throws IOException {
        fileStorage.delete(storagePath);
    }
}