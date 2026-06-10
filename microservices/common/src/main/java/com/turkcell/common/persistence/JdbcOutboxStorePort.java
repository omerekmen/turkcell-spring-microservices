package com.turkcell.common.persistence;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;

import com.turkcell.common.outbox.OutboxRecord;
import com.turkcell.common.outbox.OutboxStatus;
import com.turkcell.common.outbox.OutboxStorePort;

/**
 * Stores outbox records into the {@code outbox_events} table via {@link JdbcTemplate}. Because
 * {@code JdbcTemplate} joins the ambient Spring transaction, the insert commits atomically with
 * the business changes made in the same service method (transactional outbox pattern).
 */
public class JdbcOutboxStorePort implements OutboxStorePort {

    private static final String INSERT_SQL = """
            INSERT INTO outbox_events
                (id, aggregate_type, aggregate_id, event_type, payload, status,
                 error_message, retry_count, created_at, processed_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String MARK_SENT_SQL = """
            UPDATE outbox_events
            SET status = ?, processed_at = ?
            WHERE id = ? AND status <> ?
            """;

    private static final String FLAG_STALE_SQL = """
            UPDATE outbox_events
            SET retry_count = retry_count + 1, error_message = ?
            WHERE status = ? AND created_at < ?
            """;

    private final JdbcTemplate jdbcTemplate;

    public JdbcOutboxStorePort(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void save(OutboxRecord record) {
        jdbcTemplate.update(INSERT_SQL,
                record.id(),
                record.aggregateType(),
                record.aggregateId(),
                record.eventType(),
                record.payload(),
                OutboxStatus.PENDING.name(),
                record.errorMessage(),
                record.retryCount(),
                record.createdAt() == null ? null : Timestamp.from(record.createdAt()),
                record.processedAt() == null ? null : Timestamp.from(record.processedAt()));
    }

    @Override
    public void markSent(UUID eventId, Instant processedAt) {
        jdbcTemplate.update(MARK_SENT_SQL,
                OutboxStatus.SENT.name(),
                Timestamp.from(processedAt),
                eventId,
                OutboxStatus.SENT.name());
    }

    @Override
    public int flagStalePending(Instant threshold, String errorMessage) {
        return jdbcTemplate.update(FLAG_STALE_SQL,
                errorMessage,
                OutboxStatus.PENDING.name(),
                Timestamp.from(threshold));
    }
}
