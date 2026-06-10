package com.turkcell.common.persistence;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;

import com.turkcell.common.mediator.logging.RequestLogEntry;
import com.turkcell.common.mediator.logging.RequestLogWriter;

/**
 * Persists mediator request logs into the detailed {@code request_logs} table using the service's
 * own {@link JdbcTemplate}.
 */
public class JdbcRequestLogWriter implements RequestLogWriter {

    private static final String INSERT_SQL = """
            INSERT INTO request_logs
                (id, service_name, request_type, request_payload, response_payload, duration_ms, succeeded, created_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private final JdbcTemplate jdbcTemplate;

    public JdbcRequestLogWriter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void write(RequestLogEntry entry) {
        jdbcTemplate.update(INSERT_SQL,
                UUID.randomUUID(),
                entry.serviceName(),
                entry.requestType(),
                entry.requestPayload(),
                entry.responsePayload(),
                entry.durationMs(),
                entry.succeeded(),
                Timestamp.from(Instant.now()));
    }
}
