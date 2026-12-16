-- ============================================================================
-- Krushi Mitra - Core Reference Seed Data (Flyway V2)
-- Seeds default platform tenant, subscription plans, and RBAC roles.
-- Note: No hardcoded user passwords or fake market prices are seeded here.
-- ============================================================================

INSERT INTO tenants (code, name, organization_type, state, status)
VALUES ('DEFAULT_PLATFORM', 'Krushi Mitra Public Platform', 'PLATFORM', 'Karnataka', 'ACTIVE');

INSERT INTO subscription_plans (
    code, name, description, monthly_price, annual_price,
    max_farmers, max_advisors, max_farms_per_farmer, max_ai_scans_per_month,
    voice_assistant_enabled, active
) VALUES
(
    'FREE_FARMER', 'Individual Farmer Free Plan',
    'Core weather, market prices, government schemes, and basic farm tracking for individual farmers.',
    0.00, 0.00, 100000, 500, 5, 10, TRUE, TRUE
),
(
    'FPO_STANDARD', 'FPO / Cooperative Standard Plan',
    'Multi-farmer cooperative management, advisor consultations, inventory, and financial reports.',
    1999.00, 19990.00, 1000, 25, 15, 50, TRUE, TRUE
),
(
    'ENTERPRISE_AGRI', 'Agri Enterprise Plan',
    'Full-scale multi-advisor agri organization deployment with higher AI scan limits and priority support.',
    7999.00, 79990.00, 25000, 250, 50, 500, TRUE, TRUE
);

INSERT INTO subscriptions (tenant_id, plan_id, status, billing_cycle, start_date, end_date, auto_renew)
SELECT t.id, p.id, 'ACTIVE', 'ANNUAL', CURRENT_DATE, DATE_ADD(CURRENT_DATE, INTERVAL 10 YEAR), TRUE
FROM tenants t
JOIN subscription_plans p ON p.code = 'FREE_FARMER'
WHERE t.code = 'DEFAULT_PLATFORM';

INSERT INTO roles (name, description) VALUES
('ROLE_ADMIN', 'Platform Administrator with full tenant, user, catalog, and system management access'),
('ROLE_FARMER', 'Primary Farmer user accessing farm, crop, weather, market, scheme, disease, and finance tools'),
('ROLE_ADVISOR', 'Agricultural Advisor / Expert responding to farmer queries and publishing guidance');
