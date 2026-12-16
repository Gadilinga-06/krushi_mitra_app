-- ============================================================================
-- Krushi Mitra - Phase 9 Financial Management & Advanced Notification System (V9)
-- Never edits V1-V8. Preserves all existing farmer_expenses and notifications rows.
-- ============================================================================

ALTER TABLE farmer_expenses
    ADD COLUMN field_id BIGINT NULL AFTER farm_id,
    ADD COLUMN quantity DECIMAL(12, 2) NULL AFTER payment_mode,
    ADD COLUMN unit VARCHAR(30) NULL AFTER quantity,
    ADD COLUMN unit_price DECIMAL(12, 2) NULL AFTER unit,
    ADD COLUMN counterparty_name VARCHAR(150) NULL AFTER unit_price,
    ADD COLUMN receipt_storage_key VARCHAR(500) NULL AFTER counterparty_name,
    ADD COLUMN receipt_filename VARCHAR(200) NULL AFTER receipt_storage_key,
    ADD COLUMN receipt_content_type VARCHAR(100) NULL AFTER receipt_filename,
    ADD CONSTRAINT fk_farmer_expenses_field FOREIGN KEY (field_id) REFERENCES fields(id) ON DELETE SET NULL;

CREATE INDEX idx_farmer_expenses_analytics
    ON farmer_expenses (tenant_id, farmer_id, entry_type, category, transaction_date);

ALTER TABLE notifications
    ADD COLUMN category VARCHAR(50) NOT NULL DEFAULT 'GENERAL' AFTER notification_type,
    ADD COLUMN priority VARCHAR(20) NOT NULL DEFAULT 'NORMAL' AFTER category,
    ADD COLUMN delivery_channel VARCHAR(20) NOT NULL DEFAULT 'IN_APP' AFTER priority,
    ADD COLUMN delivery_status VARCHAR(30) NOT NULL DEFAULT 'DELIVERED' AFTER delivery_channel;

CREATE INDEX idx_notifications_cat_read
    ON notifications (tenant_id, user_id, category, is_read, created_at);

CREATE TABLE notification_preferences (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    weather_alerts_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    market_alerts_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    crop_reminders_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    scheme_alerts_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    advisor_alerts_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    financial_alerts_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    email_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    sms_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    preferred_language VARCHAR(16) NOT NULL DEFAULT 'kn',
    quiet_hours_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    quiet_start_hour INT NOT NULL DEFAULT 22,
    quiet_end_hour INT NOT NULL DEFAULT 6,
    frequency_mode VARCHAR(20) NOT NULL DEFAULT 'IMMEDIATE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_notif_pref_user UNIQUE (tenant_id, user_id),
    CONSTRAINT fk_notif_pref_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    CONSTRAINT fk_notif_pref_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE market_price_alerts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    farmer_id BIGINT NOT NULL,
    commodity_name VARCHAR(120) NOT NULL,
    market_location_id BIGINT NULL,
    market_name_label VARCHAR(150) NULL,
    condition_type VARCHAR(30) NOT NULL DEFAULT 'ABOVE',
    target_price DECIMAL(12, 2) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    last_triggered_at TIMESTAMP NULL,
    last_triggered_price DECIMAL(12, 2) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_mpa_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    CONSTRAINT fk_mpa_farmer FOREIGN KEY (farmer_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_mpa_market FOREIGN KEY (market_location_id) REFERENCES market_locations(id) ON DELETE SET NULL,
    INDEX idx_mpa_active_farmer (tenant_id, farmer_id, active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE notification_delivery_attempts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    notification_id BIGINT NOT NULL,
    channel VARCHAR(20) NOT NULL,
    recipient VARCHAR(180) NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    attempt_count INT NOT NULL DEFAULT 0,
    max_attempts INT NOT NULL DEFAULT 3,
    next_retry_at TIMESTAMP NULL,
    last_error VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_nda_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    CONSTRAINT fk_nda_notif FOREIGN KEY (notification_id) REFERENCES notifications(id) ON DELETE CASCADE,
    INDEX idx_nda_retry (status, next_retry_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
