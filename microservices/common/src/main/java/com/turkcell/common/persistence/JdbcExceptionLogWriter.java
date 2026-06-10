package com.turkcell.common.persistence;

import java.sql.Timestamp;

import org.springframework.jdbc.core.JdbcTemplate;

import com.turkcell.common.exception.ExceptionLogEntry;
import com.turkcell.common.exception.ExceptionLogWriter;

/**
 * Persists handled exceptions into the detailed {@code exception_logs} table using the service's
 * own {@link JdbcTemplate}.
 */
public class JdbcExceptionLogWriter implements ExceptionLogWriter {

    private static final String INSERT_SQL = """
            INSERT INTO exception_logs
                (id, service_name, exception_type, message, stack_trace, http_method, request_uri, status_code, occurred_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private final JdbcTemplate jdbcTemplate;

    public JdbcExceptionLogWriter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void write(ExceptionLogEntry entry) {
        jdbcTemplate.update(INSERT_SQL,
                entry.logId(),
                entry.serviceName(),
                entry.exceptionType(),
                entry.message(),
                entry.stackTrace(),
                entry.httpMethod(),
                entry.requestUri(),
                entry.statusCode(),
                entry.occurredAt() == null ? null : Timestamp.from(entry.occurredAt()));
    }
}
