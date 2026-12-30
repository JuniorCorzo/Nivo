-- Retention metadata and partial indexes for automated PII cleanup (ANC-135)

ALTER TABLE notification_logs
    ADD COLUMN IF NOT EXISTS anonymized_at TIMESTAMPTZ;

CREATE INDEX IF NOT EXISTS idx_notification_logs_retention_created_at
    ON notification_logs (created_at)
    WHERE anonymized_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_user_invitations_retention_status_created_at
    ON user_invitations (status, created_at)
    WHERE status IN ('EXPIRED', 'REVOKED');
