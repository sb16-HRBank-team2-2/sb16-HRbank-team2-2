package com.codeit.hrbank.util;

import jakarta.servlet.http.HttpServletRequest;

public final class ClientIpExtractor {

    private static final String X_FORWARDED_FOR = "X-Forwarded-For";
    private static final String UNKNOWN = "unknown";
    private static final int MAX_IP_LENGTH = 45;

    private ClientIpExtractor() {
    }

    public static String extract(HttpServletRequest request) {
        String forwardedFor = request.getHeader(X_FORWARDED_FOR);
        if (forwardedFor != null) {
            for (String candidate : forwardedFor.split(",")) {
                String ip = candidate.trim();
                if (isValid(ip)) {
                    return ip;
                }
            }
        }
        return request.getRemoteAddr();
    }

    private static boolean isValid(String ip) {
        return !ip.isEmpty()
                && !UNKNOWN.equalsIgnoreCase(ip)
                && ip.length() <= MAX_IP_LENGTH;
    }
}
