package com.turkcell.common.mediator.logging;

import com.turkcell.common.mediator.pipeline.PipelineBehavior;
import com.turkcell.common.mediator.pipeline.RequestHandlerDelegate;
import org.springframework.core.annotation.Order;

import java.util.List;

@Order(20)
public class LoggingBehavior implements PipelineBehavior {

    private final String serviceName;
    private final List<RequestLogWriter> requestLogWriters;

    public LoggingBehavior(String serviceName, List<RequestLogWriter> requestLogWriters) {
        this.serviceName = serviceName;
        this.requestLogWriters = requestLogWriters;
    }

    @Override
    public boolean supports(Object request) {
        return !(request instanceof NotLoggableRequest);
    }

    @Override
    public <R> R handle(Object request, RequestHandlerDelegate<R> next) {
        long start = System.currentTimeMillis();
        boolean succeeded = false;
        R response = null;
        try {
            response = next.invoke();
            succeeded = true;
            return response;
        } finally {
            long duration = System.currentTimeMillis() - start;
            RequestLogEntry entry = new RequestLogEntry(
                    serviceName,
                    request.getClass().getSimpleName(),
                    String.valueOf(request),
                    response == null ? null : String.valueOf(response),
                    duration,
                    succeeded);
            for (RequestLogWriter writer : requestLogWriters) {
                try {
                    writer.write(entry);
                } catch (Exception ignore) {
                    // Logging writers are optional; failures must not affect request flow.
                }
            }
        }
    }
}
