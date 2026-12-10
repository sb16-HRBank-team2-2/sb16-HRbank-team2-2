package com.codeit.hrbank.util;

import jakarta.servlet.http.HttpServletRequest;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.regex.Pattern;

/**
 * 요청자 IP를 추출한다.
 * 1. X-Real-IP: 배포 환경(Railway) 엣지 프록시가 클라이언트 값을 덮어써서 설정하므로 위조할 수 없다.
 * 2. X-Forwarded-For: X-Real-IP가 없는 환경을 위한 대체 수단으로, 첫 번째 유효한 IP를 사용한다.
 * 3. remoteAddr: 프록시가 없는 환경(로컬 등).
 */
public final class ClientIpExtractor {

    private static final String X_REAL_IP = "X-Real-IP";
    private static final String X_FORWARDED_FOR = "X-Forwarded-For";

    private static final String IPV4_OCTET = "(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)";
    private static final Pattern IPV4 =
            Pattern.compile("^" + IPV4_OCTET + "(\\." + IPV4_OCTET + "){3}$");

    // InetAddress가 DNS 조회 없이 IPv6 리터럴로만 해석하도록 허용 문자를 제한한다.
    private static final Pattern IPV6_CHARS = Pattern.compile("^[0-9a-fA-F:][0-9a-fA-F:.]*$");

    private ClientIpExtractor() {
    }

    public static String extract(HttpServletRequest request) {
        String realIp = request.getHeader(X_REAL_IP);
        if (realIp != null && isIpAddress(realIp.trim())) {
            return realIp.trim();
        }

        String forwardedFor = request.getHeader(X_FORWARDED_FOR);
        if (forwardedFor != null) {
            for (String candidate : forwardedFor.split(",")) {
                String ip = candidate.trim();
                if (isIpAddress(ip)) {
                    return ip;
                }
            }
        }
        return request.getRemoteAddr();
    }

    static boolean isIpAddress(String value) {
        return isIpv4(value) || isIpv6(value);
    }

    private static boolean isIpv4(String value) {
        return IPV4.matcher(value).matches();
    }

    private static boolean isIpv6(String value) {
        if (!value.contains(":") || !IPV6_CHARS.matcher(value).matches()) {
            return false;
        }
        try {
            return InetAddress.getByName(value) instanceof Inet6Address
                    || value.toLowerCase().startsWith("::ffff:");
        } catch (UnknownHostException e) {
            return false;
        }
    }
}
