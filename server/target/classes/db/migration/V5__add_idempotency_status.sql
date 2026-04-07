-- V5__add_idempotency_status.sql
-- Add status column for exactly-once semantics

ALTER TABLE idempotency_keys
    ADD COLUMN IF NOT EXISTS status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED';

-- Backfill: processed=true → COMPLETED, processed=false → PROCESSING
UPDATE idempotency_keys SET status = 'COMPLETED' WHERE processed = true;
UPDATE idempotency_keys SET status = 'PROCESSING' WHERE processed = false;

-- Drop old boolean column after migration
ALTER TABLE idempotency_keys DROP COLUMN IF EXISTS processed;
