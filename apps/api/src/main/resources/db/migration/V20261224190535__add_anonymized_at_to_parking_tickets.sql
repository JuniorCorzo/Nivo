-- Track when PII (license_plate, phone_number) on expired CLOSED/LOST tickets was anonymized.
ALTER TABLE parking_tickets
    ADD COLUMN IF NOT EXISTS anonymized_at TIMESTAMP WITH TIME ZONE;

-- Partial index for scheduled photo retention cleanup (CLOSED/LOST tickets with photo_url still present).
CREATE INDEX IF NOT EXISTS idx_parking_tickets_photo_retention
    ON parking_tickets ((COALESCE(closed_at, exit_time, entry_time)))
    WHERE status IN ('CLOSED', 'LOST')
      AND photo_url IS NOT NULL
      AND deleted_at IS NULL;

-- Partial index for scheduled PII anonymization (CLOSED/LOST tickets not yet anonymized).
CREATE INDEX IF NOT EXISTS idx_parking_tickets_pii_retention
    ON parking_tickets ((COALESCE(closed_at, exit_time, entry_time)))
    WHERE status IN ('CLOSED', 'LOST')
      AND anonymized_at IS NULL
      AND deleted_at IS NULL;
