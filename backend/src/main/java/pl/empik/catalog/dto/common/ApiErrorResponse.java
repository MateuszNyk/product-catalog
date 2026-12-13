package pl.empik.catalog.dto.common;

import pl.empik.catalog.exception.ErrorCode;

import java.time.Instant;
import java.util.Map;

public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String code,
        String message,
        Map<String, String> fieldErrors
) {
    public static ApiErrorResponse of(ErrorCode errorCode) {
        return new ApiErrorResponse(
                Instant.now(),
                errorCode.getStatus().value(),
                errorCode.name(),
                errorCode.getMessageTemplate(),
                Map.of()
        );
    }

    public static ApiErrorResponse of(ErrorCode errorCode, String message) {
        return new ApiErrorResponse(
                Instant.now(),
                errorCode.getStatus().value(),
                errorCode.name(),
                message,
                Map.of()
        );
    }
}