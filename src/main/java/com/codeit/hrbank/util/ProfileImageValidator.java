package com.codeit.hrbank.util;

import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

@Component
public class ProfileImageValidator {

    private static final long MAX_FILE_SIZE = 5L * 1024L * 1024L;
    private static final int HEADER_LENGTH = 12;

    private static final byte[] PNG_SIGNATURE = {
            (byte) 0x89, 0x50, 0x4E, 0x47,
            0x0D, 0x0A, 0x1A, 0x0A
    };

    private static final byte[] JPEG_SIGNATURE = {
            (byte) 0xFF, (byte) 0xD8, (byte) 0xFF
    };

    private static final byte[] RIFF_SIGNATURE = {
            0x52, 0x49, 0x46, 0x46
    };

    private static final byte[] WEBP_SIGNATURE = {
            0x57, 0x45, 0x42, 0x50
    };

    public String validate(MultipartFile profile) throws IOException {
        validateFileSize(profile);

        String expectedContentType = contentTypeFromExtension(profile.getOriginalFilename());

        byte[] header;
        try (InputStream is = profile.getInputStream()) {
            header = is.readNBytes(HEADER_LENGTH);
        }

        String detectedContentType = detectContentType(header);

        if (!expectedContentType.equals(detectedContentType)) {
            throw new BusinessException(ErrorCode.INVALID_FILE_TYPE);
        }

        return detectedContentType;
    }

    // 파일 사이즈 검증
    private void validateFileSize(MultipartFile profile) throws IOException {
        if (profile == null || profile.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_FILE_TYPE);
        }

        if (profile.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException(ErrorCode.FILE_SIZE_EXCEEDED);
        }
    }

    // 파일 확장자 검증
    private String contentTypeFromExtension(String filename) {
        if (filename == null || filename.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_FILE_TYPE);
        }

        int dotIndex = filename.lastIndexOf('.');

        if (dotIndex <= 0 || dotIndex == filename.length() -1) {
            throw new BusinessException(ErrorCode.INVALID_FILE_TYPE);
        }

        String extension = filename.substring(dotIndex + 1).toLowerCase(Locale.ROOT);

        return switch (extension) {
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            case "webp" -> "image/webp";
            default -> throw new BusinessException(ErrorCode.INVALID_FILE_TYPE);
        };
    }

    // 헤더에서 파일 확장자 추출
    private String detectContentType(byte[] header) {
        if (matchesAt(header, 0, JPEG_SIGNATURE)) {
            return "image/jpeg";
        }
        if (matchesAt(header, 0, PNG_SIGNATURE)) {
            return "image/png";
        }
        if (matchesAt(header, 0, RIFF_SIGNATURE)
                && matchesAt(header, 8, WEBP_SIGNATURE)) {
            return "image/webp";
        }

        throw new BusinessException(ErrorCode.INVALID_FILE_TYPE);
    }

    private boolean matchesAt(byte[] bytes, int offset, byte[] signature) {
        if (bytes.length < offset + signature.length) {
            return false;
        }

        for (int i = 0; i < signature.length; i++) {
            if (bytes[offset + i] != signature[i]) {
                return false;
            }
        }

        return true;
    }
}
