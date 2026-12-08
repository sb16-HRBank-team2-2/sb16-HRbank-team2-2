package com.codeit.hrbank.util;

import jakarta.servlet.http.HttpServletRequest;

public final class BackupWorkerResolver {

    private BackupWorkerResolver() {}

    // 수동 백업의 작업자는 서버가 확인한 연결 주소로 기록한다.
    // 클라이언트가 직접 보낼 수 있는 X-Forwarded-For 헤더는 여기서 읽지 않는다.
    public static String resolveWorker(HttpServletRequest request) {
        return request.getRemoteAddr();
    }
}