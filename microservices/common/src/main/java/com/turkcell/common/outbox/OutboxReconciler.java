package com.turkcell.common.outbox;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Reconciles outbox rows with what Debezium actually published. A per-service Kafka listener calls
 * {@link #markPublished(String)} for every event observed on the service's own topics (the
 * {@code eventId} in the payload equals the outbox row id), flipping it to SENT with a publish time.
 * A scheduled sweep ({@link #sweepStalePending(Duration)}) flags rows that stayed PENDING too long.
 */
public class OutboxReconciler {

    private static final Logger LOGGER = LoggerFactory.getLogger(OutboxReconciler.class);

    private final OutboxStorePort outboxStorePort;

    public OutboxReconciler(OutboxStorePort outboxStorePort) {
        this.outboxStorePort = outboxStorePort;
    }

    public void markPublished(String eventId) {
        if (eventId == null || eventId.isBlank()) {
            LOGGER.warn("Outbox reconcile skipped: event has no eventId");
            return;
        }
        outboxStorePort.markSent(UUID.fromString(eventId), Instant.now());
    }

    public int sweepStalePending(Duration staleThreshold) {
        int flagged = outboxStorePort.flagStalePending(
                Instant.now().minus(staleThreshold),
                "not confirmed published within " + staleThreshold.toSeconds() + "s");
        if (flagged > 0) {
            LOGGER.warn("Outbox: {} event(s) still PENDING beyond {}s (Debezium may be lagging or down)",
                    flagged, staleThreshold.toSeconds());
        }
        return flagged;
    }
}
