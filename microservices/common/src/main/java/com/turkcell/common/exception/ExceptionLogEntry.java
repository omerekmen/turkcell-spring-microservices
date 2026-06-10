package com.turkcell.common.exception;

import java.time.Instant;
import java.util.UUID;

public record ExceptionLogEntry(
        UUID logId,
        String serviceName,
        String exceptionType,
        String message,
        String stackTrace,
        String httpMethod,
        String requestUri,
        int statusCode,
        Instant occurredAt
) {
}
