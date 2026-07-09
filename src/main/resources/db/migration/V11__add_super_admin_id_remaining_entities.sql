-- ============================================================================
-- V11: Add super_admin_id to remaining entities for full tenant isolation
--
-- Entities that already have super_admin_id (from V10): users, properties,
-- coupons, ota_configs, role_definitions, app_settings
--
-- This migration adds super_admin_id to all remaining entities that store
-- tenant-scoped data, using existing FK relationships to backfill.
-- ============================================================================

-- Helper: only add column if it doesn't exist yet
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'bookings' AND column_name = 'super_admin_id') THEN
        ALTER TABLE bookings ADD COLUMN super_admin_id BIGINT REFERENCES users(id);
    END IF;
END $$;

UPDATE bookings b SET super_admin_id = p.super_admin_id FROM properties p
WHERE b.property_id = p.id AND b.super_admin_id IS NULL;

ALTER TABLE bookings ALTER COLUMN super_admin_id SET NOT NULL;
CREATE INDEX IF NOT EXISTS idx_bookings_super_admin ON bookings(super_admin_id);

-- ============================================================================
-- 2. CALENDAR BLOCKS — derive from properties.super_admin_id
-- ============================================================================
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'calendar_blocks' AND column_name = 'super_admin_id') THEN
        ALTER TABLE calendar_blocks ADD COLUMN super_admin_id BIGINT REFERENCES users(id);
    END IF;
END $$;

UPDATE calendar_blocks cb SET super_admin_id = p.super_admin_id FROM properties p
WHERE cb.property_id = p.id AND cb.super_admin_id IS NULL;

ALTER TABLE calendar_blocks ALTER COLUMN super_admin_id SET NOT NULL;
CREATE INDEX IF NOT EXISTS idx_calendar_blocks_super_admin ON calendar_blocks(super_admin_id);

-- ============================================================================
-- 3. HOUSEKEEPING TASKS — derive from properties.super_admin_id
-- ============================================================================
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'housekeeping_tasks' AND column_name = 'super_admin_id') THEN
        ALTER TABLE housekeeping_tasks ADD COLUMN super_admin_id BIGINT REFERENCES users(id);
    END IF;
END $$;

UPDATE housekeeping_tasks ht SET super_admin_id = p.super_admin_id FROM properties p
WHERE ht.property_id = p.id AND ht.super_admin_id IS NULL;

ALTER TABLE housekeeping_tasks ALTER COLUMN super_admin_id SET NOT NULL;
CREATE INDEX IF NOT EXISTS idx_housekeeping_tasks_super_admin ON housekeeping_tasks(super_admin_id);

-- ============================================================================
-- 4. PRICING RULES — derive from properties.super_admin_id
-- ============================================================================
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'pricing_rules' AND column_name = 'super_admin_id') THEN
        ALTER TABLE pricing_rules ADD COLUMN super_admin_id BIGINT REFERENCES users(id);
    END IF;
END $$;

UPDATE pricing_rules pr SET super_admin_id = p.super_admin_id FROM properties p
WHERE pr.property_id = p.id AND pr.super_admin_id IS NULL;

ALTER TABLE pricing_rules ALTER COLUMN super_admin_id SET NOT NULL;
CREATE INDEX IF NOT EXISTS idx_pricing_rules_super_admin ON pricing_rules(super_admin_id);

-- ============================================================================
-- 5. PAYMENTS — derive from bookings.super_admin_id
-- ============================================================================
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'payments' AND column_name = 'super_admin_id') THEN
        ALTER TABLE payments ADD COLUMN super_admin_id BIGINT REFERENCES users(id);
    END IF;
END $$;

UPDATE payments pay SET super_admin_id = b.super_admin_id FROM bookings b
WHERE pay.booking_id = b.id AND pay.super_admin_id IS NULL;

ALTER TABLE payments ALTER COLUMN super_admin_id SET NOT NULL;
CREATE INDEX IF NOT EXISTS idx_payments_super_admin ON payments(super_admin_id);

-- ============================================================================
-- 6. INVOICES — derive from bookings.super_admin_id
-- ============================================================================
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'invoices' AND column_name = 'super_admin_id') THEN
        ALTER TABLE invoices ADD COLUMN super_admin_id BIGINT REFERENCES users(id);
    END IF;
END $$;

UPDATE invoices inv SET super_admin_id = b.super_admin_id FROM bookings b
WHERE inv.booking_id = b.id AND inv.super_admin_id IS NULL;

ALTER TABLE invoices ALTER COLUMN super_admin_id SET NOT NULL;
CREATE INDEX IF NOT EXISTS idx_invoices_super_admin ON invoices(super_admin_id);

-- ============================================================================
-- 7. REFUNDS — derive from bookings.super_admin_id
-- ============================================================================
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'refunds' AND column_name = 'super_admin_id') THEN
        ALTER TABLE refunds ADD COLUMN super_admin_id BIGINT REFERENCES users(id);
    END IF;
END $$;

UPDATE refunds r SET super_admin_id = b.super_admin_id FROM bookings b
WHERE r.booking_id = b.id AND r.super_admin_id IS NULL;

ALTER TABLE refunds ALTER COLUMN super_admin_id SET NOT NULL;
CREATE INDEX IF NOT EXISTS idx_refunds_super_admin ON refunds(super_admin_id);

-- ============================================================================
-- 8. NOTIFICATIONS — derive from users.super_admin_id
-- ============================================================================
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'notifications' AND column_name = 'super_admin_id') THEN
        ALTER TABLE notifications ADD COLUMN super_admin_id BIGINT REFERENCES users(id);
    END IF;
END $$;

UPDATE notifications n SET super_admin_id = COALESCE(u.super_admin_id, u.id) FROM users u
WHERE n.user_id = u.id AND n.super_admin_id IS NULL;

ALTER TABLE notifications ALTER COLUMN super_admin_id SET NOT NULL;
CREATE INDEX IF NOT EXISTS idx_notifications_super_admin ON notifications(super_admin_id);

-- ============================================================================
-- 9. ROSTERS — derive from users.super_admin_id
-- ============================================================================
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'rosters' AND column_name = 'super_admin_id') THEN
        ALTER TABLE rosters ADD COLUMN super_admin_id BIGINT REFERENCES users(id);
    END IF;
END $$;

UPDATE rosters r SET super_admin_id = COALESCE(u.super_admin_id, u.id) FROM users u
WHERE r.user_id = u.id AND r.super_admin_id IS NULL;

ALTER TABLE rosters ALTER COLUMN super_admin_id SET NOT NULL;
CREATE INDEX IF NOT EXISTS idx_rosters_super_admin ON rosters(super_admin_id);

-- ============================================================================
-- 10. CONCIERGE REQUESTS — derive from users.super_admin_id
-- ============================================================================
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'concierge_requests' AND column_name = 'super_admin_id') THEN
        ALTER TABLE concierge_requests ADD COLUMN super_admin_id BIGINT REFERENCES users(id);
    END IF;
END $$;

UPDATE concierge_requests cr SET super_admin_id = COALESCE(u.super_admin_id, u.id) FROM users u
WHERE cr.user_id = u.id AND cr.super_admin_id IS NULL;

ALTER TABLE concierge_requests ALTER COLUMN super_admin_id SET NOT NULL;
CREATE INDEX IF NOT EXISTS idx_concierge_requests_super_admin ON concierge_requests(super_admin_id);

-- ============================================================================
-- 11. APPROVAL REQUESTS — derive from requested_by's user.super_admin_id
-- ============================================================================
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'approval_requests' AND column_name = 'super_admin_id') THEN
        ALTER TABLE approval_requests ADD COLUMN super_admin_id BIGINT REFERENCES users(id);
    END IF;
END $$;

UPDATE approval_requests ar SET super_admin_id = COALESCE(u.super_admin_id, u.id) FROM users u
WHERE ar.requested_by = u.id AND ar.super_admin_id IS NULL;

ALTER TABLE approval_requests ALTER COLUMN super_admin_id SET NOT NULL;
CREATE INDEX IF NOT EXISTS idx_approval_requests_super_admin ON approval_requests(super_admin_id);

-- ============================================================================
-- 12. AUDIT LOGS — derive from user_id -> user.super_admin_id (nullable user_id)
-- ============================================================================
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'audit_logs' AND column_name = 'super_admin_id') THEN
        ALTER TABLE audit_logs ADD COLUMN super_admin_id BIGINT REFERENCES users(id);
    END IF;
END $$;

UPDATE audit_logs al SET super_admin_id = COALESCE(u.super_admin_id, u.id) FROM users u
WHERE al.user_id = u.id AND al.super_admin_id IS NULL;

-- NOTE: audit_logs.super_admin_id is nullable because user_id is nullable
CREATE INDEX IF NOT EXISTS idx_audit_logs_super_admin ON audit_logs(super_admin_id);

-- ============================================================================
-- 13. FAVORITES — derive from users.super_admin_id
-- ============================================================================
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'favorites' AND column_name = 'super_admin_id') THEN
        ALTER TABLE favorites ADD COLUMN super_admin_id BIGINT REFERENCES users(id);
    END IF;
END $$;

UPDATE favorites f SET super_admin_id = COALESCE(u.super_admin_id, u.id) FROM users u
WHERE f.user_id = u.id AND f.super_admin_id IS NULL;

ALTER TABLE favorites ALTER COLUMN super_admin_id SET NOT NULL;
CREATE INDEX IF NOT EXISTS idx_favorites_super_admin ON favorites(super_admin_id);
