package com.turkcell.common.outbox;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
// import jakarta.persistence.EnumType;
// import jakarta.persistence.Enumerated;

public record OutboxRecord(
        UUID id,
        String aggregateType,
        String aggregateId,
        String eventType,
        @Column(columnDefinition = "TEXT")
        String payload,
        String errorMessage,
        int retryCount,

        Instant createdAt,
        Instant processedAt

        // @Enumerated(EnumType.STRING)
        // OutboxStatus status; // PENDING, SENT, FAILED
) {
}