-- ============================================================================
-- Krushi Mitra - Phase 4 Farm & Crop Management Enhancements (Flyway V5)
-- Never modifies V1-V4; extends existing tables and seeds crop catalogue.
-- ============================================================================

ALTER TABLE farms
    ADD COLUMN address_line VARCHAR(255) NULL AFTER name,
    ADD COLUMN pincode VARCHAR(12) NULL AFTER state,
    ADD COLUMN area_unit VARCHAR(20) NOT NULL DEFAULT 'ACRE' AFTER total_area_acres,
    ADD COLUMN soil_type VARCHAR(80) NULL AFTER area_unit,
    ADD COLUMN archived BOOLEAN NOT NULL DEFAULT FALSE AFTER water_source;

CREATE INDEX idx_farms_farmer_archived ON farms (tenant_id, farmer_id, archived);

ALTER TABLE fields
    ADD COLUMN area_unit VARCHAR(20) NOT NULL DEFAULT 'ACRE' AFTER area_acres,
    ADD COLUMN water_availability VARCHAR(60) NULL AFTER irrigation_type,
    ADD COLUMN notes TEXT NULL AFTER survey_number,
    ADD COLUMN archived BOOLEAN NOT NULL DEFAULT FALSE AFTER notes;

CREATE INDEX idx_fields_farm_archived ON fields (tenant_id, farm_id, archived);

ALTER TABLE crops
    ADD COLUMN min_temp_celsius INT NULL AFTER water_requirement,
    ADD COLUMN max_temp_celsius INT NULL AFTER min_temp_celsius,
    ADD COLUMN description TEXT NULL AFTER max_temp_celsius,
    ADD COLUMN guidance_source VARCHAR(200) NOT NULL DEFAULT 'General Agronomic Reference' AFTER irrigation_guidance;

ALTER TABLE crop_cycles
    ADD COLUMN seed_quantity DECIMAL(10, 2) NULL AFTER seed_variety,
    ADD COLUMN seed_unit VARCHAR(30) NOT NULL DEFAULT 'KG' AFTER seed_quantity,
    ADD COLUMN yield_unit VARCHAR(30) NOT NULL DEFAULT 'QUINTAL' AFTER actual_yield_quintals;

ALTER TABLE crop_activities
    ADD COLUMN quantity DECIMAL(10, 2) NULL AFTER description,
    ADD COLUMN quantity_unit VARCHAR(30) NULL AFTER quantity,
    ADD COLUMN cost DECIMAL(12, 2) NULL AFTER quantity_unit,
    ADD COLUMN notes TEXT NULL AFTER cost,
    ADD COLUMN reminder_enabled BOOLEAN NOT NULL DEFAULT TRUE AFTER status,
    ADD COLUMN reminder_sent BOOLEAN NOT NULL DEFAULT FALSE AFTER reminder_enabled;

CREATE INDEX idx_crop_activities_reminder
    ON crop_activities (status, reminder_enabled, reminder_sent, scheduled_date);

-- Seed baseline Indian / Karnataka crop catalogue (general reference guidance)
INSERT INTO crops (
    tenant_id, name_en, name_kn, name_hi, category, season, duration_days,
    suitable_soil_types, water_requirement, min_temp_celsius, max_temp_celsius,
    description, fertilizer_guidance, irrigation_guidance, guidance_source, active
) VALUES
(
    NULL, 'Ragi (Finger Millet)', 'ರಾಗಿ', 'रागी', 'Millet', 'Kharif', 115,
    'Red Loam, Sandy Loam', 'Low to Medium', 20, 34,
    'Hardy dryland millet widely grown across southern Karnataka.',
    'General guidance: Apply FYM/compost before sowing and balanced NPK based on local soil test.',
    'General guidance: Rainfed; provide protective irrigation during tillering and grain filling if dry.',
    'General Agronomic Reference — confirm exact dosage with local KVK/soil test', TRUE
),
(
    NULL, 'Paddy (Rice)', 'ಭತ್ತ', 'धान', 'Cereal', 'Kharif', 130,
    'Clay Loam, Alluvial', 'High', 22, 36,
    'Staple wetland cereal suitable for irrigated commands and coastal/malnad belts.',
    'General guidance: Split nitrogen application across basal, active tillering, and panicle initiation.',
    'General guidance: Maintain shallow standing water during vegetative growth and drain before harvest.',
    'General Agronomic Reference — confirm exact dosage with local KVK/soil test', TRUE
),
(
    NULL, 'Maize (Corn)', 'ಮೆಕ್ಕೆ ಜೋಳ', 'मक्का', 'Cereal', 'Kharif', 105,
    'Red Loam, Black Cotton, Deep Loam', 'Medium', 18, 35,
    'Versatile cereal crop grown in Kharif and Rabi seasons.',
    'General guidance: Apply basal phosphorus and potassium with split nitrogen top-dressing.',
    'General guidance: Critical irrigation stages are knee-high, tasseling, and cob-filling.',
    'General Agronomic Reference — confirm exact dosage with local KVK/soil test', TRUE
),
(
    NULL, 'Tur (Pigeon Pea / Red Gram)', 'ತೊಗರಿ', 'अरहर / तूर', 'Pulse', 'Kharif', 165,
    'Black Cotton, Red Loam', 'Low', 20, 35,
    'Major pulse crop of northern Karnataka suitable for rainfed and intercropping systems.',
    'General guidance: Seed treatment with Rhizobium and basal phosphorus support nodulation.',
    'General guidance: Avoid waterlogging; light irrigation at flowering/podding helps in dry spells.',
    'General Agronomic Reference — confirm exact dosage with local KVK/soil test', TRUE
),
(
    NULL, 'Groundnut', 'ಶೇಂಗಾ / ನೆಲಗಡಲೆ', 'मूंगफली', 'Oilseed', 'Kharif', 110,
    'Sandy Loam, Red Loam', 'Medium', 22, 34,
    'Oilseed legume thriving in well-drained friable soils.',
    'General guidance: Gypsum application at pegging stage supports pod filling; verify with soil test.',
    'General guidance: Ensure moisture at flowering, peg penetration, and pod development.',
    'General Agronomic Reference — confirm exact dosage with local KVK/soil test', TRUE
),
(
    NULL, 'Tomato', 'ಟೊಮ್ಯಾಟೊ', 'टमाटर', 'Vegetable', 'Rabi', 95,
    'Red Loam, Sandy Loam', 'Medium', 18, 32,
    'Short-duration horticultural crop suited to drip irrigation and staking.',
    'General guidance: Balanced NPK with micronutrients (Calcium/Boron) reduces blossom-end rot.',
    'General guidance: Regular light drip irrigation; avoid sudden moisture fluctuations.',
    'General Agronomic Reference — confirm exact dosage with local KVK/soil test', TRUE
),
(
    NULL, 'Sugarcane', 'ಕಬ್ಬು', 'गन्ना', 'Cash Crop', 'Annual', 360,
    'Deep Loam, Black Cotton', 'High', 20, 38,
    'Long-duration commercial crop requiring assured irrigation and organic matter.',
    'General guidance: Green manuring, trash mulching, and split NPK per regional university package.',
    'General guidance: Drip fertigation improves water efficiency during formative and grand growth phases.',
    'General Agronomic Reference — confirm exact dosage with local KVK/soil test', TRUE
),
(
    NULL, 'Jowar (Sorghum)', 'ಜೋಳ', 'ज्वार', 'Millet', 'Rabi', 115,
    'Black Cotton, Medium Loam', 'Low', 18, 35,
    'Drought-tolerant millet widely grown in Rabi across northern Karnataka.',
    'General guidance: Basal organic compost and modest nitrogen boost grain and fodder yield.',
    'General guidance: Mostly residual moisture; one protective irrigation at grain filling if available.',
    'General Agronomic Reference — confirm exact dosage with local KVK/soil test', TRUE
);
