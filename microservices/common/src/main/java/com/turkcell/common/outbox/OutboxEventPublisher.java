package com.turkcell.common.outbox;

import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Convenience over {@link OutboxService}: serializes an event payload to JSON and writes a
 * {@link OutboxRecord} to the outbox table. Call this from inside the same transaction as the
 * business change so the event is committed atomically (transactional outbox); Debezium then
 * picks the row up and routes it to Kafka.
 *
 * <p>Every emitted payload is enriched with an {@code eventId} (the outbox record id) so consumers
 * have a stable, unique key for inbox-based idempotency.
 */
public class OutboxEventPublisher {

    private final OutboxService outboxService;
    private final ObjectMapper objectMapper;

    public OutboxEventPublisher(OutboxService outboxService, ObjectMapper objectMapper) {
        this.outboxService = outboxService;
        this.objectMapper = objectMapper;
    }

    public void publish(String aggregateType, String aggregateId, String eventType, Object payload) {
        UUID eventId = UUID.randomUUID();
        outboxService.add(new OutboxRecord(
                eventId,
                aggregateType,
                aggregateId,
                eventType,
                serialize(payload, eventId),
                null,
                0,
                Instant.now(),
                null));
    }

    private String serialize(Object payload, UUID eventId) {
        try {
            ObjectNode node = payload instanceof String string
                    ? (ObjectNode) objectMapper.readTree(string)
                    : objectMapper.valueToTree(payload);
            node.put("eventId", eventId.toString());
            return objectMapper.writeValueAsString(node);
        } catch (Exception exception) {
            throw new IllegalArgumentException("Failed to serialize outbox event payload", exception);
        }
    }
}
