-- V4__add_idempotency_keys_table.sql
-- Idempotency support for order and payment endpoints

CREATE TABLE IF NOT EXISTS idempotency_keys (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    key_value VARCHAR(255) NOT NULL UNIQUE,
    endpoint VARCHAR(50) NOT NULL,
    user_id VARCHAR(36) NOT NULL,
    request_body TEXT,
    response_body TEXT,
    http_status INTEGER NOT NULL,
    processed BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    processed_at TIMESTAMP
);

CREATE INDEX idx_idempotency_key_lookup ON idempotency_keys (key_value);
CREATE INDEX idx_idempotency_cleanup ON idempotency_keys (created_at);
