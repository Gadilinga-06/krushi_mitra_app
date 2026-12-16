-- ============================================================================
-- Krushi Mitra - Initial Multi-Tenant MySQL Schema (Flyway V1)
-- Charset: utf8mb4 for Kannada, Hindi, Telugu, Tamil & English support
-- ============================================================================

-- 1. TENANTS
CREATE TABLE tenants (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(150) NOT NULL,
    organization_type VARCHAR(50) NOT NULL DEFAULT 'PLATFORM',
    contact_email VARCHAR(150),
    contact_phone VARCHAR(20),
    state VARCHAR(80),
    district VARCHAR(80),
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    settings_json JSON NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_tenants_code UNIQUE (code),
    INDEX idx_tenants_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. SUBSCRIPTION PLANS
CREATE TABLE subscription_plans (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(500),
    monthly_price DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    annual_price DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    max_farmers INT NOT NULL DEFAULT 100,
    max_advisors INT NOT NULL DEFAULT 10,
    max_farms_per_farmer INT NOT NULL DEFAULT 5,
    max_ai_scans_per_month INT NOT NULL DEFAULT 20,
    voice_assistant_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_subscription_plans_code UNIQUE (code),
    INDEX idx_subscription_plans_active (active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. SUBSCRIPTIONS
CREATE TABLE subscriptions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    plan_id BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    billing_cycle VARCHAR(20) NOT NULL DEFAULT 'MONTHLY',
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    auto_renew BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_subscriptions_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    CONSTRAINT fk_subscriptions_plan FOREIGN KEY (plan_id) REFERENCES subscription_plans(id),
    INDEX idx_subscriptions_tenant_status (tenant_id, status),
    INDEX idx_subscriptions_end_date (end_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. ROLES
CREATE TABLE roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    description VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_roles_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. USERS
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(150) NULL,
    mobile_number VARCHAR(20) NULL,
    password_hash VARCHAR(255) NULL,
    preferred_language VARCHAR(16) NOT NULL DEFAULT 'kn',
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    mobile_verified BOOLEAN NOT NULL DEFAULT FALSE,
    failed_login_attempts INT NOT NULL DEFAULT 0,
    locked_until TIMESTAMP NULL,
    last_login_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_users_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT uk_users_mobile UNIQUE (mobile_number),
    INDEX idx_users_tenant_status (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. USER ROLES
CREATE TABLE user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. OTP VERIFICATIONS (for secure Farmer OTP & verification flows)
CREATE TABLE otp_verifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    mobile_number VARCHAR(20) NOT NULL,
    otp_hash VARCHAR(255) NOT NULL,
    purpose VARCHAR(40) NOT NULL DEFAULT 'LOGIN',
    expires_at TIMESTAMP NOT NULL,
    attempt_count INT NOT NULL DEFAULT 0,
    verified BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_otp_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    INDEX idx_otp_mobile_purpose (mobile_number, purpose, verified),
    INDEX idx_otp_expires_at (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. FARMER PROFILES
CREATE TABLE farmer_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    village VARCHAR(120),
    taluk VARCHAR(120),
    district VARCHAR(120),
    state VARCHAR(80) NOT NULL DEFAULT 'Karnataka',
    pincode VARCHAR(12),
    total_land_acres DECIMAL(10, 2) DEFAULT 0.00,
    farming_experience_years INT DEFAULT 0,
    primary_soil_type VARCHAR(80),
    irrigation_access BOOLEAN NOT NULL DEFAULT FALSE,
    kyc_verified BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_farmer_profiles_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    CONSTRAINT fk_farmer_profiles_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT uk_farmer_profiles_user UNIQUE (user_id),
    INDEX idx_farmer_profiles_location (tenant_id, state, district)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. ADVISOR PROFILES
CREATE TABLE advisor_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    qualification VARCHAR(150) NOT NULL,
    specialization VARCHAR(150) NOT NULL,
    experience_years INT NOT NULL DEFAULT 0,
    registration_number VARCHAR(80),
    district VARCHAR(120),
    state VARCHAR(80) NOT NULL DEFAULT 'Karnataka',
    languages_spoken VARCHAR(200) DEFAULT 'Kannada,English',
    bio TEXT,
    approval_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    approved_by_user_id BIGINT NULL,
    approved_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_advisor_profiles_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    CONSTRAINT fk_advisor_profiles_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_advisor_profiles_approver FOREIGN KEY (approved_by_user_id) REFERENCES users(id),
    CONSTRAINT uk_advisor_profiles_user UNIQUE (user_id),
    INDEX idx_advisor_profiles_approval (tenant_id, approval_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. FARMS
CREATE TABLE farms (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    farmer_id BIGINT NOT NULL,
    name VARCHAR(150) NOT NULL,
    village VARCHAR(120),
    taluk VARCHAR(120),
    district VARCHAR(120) NOT NULL,
    state VARCHAR(80) NOT NULL DEFAULT 'Karnataka',
    latitude DECIMAL(10, 7) NULL,
    longitude DECIMAL(10, 7) NULL,
    total_area_acres DECIMAL(10, 2) NOT NULL,
    ownership_type VARCHAR(40) DEFAULT 'OWNED',
    water_source VARCHAR(80),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_farms_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    CONSTRAINT fk_farms_farmer FOREIGN KEY (farmer_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_farms_tenant_farmer (tenant_id, farmer_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 11. FIELDS
CREATE TABLE fields (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    farm_id BIGINT NOT NULL,
    name VARCHAR(120) NOT NULL,
    area_acres DECIMAL(10, 2) NOT NULL,
    soil_type VARCHAR(80) NOT NULL,
    soil_ph DECIMAL(4, 2) NULL,
    irrigation_type VARCHAR(80),
    survey_number VARCHAR(80),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_fields_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    CONSTRAINT fk_fields_farm FOREIGN KEY (farm_id) REFERENCES farms(id) ON DELETE CASCADE,
    INDEX idx_fields_tenant_farm (tenant_id, farm_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 12. CROPS (Global catalog + optional tenant custom crops)
CREATE TABLE crops (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NULL,
    name_en VARCHAR(120) NOT NULL,
    name_kn VARCHAR(120) NULL,
    name_hi VARCHAR(120) NULL,
    category VARCHAR(80) NOT NULL,
    season VARCHAR(50) NOT NULL,
    duration_days INT NOT NULL,
    suitable_soil_types VARCHAR(255),
    water_requirement VARCHAR(60),
    fertilizer_guidance TEXT,
    irrigation_guidance TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_crops_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    INDEX idx_crops_category_season (category, season, active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 13. CROP CYCLES
CREATE TABLE crop_cycles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    farmer_id BIGINT NOT NULL,
    field_id BIGINT NOT NULL,
    crop_id BIGINT NOT NULL,
    season VARCHAR(50) NOT NULL,
    sowing_date DATE NOT NULL,
    expected_harvest_date DATE NULL,
    actual_harvest_date DATE NULL,
    seed_variety VARCHAR(120),
    expected_yield_quintals DECIMAL(10, 2) NULL,
    actual_yield_quintals DECIMAL(10, 2) NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'PLANNED',
    notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_crop_cycles_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    CONSTRAINT fk_crop_cycles_farmer FOREIGN KEY (farmer_id) REFERENCES users(id),
    CONSTRAINT fk_crop_cycles_field FOREIGN KEY (field_id) REFERENCES fields(id) ON DELETE CASCADE,
    CONSTRAINT fk_crop_cycles_crop FOREIGN KEY (crop_id) REFERENCES crops(id),
    INDEX idx_crop_cycles_tenant_farmer (tenant_id, farmer_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 14. CROP ACTIVITIES
CREATE TABLE crop_activities (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    crop_cycle_id BIGINT NOT NULL,
    activity_type VARCHAR(60) NOT NULL,
    title VARCHAR(150) NOT NULL,
    description TEXT,
    scheduled_date DATE NOT NULL,
    completed_date DATE NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_crop_activities_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    CONSTRAINT fk_crop_activities_cycle FOREIGN KEY (crop_cycle_id) REFERENCES crop_cycles(id) ON DELETE CASCADE,
    INDEX idx_crop_activities_schedule (tenant_id, scheduled_date, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 15. WEATHER RECORDS
CREATE TABLE weather_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    location_key VARCHAR(120) NOT NULL,
    district VARCHAR(120),
    state VARCHAR(80),
    latitude DECIMAL(10, 7) NOT NULL,
    longitude DECIMAL(10, 7) NOT NULL,
    recorded_at TIMESTAMP NOT NULL,
    forecast_date DATE NULL,
    temperature_celsius DECIMAL(5, 2),
    min_temp_celsius DECIMAL(5, 2),
    max_temp_celsius DECIMAL(5, 2),
    humidity_percent INT,
    rainfall_mm DECIMAL(7, 2) DEFAULT 0.00,
    wind_speed_kmh DECIMAL(6, 2),
    weather_condition VARCHAR(100),
    advisory_message TEXT,
    source_provider VARCHAR(80) NOT NULL,
    is_alert BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_weather_location_time (location_key, recorded_at),
    INDEX idx_weather_district_date (state, district, forecast_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 16. MARKET LOCATIONS (APMC / Mandis across India)
CREATE TABLE market_locations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    state VARCHAR(80) NOT NULL,
    district VARCHAR(100) NOT NULL,
    market_name VARCHAR(150) NOT NULL,
    market_code VARCHAR(80) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_market_locations_unique UNIQUE (state, district, market_name),
    INDEX idx_market_locations_state_district (state, district)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 17. COMMODITIES
CREATE TABLE commodities (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name_en VARCHAR(120) NOT NULL,
    name_kn VARCHAR(120) NULL,
    category VARCHAR(80) NOT NULL,
    unit VARCHAR(30) NOT NULL DEFAULT 'Quintal',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_commodities_name UNIQUE (name_en)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 18. MARKET PRICES (Synced from authorized government/APMC data sources)
CREATE TABLE market_prices (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    market_location_id BIGINT NOT NULL,
    commodity_id BIGINT NOT NULL,
    variety VARCHAR(100) NULL,
    grade VARCHAR(50) NULL,
    price_date DATE NOT NULL,
    min_price DECIMAL(12, 2) NOT NULL,
    max_price DECIMAL(12, 2) NOT NULL,
    modal_price DECIMAL(12, 2) NOT NULL,
    arrival_quantity DECIMAL(12, 2) NULL,
    arrival_unit VARCHAR(30) DEFAULT 'Quintal',
    data_source VARCHAR(120) NOT NULL,
    source_updated_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_market_prices_location FOREIGN KEY (market_location_id) REFERENCES market_locations(id),
    CONSTRAINT fk_market_prices_commodity FOREIGN KEY (commodity_id) REFERENCES commodities(id),
    INDEX idx_market_prices_lookup (market_location_id, commodity_id, price_date),
    INDEX idx_market_prices_date (price_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 19. DISEASE RECORDS
CREATE TABLE disease_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    farmer_id BIGINT NOT NULL,
    crop_id BIGINT NULL,
    image_path VARCHAR(500) NOT NULL,
    symptoms_notes TEXT,
    predicted_condition VARCHAR(180),
    confidence_score DECIMAL(5, 2) NULL,
    possible_causes TEXT,
    preventive_measures TEXT,
    expert_consultation_recommended BOOLEAN NOT NULL DEFAULT TRUE,
    disclaimer_text VARCHAR(500) NOT NULL,
    ai_provider VARCHAR(80),
    reviewed_by_advisor_id BIGINT NULL,
    advisor_notes TEXT,
    status VARCHAR(40) NOT NULL DEFAULT 'ANALYZED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_disease_records_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    CONSTRAINT fk_disease_records_farmer FOREIGN KEY (farmer_id) REFERENCES users(id),
    CONSTRAINT fk_disease_records_crop FOREIGN KEY (crop_id) REFERENCES crops(id),
    CONSTRAINT fk_disease_records_advisor FOREIGN KEY (reviewed_by_advisor_id) REFERENCES users(id),
    INDEX idx_disease_records_tenant_farmer (tenant_id, farmer_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 20. GOVERNMENT SCHEMES
CREATE TABLE government_schemes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NULL,
    title_en VARCHAR(200) NOT NULL,
    title_kn VARCHAR(200) NULL,
    level VARCHAR(30) NOT NULL DEFAULT 'CENTRAL',
    state_name VARCHAR(80) NULL,
    category VARCHAR(80) NOT NULL,
    summary TEXT NOT NULL,
    eligibility TEXT NOT NULL,
    required_documents TEXT NOT NULL,
    application_process TEXT NOT NULL,
    official_url VARCHAR(500) NOT NULL,
    announcement_date DATE NULL,
    deadline_date DATE NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_gov_schemes_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    INDEX idx_gov_schemes_level_state (level, state_name, active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 21. FARMER EXPENSES (Expenses & Harvest Income for P&L)
CREATE TABLE farmer_expenses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    farmer_id BIGINT NOT NULL,
    farm_id BIGINT NULL,
    crop_cycle_id BIGINT NULL,
    entry_type VARCHAR(20) NOT NULL DEFAULT 'EXPENSE',
    category VARCHAR(50) NOT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    transaction_date DATE NOT NULL,
    description VARCHAR(500),
    payment_mode VARCHAR(40) DEFAULT 'CASH',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_farmer_expenses_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    CONSTRAINT fk_farmer_expenses_farmer FOREIGN KEY (farmer_id) REFERENCES users(id),
    CONSTRAINT fk_farmer_expenses_farm FOREIGN KEY (farm_id) REFERENCES farms(id) ON DELETE SET NULL,
    CONSTRAINT fk_farmer_expenses_cycle FOREIGN KEY (crop_cycle_id) REFERENCES crop_cycles(id) ON DELETE SET NULL,
    INDEX idx_farmer_expenses_lookup (tenant_id, farmer_id, transaction_date),
    INDEX idx_farmer_expenses_type_cat (entry_type, category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 22. LABOUR RECORDS
CREATE TABLE labour_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    farmer_id BIGINT NOT NULL,
    farm_id BIGINT NULL,
    worker_name VARCHAR(150) NOT NULL,
    worker_phone VARCHAR(20),
    work_type VARCHAR(100) NOT NULL,
    work_date DATE NOT NULL,
    hours_worked DECIMAL(5, 2) DEFAULT 8.00,
    wage_amount DECIMAL(10, 2) NOT NULL,
    payment_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    paid_date DATE NULL,
    notes VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_labour_records_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    CONSTRAINT fk_labour_records_farmer FOREIGN KEY (farmer_id) REFERENCES users(id),
    CONSTRAINT fk_labour_records_farm FOREIGN KEY (farm_id) REFERENCES farms(id) ON DELETE SET NULL,
    INDEX idx_labour_records_farmer_date (tenant_id, farmer_id, work_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 23. INVENTORY
CREATE TABLE inventory (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    farmer_id BIGINT NOT NULL,
    farm_id BIGINT NULL,
    item_name VARCHAR(150) NOT NULL,
    category VARCHAR(40) NOT NULL,
    quantity DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    unit VARCHAR(30) NOT NULL,
    reorder_threshold DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    unit_cost DECIMAL(10, 2) NULL,
    expiry_date DATE NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_inventory_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    CONSTRAINT fk_inventory_farmer FOREIGN KEY (farmer_id) REFERENCES users(id),
    CONSTRAINT fk_inventory_farm FOREIGN KEY (farm_id) REFERENCES farms(id) ON DELETE SET NULL,
    INDEX idx_inventory_farmer_cat (tenant_id, farmer_id, category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 24. EQUIPMENT
CREATE TABLE equipment (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    farmer_id BIGINT NOT NULL,
    farm_id BIGINT NULL,
    name VARCHAR(150) NOT NULL,
    equipment_type VARCHAR(80) NOT NULL,
    purchase_date DATE NULL,
    last_maintenance_date DATE NULL,
    next_maintenance_date DATE NULL,
    condition_status VARCHAR(40) NOT NULL DEFAULT 'GOOD',
    maintenance_notes VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_equipment_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    CONSTRAINT fk_equipment_farmer FOREIGN KEY (farmer_id) REFERENCES users(id),
    CONSTRAINT fk_equipment_farm FOREIGN KEY (farm_id) REFERENCES farms(id) ON DELETE SET NULL,
    INDEX idx_equipment_farmer_maint (tenant_id, farmer_id, next_maintenance_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 25. NOTIFICATIONS
CREATE TABLE notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    notification_type VARCHAR(50) NOT NULL,
    title VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    action_url VARCHAR(300),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_notifications_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_notifications_user_read (tenant_id, user_id, is_read, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 26. ADVISOR QUERIES
CREATE TABLE advisor_queries (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    farmer_id BIGINT NOT NULL,
    advisor_id BIGINT NULL,
    crop_id BIGINT NULL,
    subject VARCHAR(200) NOT NULL,
    question TEXT NOT NULL,
    attachment_path VARCHAR(500) NULL,
    response TEXT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    responded_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_advisor_queries_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    CONSTRAINT fk_advisor_queries_farmer FOREIGN KEY (farmer_id) REFERENCES users(id),
    CONSTRAINT fk_advisor_queries_advisor FOREIGN KEY (advisor_id) REFERENCES users(id),
    CONSTRAINT fk_advisor_queries_crop FOREIGN KEY (crop_id) REFERENCES crops(id),
    INDEX idx_advisor_queries_status (tenant_id, status, advisor_id),
    INDEX idx_advisor_queries_farmer (tenant_id, farmer_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 27. AUDIT LOGS
CREATE TABLE audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NULL,
    actor_user_id BIGINT NULL,
    actor_role VARCHAR(50),
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(80),
    entity_id VARCHAR(80),
    ip_address VARCHAR(64),
    details TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_audit_logs_tenant_created (tenant_id, created_at),
    INDEX idx_audit_logs_actor (actor_user_id, action)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
