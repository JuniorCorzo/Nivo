CREATE TABLE IF NOT EXISTS nivo.data_deletion_requests (
    id UUID PRIMARY KEY,
    tracking_code VARCHAR(32) NOT NULL UNIQUE,
    requester_email VARCHAR(255) NOT NULL,
    full_name VARCHAR(150),
    license_plate VARCHAR(20),
    reason TEXT,
    status VARCHAR(24) NOT NULL CHECK (status IN ('PENDING_VERIFICATION', 'VERIFIED', 'IN_REVIEW', 'COMPLETED', 'REJECTED')),
    verification_token_hash VARCHAR(64),
    verification_expires_at TIMESTAMP WITH TIME ZONE,
    verified_at TIMESTAMP WITH TIME ZONE,
    resolved_at TIMESTAMP WITH TIME ZONE,
    resolved_by UUID REFERENCES nivo.users(id) ON DELETE SET NULL,
    resolution_note TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_data_deletion_requests_status_created_at
    ON nivo.data_deletion_requests (status, created_at);
