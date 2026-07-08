-- ============================================================================
-- V3: Fix role_definition IDs to match User.Role enum names.
-- V2 mistakenly used "ROLE-CUSTOMER" etc., but AuthService.loadPermissions()
-- looks up by user.getRole().name() which returns "CUSTOMER" (no prefix).
--
-- Safe to run on both fresh and existing databases. REPLACE is a no-op
-- when the prefix is already absent.
-- ============================================================================

ALTER TABLE role_permissions DROP CONSTRAINT IF EXISTS role_permissions_role_id_fkey;

UPDATE role_permissions SET role_id = REPLACE(role_id, 'ROLE-', '');
UPDATE role_definitions SET id = REPLACE(id, 'ROLE-', '');

ALTER TABLE role_permissions
    ADD FOREIGN KEY (role_id) REFERENCES role_definitions(id) ON DELETE CASCADE;
