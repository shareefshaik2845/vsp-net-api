-- Adds staff assignment and notes to concierge_requests for admin/staff workflow

ALTER TABLE concierge_requests
    ADD COLUMN IF NOT EXISTS assigned_staff_id BIGINT REFERENCES users(id),
    ADD COLUMN IF NOT EXISTS staff_notes TEXT;

CREATE INDEX IF NOT EXISTS idx_concierge_assigned_staff ON concierge_requests(assigned_staff_id);
CREATE INDEX IF NOT EXISTS idx_concierge_status_super_admin ON concierge_requests(status, super_admin_id);
