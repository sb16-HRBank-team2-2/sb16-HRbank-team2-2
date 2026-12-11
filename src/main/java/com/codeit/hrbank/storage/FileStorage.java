package com.codeit.hrbank.storage;

import java.io.IOException;
import java.io.InputStream;

public interface FileStorage {
    void put(String storagePath, InputStream inputStream) throws IOException;
    void delete(String storagePath) throws IOException;
    InputStream get(String storagePath) throws IOException;
}