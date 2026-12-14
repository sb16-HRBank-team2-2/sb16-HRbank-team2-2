package com.codeit.hrbank.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class ClientIpExtractorTest {

    private static final String REMOTE_ADDR = "10.0.0.99";

    private MockHttpServletRequest request(String realIp, String forwardedFor) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr(REMOTE_ADDR);
        if (realIp != null) {
            request.addHeader("X-Real-IP", realIp);
        }
        if (forwardedFor != null) {
            request.addHeader("X-Forwarded-For", forwardedFor);
        }
        return request;
    }

    private String extract(String forwardedFor) {
        return ClientIpExtractor.extract(request(null, forwardedFor));
    }

    @Test
    @DisplayName("X-Real-IP가 있으면 X-Forwarded-For보다 우선한다")
    void realIpFirst() {
        // when & then
        assertEquals("198.51.100.20",
                ClientIpExtractor.extract(request("198.51.100.20", "203.0.113.7")));
    }

    @Test
    @DisplayName("클라이언트가 X-Forwarded-For를 위조해도 X-Real-IP를 사용한다")
    void spoofedForwardedForIgnored() {
        // when & then
        assertEquals("198.51.100.20",
                ClientIpExtractor.extract(request("198.51.100.20", "1.2.3.4, 198.51.100.20")));
    }

    @Test
    @DisplayName("X-Real-IP의 앞뒤 공백은 제거한다")
    void realIpTrimmed() {
        // when & then
        assertEquals("198.51.100.20",
                ClientIpExtractor.extract(request("  198.51.100.20  ", null)));
    }

    @Test
    @DisplayName("X-Real-IP가 IP 형식이 아니면 X-Forwarded-For를 사용한다")
    void invalidRealIpFallsBack() {
        // when & then
        assertEquals("203.0.113.7",
                ClientIpExtractor.extract(request("not-an-ip", "203.0.113.7")));
    }

    @Test
    @DisplayName("헤더가 모두 없으면 remoteAddr를 반환한다")
    void noHeader() {
        // when & then
        assertEquals(REMOTE_ADDR, extract(null));
    }

    @Test
    @DisplayName("X-Real-IP가 없고 X-Forwarded-For에 IP가 하나면 그 IP를 반환한다")
    void singleIp() {
        // when & then
        assertEquals("203.0.113.7", extract("203.0.113.7"));
    }

    @Test
    @DisplayName("X-Real-IP가 없고 X-Forwarded-For에 IP가 여러 개면 첫 번째 IP를 반환한다")
    void multipleIps() {
        // when & then
        assertEquals("203.0.113.7", extract("203.0.113.7, 10.0.0.1, 10.0.0.2"));
    }

    @Test
    @DisplayName("IP 앞뒤 공백은 제거한다")
    void trimsSpaces() {
        // when & then
        assertEquals("203.0.113.7", extract("  203.0.113.7  "));
    }

    @Test
    @DisplayName("첫 번째 값이 unknown이면 다음 IP를 반환한다")
    void skipsUnknown() {
        // when & then
        assertEquals("203.0.113.7", extract("unknown, 203.0.113.7"));
    }

    @Test
    @DisplayName("헤더가 비어 있거나 unknown뿐이면 remoteAddr를 반환한다")
    void blankOrUnknownOnly() {
        // when & then
        assertEquals(REMOTE_ADDR, extract("   "));
        assertEquals(REMOTE_ADDR, extract("unknown"));
    }

    @Test
    @DisplayName("IP 형식이 아닌 값은 건너뛰고 다음 IP를 반환한다")
    void skipsNonIp() {
        // when & then
        assertEquals("203.0.113.7", extract("not-an-ip, 203.0.113.7"));
    }

    @Test
    @DisplayName("범위를 벗어난 IPv4만 있으면 remoteAddr를 반환한다")
    void invalidIpv4Only() {
        // when & then
        assertEquals(REMOTE_ADDR, extract("999.999.999.999"));
        assertEquals(REMOTE_ADDR, extract("1.2.3"));
    }

    @Test
    @DisplayName("IPv6 주소도 그대로 반환한다")
    void ipv6() {
        // when & then
        assertEquals("2001:db8::1", extract("2001:db8::1"));
        assertEquals("::1", extract("::1"));
        assertEquals("::ffff:192.0.2.1", extract("::ffff:192.0.2.1"));
        assertEquals("2001:db8::5", ClientIpExtractor.extract(request("2001:db8::5", null)));
    }

    @Test
    @DisplayName("형식이 잘못된 IPv6는 건너뛴다")
    void invalidIpv6() {
        // when & then
        assertEquals(REMOTE_ADDR, extract("2001:db8::g1"));
        assertEquals(REMOTE_ADDR, extract("2001:db8:::1"));
    }
}
