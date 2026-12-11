package com.codeit.hrbank.storage.local;

import com.codeit.hrbank.storage.FileStorage;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class LocalFileStorage implements FileStorage {

    private final Path root;

    public LocalFileStorage(@Value("${hrbank.storage.root-path}") String rootPath) {
        this.root = Path.of(rootPath);
    }

    @Override
    public void put(String storagePath, InputStream inputStream) throws IOException {
        Path target = resolveStoragePath(storagePath);
        Files.createDirectories(root);

        OutputStream output =
                Files.newOutputStream(target, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);

        try (output) {
            inputStream.transferTo(output);
        } catch (IOException | RuntimeException e) {
            try {
                Files.deleteIfExists(target);
            } catch (IOException cleanupError) {
                e.addSuppressed(cleanupError);
            }
            throw e;
        }
    }

    @Override
    public void delete(String storagePath) throws IOException {
        Files.deleteIfExists(resolveStoragePath(storagePath));
    }

    private Path resolveStoragePath(String storagePath) {
        if (!UUID.fromString(storagePath).toString().equals(storagePath)) {
            throw new IllegalArgumentException("저장 경로에는 UUID 파일명을 사용해야 합니다.");
        }
        return root.resolve(storagePath);
    }

    @Override
    public InputStream get(String storagePath) throws IOException {
        return Files.newInputStream(resolveStoragePath(storagePath));
    }
}