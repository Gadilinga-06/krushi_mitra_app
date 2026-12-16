-- ============================================================================
-- Krushi Mitra - Phase 6 AI Crop Disease Identification (V7)
-- Never edits V1-V6. Adds disease_catalogue, ai_provider_configs, and extends
-- disease_records for multi-candidate diagnosis, farm/field links, & review.
-- ============================================================================

CREATE TABLE disease_catalogue (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NULL,
    disease_code VARCHAR(80) NOT NULL,
    crop_id BIGINT NULL,
    name_en VARCHAR(180) NOT NULL,
    name_kn VARCHAR(180) NULL,
    symptoms TEXT NOT NULL,
    preventive_measures TEXT NOT NULL,
    crop_management_guidance TEXT NOT NULL,
    treatment_guidance TEXT NOT NULL,
    safety_precautions TEXT NOT NULL,
    reference_source VARCHAR(250) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_disease_catalogue_code UNIQUE (disease_code),
    CONSTRAINT fk_disease_cat_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    CONSTRAINT fk_disease_cat_crop FOREIGN KEY (crop_id) REFERENCES crops(id),
    INDEX idx_disease_cat_active (active, crop_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE ai_provider_configs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NULL,
    provider_code VARCHAR(64) NOT NULL,
    identification_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    confidence_threshold DECIMAL(4, 2) NOT NULL DEFAULT 0.55,
    updated_by_user_id BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_ai_cfg_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
    CONSTRAINT fk_ai_cfg_user FOREIGN KEY (updated_by_user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE disease_records
    ADD COLUMN farm_id BIGINT NULL AFTER crop_id,
    ADD COLUMN field_id BIGINT NULL AFTER farm_id,
    ADD COLUMN detected_crop_name VARCHAR(120) NULL AFTER symptoms_notes,
    ADD COLUMN predicted_condition_kn VARCHAR(180) NULL AFTER predicted_condition,
    ADD COLUMN diagnoses_json TEXT NULL AFTER confidence_score,
    ADD COLUMN healthy_probability DECIMAL(5, 2) NULL AFTER diagnoses_json,
    ADD COLUMN image_quality_status VARCHAR(30) NOT NULL DEFAULT 'OK' AFTER healthy_probability,
    ADD COLUMN ai_model_version VARCHAR(80) NULL AFTER ai_provider,
    ADD COLUMN final_guidance TEXT NULL AFTER advisor_notes,
    ADD COLUMN advisor_review_requested BOOLEAN NOT NULL DEFAULT FALSE AFTER final_guidance,
    ADD COLUMN additional_photo_requested BOOLEAN NOT NULL DEFAULT FALSE AFTER advisor_review_requested,
    ADD COLUMN reviewed_at TIMESTAMP NULL AFTER additional_photo_requested,
    ADD COLUMN assigned_advisor_id BIGINT NULL AFTER reviewed_by_advisor_id,
    ADD CONSTRAINT fk_disease_records_farm FOREIGN KEY (farm_id) REFERENCES farms(id) ON DELETE SET NULL,
    ADD CONSTRAINT fk_disease_records_field FOREIGN KEY (field_id) REFERENCES fields(id) ON DELETE SET NULL,
    ADD CONSTRAINT fk_disease_records_assigned_advisor FOREIGN KEY (assigned_advisor_id) REFERENCES users(id) ON DELETE SET NULL;

CREATE INDEX idx_disease_records_review
    ON disease_records (tenant_id, status, advisor_review_requested);

-- Seed baseline AI config (disabled until authorized provider key is configured)
INSERT INTO ai_provider_configs (tenant_id, provider_code, identification_enabled, confidence_threshold)
VALUES (NULL, 'NONE', FALSE, 0.55);

-- Seed verified agricultural disease reference entries (no invented dosages)
INSERT INTO disease_catalogue (
    tenant_id, disease_code, name_en, name_kn, symptoms, preventive_measures,
    crop_management_guidance, treatment_guidance, safety_precautions, reference_source, active
) VALUES
(
    NULL, 'RICE_BLAST', 'Rice Blast', 'ಭತ್ತದ ಬೆಂಕಿ ರೋಗ',
    'Diamond or spindle-shaped grey-white lesions with brown margins on leaves, nodes, or panicle neck.',
    'Use certified resistant varieties, avoid excess nitrogen fertilizer, and maintain proper spacing.',
    'Keep field bunds weed-free, avoid water stress, and monitor crop weekly during tillering and heading.',
    'Consult your local KVK or Agricultural Officer for region-approved fungicide selection and dosage.',
    'Wear gloves and mask during any field spray; never mix unverified chemicals or spray during high wind.',
    'ICAR / UAS Agricultural Package of Practices Reference', TRUE
),
(
    NULL, 'RAGI_BLAST', 'Finger Millet (Ragi) Blast', 'ರಾಗಿ ಬೆಂಕಿ ರೋಗ',
    'Elliptical spots with greyish centers on leaves, and dark brown discoloration on neck and fingers.',
    'Treat seeds as recommended by KVK before sowing and avoid staggered late sowing in humid weather.',
    'Ensure good drainage, balanced potash nutrition, and remove heavily infected residues after harvest.',
    'Seek verified guidance from an Agricultural Advisor before applying any chemical control.',
    'Follow label waiting periods and keep livestock away from freshly treated plots.',
    'UAS Bengaluru Dryland Millet Reference', TRUE
),
(
    NULL, 'TOMATO_EARLY_BLIGHT', 'Tomato Early Blight', 'ಟೊಮ್ಯಾಟೊ ಆರಂಭಿಕ ಬ್ಲೈಟ್',
    'Dark concentric ring spots (target-board pattern) starting on older lower leaves, causing yellowing.',
    'Practice 2-3 year crop rotation, use disease-free seedlings, and mulch soil to prevent splash.',
    'Prune heavily infected lower leaves cleanly and irrigate at the root zone (drip) rather than overhead.',
    'Request advisor confirmation for approved organic or targeted management options.',
    'Wash hands and tools after pruning diseased plants; observe safe pre-harvest intervals.',
    'IIHR Horticultural Disease Management Reference', TRUE
),
(
    NULL, 'HEALTHY_LEAF', 'Healthy Crop Foliage', 'ಆರೋಗ್ಯಕರ ಬೆಳೆ ಎಲೆ',
    'Uniform green leaf color without necrotic spots, wilting, mosaic mottling, or fungal lesions.',
    'Continue regular field scouting, balanced nutrition, and clean irrigation practices.',
    'Log regular crop inspection activities and monitor weather humidity forecasts.',
    'No disease treatment required based on current observation.',
    'Maintain standard farm hygiene.',
    'General Agronomic Reference', TRUE
);
