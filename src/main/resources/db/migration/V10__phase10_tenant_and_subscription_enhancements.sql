-- ============================================================================
-- Krushi Mitra - Phase 10 SaaS Subscription & Tenant Management (V10)
-- Adds subscription expiry reminder tracking and lifecycle query index.
-- ============================================================================

ALTER TABLE subscriptions
    ADD COLUMN expiry_reminder_sent_at TIMESTAMP NULL AFTER auto_renew;

CREATE INDEX idx_subscriptions_status_end_date
    ON subscriptions (status, end_date);
