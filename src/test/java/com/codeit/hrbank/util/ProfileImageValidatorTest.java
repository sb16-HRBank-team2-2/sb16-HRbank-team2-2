package com.codeit.hrbank.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

class ProfileImageValidatorTest {
    private final ProfileImageValidator validator = new ProfileImageValidator();

    // 시그니처 판별의 단위 테스트용 헤더이며 완전한 이미지 파일은 아니다.
    private static final byte[] PNG = {(byte) 0x89, 0x50, 0x4e, 0x47, 13, 10, 26, 10};
    private static final byte[] JPEG = {(byte) 0xff, (byte) 0xd8, (byte) 0xff};
    private static final byte[] WEBP = {'R', 'I', 'F', 'F', 4, 0, 0, 0, 'W', 'E', 'B', 'P'};

    static Stream<Arguments> supportedImages() {
        return Stream.of(
                Arguments.of("profile.png", PNG, "image/png"),
                Arguments.of("profile.PNG", PNG, "image/png"),
                Arguments.of("profile.jpg", JPEG, "image/jpeg"),
                Arguments.of("profile.jpeg", JPEG, "image/jpeg"),
                Arguments.of("profile.webp", WEBP, "image/webp"));
    }

    @ParameterizedTest(name = "{0} -> {2}")
    @MethodSource("supportedImages")
    void acceptsSupportedSignaturesAndReturnsDetectedMime(String name, byte[] bytes, String mime)
            throws IOException {
        // 요청 MIME을 신뢰하지 않고 실제 시그니처로 타입을 결정해야 한다.
        assertThat(validator.validate(new MockMultipartFile("profile", name, "text/html", bytes)))
                .isEqualTo(mime);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"profile", ".png", "profile.", "profile.html", "profile.svg"})
    void rejectsUnsupportedFileNames(String name) {
        assertInvalid(new MockMultipartFile("profile", name, "image/png", PNG));
    }

    static Stream<Arguments> invalidContents() {
        return Stream.of(
                Arguments.of("profile.png", "<html>fake</html>".getBytes(StandardCharsets.UTF_8)),
                Arguments.of("profile.jpg", PNG),
                Arguments.of("profile.png", new byte[] {(byte) 0x89, 0x50}),
                Arguments.of("profile.webp", new byte[] {'R', 'I', 'F', 'F'}),
                Arguments.of("profile.webp", new byte[] {0, 0, 0, 0, 4, 0, 0, 0, 'W', 'E', 'B', 'P'}),
                Arguments.of("profile.webp", new byte[] {'R', 'I', 'F', 'F', 4, 0, 0, 0, 'W', 'A', 'V', 'E'}));
    }

    @ParameterizedTest
    @MethodSource("invalidContents")
    void rejectsDisguisedMismatchedAndTruncatedContents(String name, byte[] bytes) {
        assertInvalid(new MockMultipartFile("profile", name, "image/png", bytes));
    }

    @Test
    void rejectsNullAndEmptyFiles() {
        assertInvalid(null);
        assertInvalid(new MockMultipartFile("profile", "empty.png", "image/png", new byte[0]));
    }

    @Test
    void acceptsExactlyFiveMiB() throws IOException {
        byte[] bytes = new byte[5 * 1024 * 1024];
        System.arraycopy(PNG, 0, bytes, 0, PNG.length);
        assertThat(validator.validate(new MockMultipartFile("profile", "large.png", "image/png", bytes)))
                .isEqualTo("image/png");
    }

    @Test
    void rejectsFilesOverFiveMiBBeforeReading() throws IOException {
        MultipartFile file = mock(MultipartFile.class);
        when(file.getSize()).thenReturn(5L * 1024 * 1024 + 1);
        BusinessException error = assertThrows(BusinessException.class, () -> validator.validate(file));
        assertThat(error.getErrorCode()).isEqualTo(ErrorCode.FILE_SIZE_EXCEEDED);
        verify(file, never()).getInputStream();
    }

    @Test
    void propagatesFileReadFailure() throws IOException {
        MultipartFile file = mock(MultipartFile.class);
        when(file.getOriginalFilename()).thenReturn("profile.png");
        IOException failure = new IOException("read failed");
        when(file.getInputStream()).thenThrow(failure);
        assertThat(assertThrows(IOException.class, () -> validator.validate(file))).isSameAs(failure);
    }

    private void assertInvalid(MultipartFile file) {
        BusinessException error = assertThrows(BusinessException.class, () -> validator.validate(file));
        assertThat(error.getErrorCode()).isEqualTo(ErrorCode.INVALID_FILE_TYPE);
    }
}
