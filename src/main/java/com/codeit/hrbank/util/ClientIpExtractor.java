package com.codeit.hrbank.util;

import jakarta.servlet.http.HttpServletRequest;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.regex.Pattern;

public final class ClientIpExtractor {

    private static final String X_FORWARDED_FOR = "X-Forwarded-For";

    private static final String IPV4_OCTET = "(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)";
    private static final Pattern IPV4 =
            Pattern.compile("^" + IPV4_OCTET + "(\\." + IPV4_OCTET + "){3}$");

    // InetAddress가 DNS 조회 없이 IPv6 리터럴로만 해석하도록 허용 문자를 제한한다.
    private static final Pattern IPV6_CHARS = Pattern.compile("^[0-9a-fA-F:][0-9a-fA-F:.]*$");

    private ClientIpExtractor() {
    }

    public static String extract(HttpServletRequest request) {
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
