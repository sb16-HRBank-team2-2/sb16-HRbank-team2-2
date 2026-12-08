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
        if (!UUID.fromString(storagePath).toString().equals(storagePath)) {
            throw new IllegalArgumentException("저장 경로에는 UUID 파일명을 사용해야 합니다.");
        }

        Files.createDirectories(root);
        Path target = root.resolve(storagePath);
        OutputStream output = Files.newOutputStream(
                target, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);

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
}