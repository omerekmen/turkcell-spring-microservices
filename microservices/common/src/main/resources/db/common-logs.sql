CREATE TABLE IF NOT EXISTS exception_logs (
    id UUID PRIMARY KEY,
    service_name VARCHAR(100),
    exception_type VARCHAR(255) NOT NULL,
    message TEXT,
    stack_trace TEXT NOT NULL,
    http_method VARCHAR(10),
    request_uri TEXT,
    status_code INTEGER,
    occurred_at TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_exception_logs_occurred_at ON exception_logs(occurred_at);
CREATE INDEX IF NOT EXISTS idx_exception_logs_service ON exception_logs(service_name);

CREATE TABLE IF NOT EXISTS request_logs (
    id UUID PRIMARY KEY,
    service_name VARCHAR(100),
    request_type VARCHAR(255),
    request_payload TEXT,
    response_payload TEXT,
    duration_ms BIGINT,
    succeeded BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_request_logs_created_at ON request_logs(created_at);
CREATE INDEX IF NOT EXISTS idx_request_logs_service ON request_logs(service_name);
