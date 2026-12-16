-- ============================================================================
-- Krushi Mitra - Phase 3 Dashboard Enhancements (Flyway V4)
-- Adds advisor consultation availability, advisor articles, and announcements.
-- ============================================================================

ALTER TABLE advisor_profiles
    ADD COLUMN available_for_consultation BOOLEAN NOT NULL DEFAULT TRUE AFTER approval_status,
    ADD COLUMN availability_note VARCHAR(255) NULL AFTER available_for_consultation;

CREATE TABLE advisor_articles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    advisor_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    category VARCHAR(80) NOT NULL,
    language_code VARCHAR(16) NOT NULL DEFAULT 'kn',
    summary VARCHAR(500),
    content TEXT NOT NULL,
    published BOOLEAN NOT NULL DEFAULT TRUE,
    published_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_advisor_articles_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    CONSTRAINT fk_advisor_articles_advisor FOREIGN KEY (advisor_id) REFERENCES users(id),
    INDEX idx_advisor_articles_tenant_pub (tenant_id, published, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE agricultural_announcements (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NULL,
    created_by_user_id BIGINT NOT NULL,
    title_en VARCHAR(200) NOT NULL,
    title_kn VARCHAR(200) NULL,
    body_en TEXT NOT NULL,
    body_kn TEXT NULL,
    priority VARCHAR(30) NOT NULL DEFAULT 'NORMAL',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    published_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at DATE NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_announcements_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    CONSTRAINT fk_announcements_creator FOREIGN KEY (created_by_user_id) REFERENCES users(id),
    INDEX idx_announcements_active (active, published_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
