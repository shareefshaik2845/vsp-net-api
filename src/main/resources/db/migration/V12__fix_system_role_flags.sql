-- ============================================================================
-- V12: Fix is_system and super_admin_id for built-in roles
--
-- V2 mistakenly set is_system = FALSE for ADMIN, STAFF, ACCOUNTANT, CUSTOMER
-- (SUPER_ADMIN was the only one with TRUE). V10 then backfilled a real
-- super_admin_id for every role_definitions row.
--
-- Built-in roles must have is_system = TRUE and super_admin_id = NULL so
-- that the service layer's tenant-ownership check skips them.
-- ============================================================================

UPDATE role_definitions
SET is_system = TRUE,
    super_admin_id = NULL
WHERE id IN ('ADMIN', 'STAFF', 'ACCOUNTANT', 'CUSTOMER', 'SUPER_ADMIN');
