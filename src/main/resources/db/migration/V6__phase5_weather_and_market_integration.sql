-- ============================================================================
-- Krushi Mitra - Phase 5 Weather & Live APMC Market Price Integration (V6)
-- Extends weather_records and market_prices with freshness, deduplication,
-- observation/forecast distinction, and unit normalization.
-- ============================================================================

ALTER TABLE weather_records
    ADD COLUMN record_type VARCHAR(20) NOT NULL DEFAULT 'OBSERVATION' AFTER forecast_date,
    ADD COLUMN wind_direction VARCHAR(30) NULL AFTER wind_speed_kmh,
    ADD COLUMN warning_level VARCHAR(30) NULL AFTER is_alert,
    ADD COLUMN retrieved_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP AFTER source_provider,
    ADD COLUMN source_identifier VARCHAR(120) NULL AFTER retrieved_at,
    ADD COLUMN freshness_status VARCHAR(20) NOT NULL DEFAULT 'FRESH' AFTER source_identifier;

-- Prevent duplicate weather rows for the same provider/location/type/date
ALTER TABLE weather_records
    ADD CONSTRAINT uk_weather_dedup UNIQUE (source_provider, location_key, record_type, forecast_date);

CREATE INDEX idx_weather_freshness ON weather_records (state, district, record_type, forecast_date);

ALTER TABLE market_prices
    ADD COLUMN original_unit VARCHAR(30) NOT NULL DEFAULT 'Quintal' AFTER arrival_unit,
    ADD COLUMN normalized_unit VARCHAR(30) NOT NULL DEFAULT 'Quintal' AFTER original_unit,
    ADD COLUMN retrieved_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP AFTER source_updated_at,
    ADD COLUMN freshness_status VARCHAR(20) NOT NULL DEFAULT 'FRESH' AFTER retrieved_at,
    ADD COLUMN source_record_key VARCHAR(255) NULL AFTER freshness_status;

ALTER TABLE market_prices
    ADD CONSTRAINT uk_market_prices_source_key UNIQUE (source_record_key);

CREATE INDEX idx_market_prices_freshness ON market_prices (price_date, freshness_status);
