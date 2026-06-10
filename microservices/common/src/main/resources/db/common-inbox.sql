CREATE TABLE IF NOT EXISTS inbox_messages (
    message_id VARCHAR(255) PRIMARY KEY,
    event_type VARCHAR(200) NOT NULL,
    processed_at TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_inbox_messages_processed_at ON inbox_messages(processed_at);
