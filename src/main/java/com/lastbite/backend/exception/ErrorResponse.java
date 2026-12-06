package com.lastbite.backend.exception;

import java.time.Instant;

public record ErrorResponse(

        int status,
        String code,
        String message,
        Instant timestamp

) {

    public static ErrorResponse of(ErrorCode errorCode) {

        return new ErrorResponse(
                errorCode.getStatus().value(),
                errorCode.name(),
                errorCode.getMessage(),
                Instant.now()
        );
    }

    public static ErrorResponse of(
            ErrorCode errorCode,
            String message
    ) {

        return new ErrorResponse(
                errorCode.getStatus().value(),
                errorCode.name(),
                message,
                Instant.now()
        );
    }
}