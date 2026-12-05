-- Migration V14: Expire stranded pending provider checkouts after removing ePayco integration
UPDATE nivo.payments
SET status = 'EXPIRED',
    updated_at = CURRENT_TIMESTAMP
WHERE status IN ('PENDING_PAYMENT', 'PENDING_CHECKOUT');
