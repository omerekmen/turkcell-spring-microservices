package com.turkcell.common.mediator.logging;

public record RequestLogEntry(
        String serviceName,
        String requestType,
        String requestPayload,
        String responsePayload,
        long durationMs,
        boolean succeeded) {
}
