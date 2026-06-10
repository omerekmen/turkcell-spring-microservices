package com.turkcell.common.outbox;

import java.time.Instant;
import java.util.UUID;

public interface OutboxStorePort {

    /** Persists a new outbox event (status PENDING). */
    void save(OutboxRecord record);

    /** Marks an event as published to Kafka. Idempotent (no-op if already SENT). */
    void markSent(UUID eventId, Instant processedAt);

    /**
     * Flags rows still PENDING and older than {@code threshold}: increments {@code retry_count} and
     * records {@code errorMessage}. With CDC, Debezium keeps republishing from the WAL, so this is a
     * staleness/visibility signal rather than an app-driven retry.
     *
     * @return number of rows flagged.
     */
    int flagStalePending(Instant threshold, String errorMessage);
}
