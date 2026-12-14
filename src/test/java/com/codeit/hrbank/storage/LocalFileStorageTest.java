package com.codeit.hrbank.storage;

import static org.assertj.core.api.Assertions.assertThat;

import com.codeit.hrbank.storage.local.LocalFileStorage;
import java.io.ByteArrayInputStream;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalFileStorageTest {

    @TempDir Path root;

    @Test
    @DisplayName("첫 바이트를 읽을 수 있어도 기대 크기보다 짧은 파일은 읽을 수 없는 것으로 판단한다")
    void rejectsTruncatedCsvEvenWhenFirstByteIsReadable() throws Exception {
        // given
        var storage = new LocalFileStorage(root.toString());
        String path = UUID.randomUUID().toString();
        storage.put(path, new ByteArrayInputStream(new byte[] {1, 2}));

        // when & then
        assertThat(storage.isReadable(path, 2)).isTrue();
        assertThat(storage.isReadable(path, 3)).isFalse();
    }
}
