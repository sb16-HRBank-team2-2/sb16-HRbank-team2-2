package com.codeit.hrbank.storage;

import static org.assertj.core.api.Assertions.assertThat;

import com.codeit.hrbank.storage.local.LocalFileStorage;
import java.io.ByteArrayInputStream;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalFileStorageTest {

    @TempDir Path root;

    @Test
    void rejectsTruncatedCsvEvenWhenFirstByteIsReadable() throws Exception {
        var storage = new LocalFileStorage(root.toString());
        String path = UUID.randomUUID().toString();
        storage.put(path, new ByteArrayInputStream(new byte[] {1, 2}));

        assertThat(storage.isReadable(path, 2)).isTrue();
        assertThat(storage.isReadable(path, 3)).isFalse();
    }
}
