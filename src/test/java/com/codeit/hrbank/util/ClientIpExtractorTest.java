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

    private String extract(String forwardedFor) {
        return ClientIpExtractor.extract(requestWithHeader(forwardedFor));
    }

    @Test
    @DisplayName("X-Forwarded-For 헤더가 없으면 remoteAddr를 반환한다")
    void noHeader() {
        assertEquals(REMOTE_ADDR, extract(null));
    }

    @Test
    @DisplayName("X-Forwarded-For에 IP가 하나면 그 IP를 반환한다")
    void singleIp() {
        assertEquals("203.0.113.7", extract("203.0.113.7"));
    }

    @Test
    @DisplayName("X-Forwarded-For에 IP가 여러 개면 첫 번째 IP를 반환한다")
    void multipleIps() {
        assertEquals("203.0.113.7", extract("203.0.113.7, 10.0.0.1, 10.0.0.2"));
    }

    @Test
    @DisplayName("IP 앞뒤 공백은 제거한다")
    void trimsSpaces() {
        assertEquals("203.0.113.7", extract("  203.0.113.7  "));
    }

    @Test
    @DisplayName("첫 번째 값이 unknown이면 다음 IP를 반환한다")
    void skipsUnknown() {
        assertEquals("203.0.113.7", extract("unknown, 203.0.113.7"));
    }

    @Test
    @DisplayName("헤더가 비어 있거나 unknown뿐이면 remoteAddr를 반환한다")
    void blankOrUnknownOnly() {
        assertEquals(REMOTE_ADDR, extract("   "));
        assertEquals(REMOTE_ADDR, extract("unknown"));
    }

    @Test
    @DisplayName("IP 형식이 아닌 값은 건너뛰고 다음 IP를 반환한다")
    void skipsNonIp() {
        assertEquals("203.0.113.7", extract("not-an-ip, 203.0.113.7"));
    }

    @Test
    @DisplayName("범위를 벗어난 IPv4만 있으면 remoteAddr를 반환한다")
    void invalidIpv4Only() {
        assertEquals(REMOTE_ADDR, extract("999.999.999.999"));
        assertEquals(REMOTE_ADDR, extract("1.2.3"));
    }

    @Test
    @DisplayName("IPv6 주소도 그대로 반환한다")
    void ipv6() {
        assertEquals("2001:db8::1", extract("2001:db8::1"));
        assertEquals("::1", extract("::1"));
        assertEquals("::ffff:192.0.2.1", extract("::ffff:192.0.2.1"));
    }

    @Test
    @DisplayName("형식이 잘못된 IPv6는 건너뛴다")
    void invalidIpv6() {
        assertEquals(REMOTE_ADDR, extract("2001:db8::g1"));
        assertEquals(REMOTE_ADDR, extract("2001:db8:::1"));
    }
}
