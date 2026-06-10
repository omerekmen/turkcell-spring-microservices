package com.turkcell.common.persistence;

import java.sql.Timestamp;
import java.time.Instant;

import org.springframework.jdbc.core.JdbcTemplate;

import com.turkcell.common.inbox.InboxStorePort;

/**
 * Records processed message ids in {@code inbox_messages}. The {@code ON CONFLICT DO NOTHING}
 * insert is atomic, so a duplicate delivery affects zero rows and is reported as already-processed.
 */
public class JdbcInboxStore implements InboxStorePort {

    private static final String INSERT_SQL = """
            INSERT INTO inbox_messages (message_id, event_type, processed_at)
            VALUES (?, ?, ?)
            ON CONFLICT (message_id) DO NOTHING
            """;

    private final JdbcTemplate jdbcTemplate;

    public JdbcInboxStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public boolean record(String messageId, String eventType) {
        int inserted = jdbcTemplate.update(INSERT_SQL, messageId, eventType, Timestamp.from(Instant.now()));
        return inserted > 0;
    }
}
