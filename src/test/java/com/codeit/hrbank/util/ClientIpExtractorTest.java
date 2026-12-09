package com.codeit.hrbank.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class ClientIpExtractorTest {

    private static final String REMOTE_ADDR = "10.0.0.99";

    private MockHttpServletRequest requestWithHeader(String forwardedFor) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr(REMOTE_ADDR);
        if (forwardedFor != null) {
            request.addHeader("X-Forwarded-For", forwardedFor);
        }
        return request;
    }

    @Test
    @DisplayName("X-Forwarded-For 헤더가 없으면 remoteAddr를 반환한다")
    void noHeader() {
        assertEquals(REMOTE_ADDR, ClientIpExtractor.extract(requestWithHeader(null)));
    }

    @Test
    @DisplayName("X-Forwarded-For에 IP가 하나면 그 IP를 반환한다")
    void singleIp() {
        assertEquals("203.0.113.7", ClientIpExtractor.extract(requestWithHeader("203.0.113.7")));
    }

    @Test
    @DisplayName("X-Forwarded-For에 IP가 여러 개면 첫 번째 IP를 반환한다")
    void multipleIps() {
        assertEquals("203.0.113.7",
                ClientIpExtractor.extract(requestWithHeader("203.0.113.7, 10.0.0.1, 10.0.0.2")));
    }

    @Test
    @DisplayName("IP 앞뒤 공백은 제거한다")
    void trimsSpaces() {
        assertEquals("203.0.113.7", ClientIpExtractor.extract(requestWithHeader("  203.0.113.7  ")));
    }

    @Test
    @DisplayName("첫 번째 값이 unknown이면 다음 IP를 반환한다")
    void skipsUnknown() {
        assertEquals("203.0.113.7",
                ClientIpExtractor.extract(requestWithHeader("unknown, 203.0.113.7")));
    }

    @Test
    @DisplayName("헤더가 비어 있거나 unknown뿐이면 remoteAddr를 반환한다")
    void blankOrUnknownOnly() {
        assertEquals(REMOTE_ADDR, ClientIpExtractor.extract(requestWithHeader("   ")));
        assertEquals(REMOTE_ADDR, ClientIpExtractor.extract(requestWithHeader("unknown")));
    }

    @Test
    @DisplayName("IPv6 주소도 그대로 반환한다")
    void ipv6() {
        assertEquals("2001:db8::1", ClientIpExtractor.extract(requestWithHeader("2001:db8::1")));
    }
}
