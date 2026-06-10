package com.turkcell.common.mediator.monitoring;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;

import com.turkcell.common.mediator.pipeline.PipelineBehavior;
import com.turkcell.common.mediator.pipeline.RequestHandlerDelegate;

/** Outermost behavior: times every request and warns when one exceeds the slow threshold. */
@Order(10)
public class PerformanceBehavior implements PipelineBehavior {

    private static final Logger LOGGER = LoggerFactory.getLogger(PerformanceBehavior.class);

    private final long slowThresholdMs;

    public PerformanceBehavior(long slowThresholdMs) {
        this.slowThresholdMs = slowThresholdMs;
    }

    @Override
    public boolean supports(Object request) {
        return true;
    }

    @Override
    public <R> R handle(Object request, RequestHandlerDelegate<R> next) {
        long start = System.currentTimeMillis();
        try {
            return next.invoke();
        } finally {
            long duration = System.currentTimeMillis() - start;
            if (duration >= slowThresholdMs) {
                LOGGER.warn("Slow request {} took {}ms (threshold {}ms)",
                        request.getClass().getSimpleName(), duration, slowThresholdMs);
            }
        }
    }
}
