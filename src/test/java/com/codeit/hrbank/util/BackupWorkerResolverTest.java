package com.codeit.hrbank.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class BackupWorkerResolverTest {

    @Test
    @DisplayName("요청의 연결 주소를 수동 백업 작업자로 반환한다")
    void resolvesRemoteAddress() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("192.0.2.10");

        assertThat(BackupWorkerResolver.resolveWorker(request)).isEqualTo("192.0.2.10");
    }

    @Test
    @DisplayName("전달 헤더가 있어도 서버가 확인한 연결 주소를 사용한다")
    void usesRemoteAddressWhenForwardedHeaderIsPresent() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("2001:db8::10");

        // 전달 헤더의 주소가 서버가 확인한 연결 주소를 덮어쓰지 않는지 검증한다.
        request.addHeader("X-Forwarded-For", "198.51.100.20");

        assertThat(BackupWorkerResolver.resolveWorker(request)).isEqualTo("2001:db8::10");
    }
}