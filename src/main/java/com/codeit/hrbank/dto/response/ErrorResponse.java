package com.codeit.hrbank.dto.response;


import com.codeit.hrbank.exception.ErrorCode;

import java.time.Instant;

public record ErrorResponse(
        Instant timestamp,
        int status,
        String message,
        String details
) {

    public static ErrorResponse of(ErrorCode errorCode) {
        return of(errorCode, null);
    }

    public static ErrorResponse of(ErrorCode errorCode, String details) {
        return new ErrorResponse(Instant.now(), errorCode.getStatus().value(),
                errorCode.getMessage(), details);
    }
}
