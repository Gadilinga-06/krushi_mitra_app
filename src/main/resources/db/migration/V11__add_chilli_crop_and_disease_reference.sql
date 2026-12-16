-- ============================================================================
-- Krushi Mitra - Add Chilli Crop & Verified Disease Reference Entries (V11)
-- ============================================================================

INSERT INTO crops (
    tenant_id, name_en, name_kn, name_hi, category, season, duration_days,
    suitable_soil_types, water_requirement, min_temp_celsius, max_temp_celsius,
    description, fertilizer_guidance, irrigation_guidance, guidance_source, active
)
SELECT
    NULL, 'Chilli (Dry & Green)', 'ಮೆಣಸಿನಕಾಯಿ', 'मिर्च', 'Spice / Vegetable', 'Kharif', 150,
    'Black Cotton, Red Loam, Sandy Loam', 'Medium', 20, 35,
    'Major spice and vegetable crop (including Byadgi and Guntur varieties) grown across Karnataka and Andhra Pradesh.',
    'General guidance: Apply FYM before transplanting and balanced NPK with micronutrients based on local soil test.',
    'General guidance: Light frequent drip or furrow irrigation; avoid waterlogging to prevent root rot and wilt.',
    'General Agronomic Reference — confirm exact dosage with local KVK/soil test', TRUE
WHERE NOT EXISTS (
    SELECT 1 FROM crops WHERE tenant_id IS NULL AND LOWER(name_en) LIKE 'chilli%'
);

INSERT INTO disease_catalogue (
    tenant_id, disease_code, crop_id, name_en, name_kn, symptoms, preventive_measures,
    crop_management_guidance, treatment_guidance, safety_precautions, reference_source, active
)
SELECT
    NULL, 'CHILLI_LEAF_CURL',
    (SELECT id FROM crops WHERE tenant_id IS NULL AND LOWER(name_en) LIKE 'chilli%' LIMIT 1),
    'Chilli Leaf Curl (Murda Complex)', 'ಮೆಣಸಿನಕಾಯಿ ಎಲೆ ಸುರುಳಿ ರೋಗ',
    'Upward or downward curling of leaves, puckering, stunted plant growth, and reduced fruit set.',
    'Raise seedlings under insect-proof nylon net, remove early infected plants, and avoid planting near older infected plots.',
    'Monitor regularly for thrips, mites, and whiteflies using yellow/blue sticky traps and maintain balanced nutrition.',
    'Consult an Agricultural Advisor or local KVK for approved vector-management options and safe dosage.',
    'Wear protective gear when spraying; strictly observe pre-harvest intervals.',
    'UAS Dharwad / IIHR Chilli Package of Practices Reference', TRUE
WHERE NOT EXISTS (
    SELECT 1 FROM disease_catalogue WHERE disease_code = 'CHILLI_LEAF_CURL'
);

INSERT INTO disease_catalogue (
    tenant_id, disease_code, crop_id, name_en, name_kn, symptoms, preventive_measures,
    crop_management_guidance, treatment_guidance, safety_precautions, reference_source, active
)
SELECT
    NULL, 'CHILLI_ANTHRACNOSE',
    (SELECT id FROM crops WHERE tenant_id IS NULL AND LOWER(name_en) LIKE 'chilli%' LIMIT 1),
    'Chilli Anthracnose / Die-back', 'ಮೆಣಸಿನಕಾಯಿ ಕೊಳೆ / ಆಂಥ್ರಾಕ್ನೋಸ್ ರೋಗ',
    'Sunken circular water-soaked spots on ripe pods turning black with concentric rings, and twig die-back.',
    'Use disease-free seeds, treat seeds per KVK recommendation, and follow 2-3 year crop rotation.',
    'Collect and destroy infected fruits and twigs; avoid overhead irrigation during humid weather.',
    'Seek Agricultural Advisor verification before applying recommended fungicidal sprays.',
    'Never spray unverified mixtures; observe waiting periods before harvesting dry or green chillies.',
    'ICAR / IIHR Horticultural Disease Management Reference', TRUE
WHERE NOT EXISTS (
    SELECT 1 FROM disease_catalogue WHERE disease_code = 'CHILLI_ANTHRACNOSE'
);
