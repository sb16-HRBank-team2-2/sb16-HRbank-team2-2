package com.codeit.hrbank.dto.response;

import java.io.InputStream;

public record FileDownloadDto(
        String fileName, String contentType, long size, InputStream inputStream) {

}