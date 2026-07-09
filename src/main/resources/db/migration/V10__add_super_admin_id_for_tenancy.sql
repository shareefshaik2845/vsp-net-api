-- ============================================================================
-- V10: Add super_admin_id for multi-tenant data isolation
--
-- Each super admin owns their own tenant. Child users (ADMIN, STAFF,
-- ACCOUNTANT, CUSTOMER) are linked to a super admin via super_admin_id.
-- Properties also belong to a super admin.
--
-- For SUPER_ADMIN users: super_admin_id IS NULL (they ARE the tenant,
-- identified by their own id).
-- For all other roles: super_admin_id references the creating super admin.
-- ============================================================================

-- ============================================================================
-- 1. ADD COLUMNS
-- ============================================================================
ALTER TABLE users
    ADD COLUMN super_admin_id BIGINT REFERENCES users(id);

ALTER TABLE properties
    ADD COLUMN super_admin_id BIGINT REFERENCES users(id);

-- System-level resources that each super admin manages independently
ALTER TABLE coupons
    ADD COLUMN super_admin_id BIGINT REFERENCES users(id);

ALTER TABLE ota_configs
    ADD COLUMN super_admin_id BIGINT REFERENCES users(id);

ALTER TABLE role_definitions
    ADD COLUMN super_admin_id BIGINT REFERENCES users(id);

ALTER TABLE app_settings
    ADD COLUMN super_admin_id BIGINT REFERENCES users(id);

-- ============================================================================
-- 2. BACKFILL EXISTING SEED DATA
--    All existing demo data belongs to the original super admin
--    (superadmin@vspnest.com).
-- ============================================================================
UPDATE users
SET super_admin_id = (SELECT id FROM users WHERE email = 'superadmin@vspnest.com')
WHERE role != 'SUPER_ADMIN';

UPDATE properties
SET super_admin_id = (SELECT id FROM users WHERE email = 'superadmin@vspnest.com');

UPDATE coupons
SET super_admin_id = (SELECT id FROM users WHERE email = 'superadmin@vspnest.com');

UPDATE ota_configs
SET super_admin_id = (SELECT id FROM users WHERE email = 'superadmin@vspnest.com');

UPDATE role_definitions
SET super_admin_id = (SELECT id FROM users WHERE email = 'superadmin@vspnest.com');

UPDATE app_settings
SET super_admin_id = (SELECT id FROM users WHERE email = 'superadmin@vspnest.com');

-- ============================================================================
-- 3. UPDATE UNIQUE CONSTRAINTS FOR TENANT ISOLATION
-- ============================================================================
-- Coupon code is unique per tenant instead of globally
ALTER TABLE coupons DROP CONSTRAINT IF EXISTS coupons_code_key;
ALTER TABLE coupons ADD CONSTRAINT uk_coupon_code_tenant UNIQUE (code, super_admin_id);

-- OTA platform is unique per tenant instead of globally
ALTER TABLE ota_configs DROP CONSTRAINT IF EXISTS ota_configs_platform_key;
ALTER TABLE ota_configs ADD CONSTRAINT uk_ota_platform_tenant UNIQUE (platform, super_admin_id);
