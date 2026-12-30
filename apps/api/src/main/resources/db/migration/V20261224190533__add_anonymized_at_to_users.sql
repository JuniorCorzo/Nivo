-- Flyway migration V15: Track anonymized soft-deleted users for idempotent retention purge
ALTER TABLE users
ADD COLUMN IF NOT EXISTS anonymized_at TIMESTAMP WITH TIME ZONE;

CREATE INDEX IF NOT EXISTS idx_users_pending_anonymization
ON users (deleted_at)
WHERE deleted_at IS NOT NULL AND anonymized_at IS NULL;
