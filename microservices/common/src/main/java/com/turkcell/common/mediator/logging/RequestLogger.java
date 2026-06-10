package com.turkcell.common.mediator.logging;

import java.util.List;

/**
 * Writes a structured {@link RequestLogEntry} to every {@link RequestLogWriter}. This is the
 * n-layered counterpart to {@link LoggingBehavior}: services that do not dispatch through the
 * mediator (e.g. payment-service) can record their HTTP requests / consumed events to the same
 * {@code request_logs} table instead of relying only on slf4j.
 */
public class RequestLogger {

    private final String serviceName;
    private final List<RequestLogWriter> requestLogWriters;

    public RequestLogger(String serviceName, List<RequestLogWriter> requestLogWriters) {
        this.serviceName = serviceName;
        this.requestLogWriters = requestLogWriters;
    }

    public void log(String requestType, String payload, String response, long durationMs, boolean succeeded) {
        RequestLogEntry entry = new RequestLogEntry(serviceName, requestType, payload, response, durationMs, succeeded);
        for (RequestLogWriter writer : requestLogWriters) {
            try {
                writer.write(entry);
            } catch (Exception ignore) {
                // Logging writers are optional; failures must not affect request flow.
            }
        }
    }
}
