-- ============================================================================
-- V2: Extends the schema so SuperAdmin / Admin / Customer / Staff / Accountant
-- services can move off in-memory ConcurrentHashMap storage onto Postgres.
-- ============================================================================

-- ---------------------------------------------------------------------------
-- Properties: add resort-style commercial fields used by the admin/customer
-- property screens (tagline, geography, category, tiered pricing).
-- ---------------------------------------------------------------------------
ALTER TABLE properties
    ADD COLUMN IF NOT EXISTS tagline VARCHAR(300),
    ADD COLUMN IF NOT EXISTS state VARCHAR(100),
    ADD COLUMN IF NOT EXISTS city VARCHAR(100),
    ADD COLUMN IF NOT EXISTS category VARCHAR(50),
    ADD COLUMN IF NOT EXISTS base_price_weekday DECIMAL(10, 2),
    ADD COLUMN IF NOT EXISTS base_price_weekend DECIMAL(10, 2),
    ADD COLUMN IF NOT EXISTS extra_guest_charge DECIMAL(10, 2) NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS cleaning_fee DECIMAL(10, 2) NOT NULL DEFAULT 0;

-- Backfill tiered pricing from the legacy single price_per_night value so
-- existing rows remain valid, then align seed properties with the resort
-- names used throughout the admin/customer/staff/accountant screens.
UPDATE properties SET
    base_price_weekday = price_per_night,
    base_price_weekend = ROUND(price_per_night * 1.35, 2)
WHERE base_price_weekday IS NULL;

UPDATE properties SET
    name = 'Whispering Valleys Sanctuary',
    tagline = 'Escape to the lap of luxury amidst rolling hills',
    description = 'Nestled in the heart of the Western Ghats, this sanctuary offers panoramic valley views, a private infinity pool, and world-class amenities.',
    location = 'Coorg, Karnataka',
    state = 'Karnataka',
    city = 'Coorg',
    category = 'mountain',
    base_price_weekday = 15000.00,
    base_price_weekend = 22000.00,
    extra_guest_charge = 2500.00,
    cleaning_fee = 1500.00,
    amenities = '[{"icon":"pool","label":"Private Infinity Pool","category":"premium"},{"icon":"restaurant","label":"Personal Chef","category":"dining"},{"icon":"spa","label":"In-room Spa","category":"wellness"},{"icon":"wifi","label":"High-Speed WiFi","category":"essential"}]',
    house_rules = '["Check-in: 2:00 PM | Check-out: 11:00 AM","No smoking inside the villa","Pets allowed only with prior approval","Maximum occupancy: 8 guests"]',
    rating = 4.8,
    review_count = 124
WHERE id = 1;

UPDATE properties SET
    name = 'Azure Sands Coastal Villa',
    tagline = 'Where the ocean meets luxury',
    description = 'A stunning beachfront villa with private access to pristine sands, infinity pool, and breathtaking sunsets.',
    location = 'Palolem, Goa',
    state = 'Goa',
    city = 'South Goa',
    category = 'beach',
    base_price_weekday = 18000.00,
    base_price_weekend = 26000.00,
    extra_guest_charge = 3000.00,
    cleaning_fee = 2000.00,
    amenities = '[{"icon":"pool","label":"Beachfront Infinity Pool","category":"premium"},{"icon":"local_bar","label":"Poolside Bar","category":"dining"},{"icon":"spa","label":"Ayurvedic Spa","category":"wellness"}]',
    house_rules = '["Check-in: 2:00 PM | Check-out: 11:00 AM","No loud music after 10:00 PM","Pets not allowed"]',
    rating = 4.6,
    review_count = 98
WHERE id = 2;

UPDATE properties SET
    name = 'Cloud-kissed Mountain Manor',
    tagline = 'A serene mountain escape above the clouds',
    description = 'Perched at 8,000 ft with panoramic Himalayan views, this manor offers a cozy fireplace and mountain-view deck.',
    location = 'Manali, Himachal Pradesh',
    state = 'Himachal Pradesh',
    city = 'Manali',
    category = 'mountain',
    base_price_weekday = 12000.00,
    base_price_weekend = 18000.00,
    extra_guest_charge = 2000.00,
    cleaning_fee = 1500.00,
    amenities = '[{"icon":"fireplace","label":"Stone Fireplace","category":"premium"},{"icon":"ac_unit","label":"Mountain-View Deck","category":"premium"}]',
    house_rules = '["Check-in: 1:00 PM | Check-out: 10:00 AM","No smoking inside the manor","Pets not allowed"]',
    rating = 4.7,
    review_count = 76
WHERE id = 3;

UPDATE properties SET
    name = 'Forest Glade Wilderness Retreat',
    tagline = 'Immerse yourself in nature''s embrace',
    description = 'A secluded retreat surrounded by ancient forests with private nature trails and an open-air bathtub.',
    location = 'Wayanad, Kerala',
    state = 'Kerala',
    city = 'Wayanad',
    category = 'luxury',
    base_price_weekday = 9000.00,
    base_price_weekend = 14000.00,
    extra_guest_charge = 1500.00,
    cleaning_fee = 1000.00,
    amenities = '[{"icon":"forest","label":"Private Forest Trail","category":"premium"},{"icon":"bathtub","label":"Open-air Bathtub","category":"wellness"}]',
    house_rules = '["Check-in: 1:00 PM | Check-out: 11:00 AM","No smoking","Eco-friendly guidelines apply"]',
    rating = 4.5,
    review_count = 52
WHERE id = 4;

-- ---------------------------------------------------------------------------
-- Seasonal pricing rules (Admin > Pricing screen)
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS pricing_rules (
    id BIGSERIAL PRIMARY KEY,
    property_id BIGINT NOT NULL REFERENCES properties(id) ON DELETE CASCADE,
    name VARCHAR(200) NOT NULL,
    start_date VARCHAR(5) NOT NULL, -- MM-DD, recurring every year
    end_date VARCHAR(5) NOT NULL,
    weekday_price DECIMAL(10, 2) NOT NULL,
    weekend_price DECIMAL(10, 2) NOT NULL,
    multiplier DECIMAL(4, 2) NOT NULL DEFAULT 1.0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

INSERT INTO pricing_rules (property_id, name, start_date, end_date, weekday_price, weekend_price, multiplier, is_active)
VALUES
    (1, 'Peak Summer Escape', '04-01', '06-15', 18000.00, 26000.00, 1.2, TRUE),
    (1, 'Monsoon Retreat', '07-01', '08-31', 12000.00, 18000.00, 0.8, TRUE),
    (1, 'Festive Season Premium', '12-15', '01-15', 25000.00, 35000.00, 1.6, FALSE);

-- ---------------------------------------------------------------------------
-- RBAC: role definitions + granular permissions (Super Admin > Roles screen)
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS role_definitions (
    id VARCHAR(50) PRIMARY KEY,
    display_name VARCHAR(150) NOT NULL,
    description TEXT,
    is_system BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS role_permissions (
    id BIGSERIAL PRIMARY KEY,
    role_id VARCHAR(50) NOT NULL REFERENCES role_definitions(id) ON DELETE CASCADE,
    resource VARCHAR(50) NOT NULL,
    actions VARCHAR(200) NOT NULL -- comma-separated: create,read,update,delete,approve
);

INSERT INTO role_definitions (id, display_name, description, is_system) VALUES
    ('ROLE-SUPER_ADMIN', 'Super Administrator', 'Full system access including RBAC, users, and all properties', TRUE),
    ('ROLE-ADMIN', 'Administrator', 'Manage bookings, pricing, coupons, OTA, and property operations', FALSE),
    ('ROLE-STAFF', 'Staff', 'Housekeeping and room operations', FALSE),
    ('ROLE-ACCOUNTANT', 'Accountant', 'Financial operations, refunds, and reports', FALSE),
    ('ROLE-CUSTOMER', 'Customer Suite', 'Book stays, view invoices, request cancellations', FALSE);

INSERT INTO role_permissions (role_id, resource, actions) VALUES
    ('ROLE-SUPER_ADMIN', 'bookings', 'create,read,update,delete,approve'),
    ('ROLE-SUPER_ADMIN', 'calendar', 'create,read,update,delete'),
    ('ROLE-SUPER_ADMIN', 'coupons', 'create,read,update,delete'),
    ('ROLE-SUPER_ADMIN', 'pricing', 'create,read,update,delete'),
    ('ROLE-SUPER_ADMIN', 'rooms', 'create,read,update,delete'),
    ('ROLE-SUPER_ADMIN', 'ota', 'create,read,update,delete'),
    ('ROLE-SUPER_ADMIN', 'notifications', 'create,read,update,delete'),
    ('ROLE-SUPER_ADMIN', 'properties', 'create,read,update,delete'),
    ('ROLE-SUPER_ADMIN', 'users', 'create,read,update,delete'),
    ('ROLE-SUPER_ADMIN', 'roles', 'create,read,update,delete'),
    ('ROLE-SUPER_ADMIN', 'approvals', 'approve'),
    ('ROLE-SUPER_ADMIN', 'reports', 'read'),
    ('ROLE-ADMIN', 'bookings', 'create,read,update,delete,approve'),
    ('ROLE-ADMIN', 'calendar', 'create,read,update,delete'),
    ('ROLE-ADMIN', 'coupons', 'create,read,update,delete'),
    ('ROLE-ADMIN', 'pricing', 'create,read,update,delete'),
    ('ROLE-ADMIN', 'rooms', 'update'),
    ('ROLE-ADMIN', 'ota', 'create,read,update'),
    ('ROLE-ADMIN', 'notifications', 'create,read,update,delete'),
    ('ROLE-ADMIN', 'properties', 'read'),
    ('ROLE-ADMIN', 'approvals', 'approve'),
    ('ROLE-ADMIN', 'reports', 'read'),
    ('ROLE-STAFF', 'bookings', 'read'),
    ('ROLE-STAFF', 'rooms', 'read,update'),
    ('ROLE-STAFF', 'notifications', 'read'),
    ('ROLE-ACCOUNTANT', 'bookings', 'read'),
    ('ROLE-ACCOUNTANT', 'notifications', 'read'),
    ('ROLE-ACCOUNTANT', 'approvals', 'read'),
    ('ROLE-ACCOUNTANT', 'reports', 'read'),
    ('ROLE-CUSTOMER', 'bookings', 'create,read'),
    ('ROLE-CUSTOMER', 'calendar', 'read'),
    ('ROLE-CUSTOMER', 'coupons', 'read'),
    ('ROLE-CUSTOMER', 'pricing', 'read'),
    ('ROLE-CUSTOMER', 'properties', 'read'),
    ('ROLE-CUSTOMER', 'notifications', 'read'),
    ('ROLE-CUSTOMER', 'reports', 'read');

-- ---------------------------------------------------------------------------
-- Approval workflow (Super Admin > Approvals screen)
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS approval_requests (
    id BIGSERIAL PRIMARY KEY,
    resource_type VARCHAR(50) NOT NULL,
    resource_id VARCHAR(50) NOT NULL,
    action VARCHAR(50) NOT NULL,
    payload TEXT,
    requested_by BIGINT NOT NULL REFERENCES users(id),
    approved_by BIGINT REFERENCES users(id),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    rejection_reason TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    resolved_at TIMESTAMP
);

-- ---------------------------------------------------------------------------
-- Singleton application settings (Super Admin > Global Settings, and the
-- Admin multi-property "active property" switcher)
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS app_settings (
    id INTEGER PRIMARY KEY DEFAULT 1,
    tax_rate DECIMAL(5, 2) NOT NULL DEFAULT 18,
    deposit_rate DECIMAL(5, 2) NOT NULL DEFAULT 30,
    multi_property_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    default_currency VARCHAR(10) NOT NULL DEFAULT 'INR',
    timezone VARCHAR(50) NOT NULL DEFAULT 'Asia/Kolkata',
    free_cancellation_days INTEGER NOT NULL DEFAULT 7,
    penalty_percent_after INTEGER NOT NULL DEFAULT 50,
    no_show_penalty_percent INTEGER NOT NULL DEFAULT 100,
    active_property_id BIGINT REFERENCES properties(id),
    CONSTRAINT app_settings_singleton CHECK (id = 1)
);

INSERT INTO app_settings (id, active_property_id) VALUES (1, 1)
ON CONFLICT (id) DO NOTHING;

-- ---------------------------------------------------------------------------
-- NOTE: additional per-role users (admin@vspnest.com, housekeeping.staff@
-- vspnest.com, accountant@vspnest.com, ananya@rediff.com) are intentionally
-- NOT seeded here. They are already seeded at application startup by
-- com.vspnest.config.DataSeeder (a CommandLineRunner) with their own
-- distinct passwords (staff123 / accountant123 / customer123) that match
-- what the Flutter login screen pre-fills per role. Seeding them here too
-- (as an earlier version of this migration mistakenly did, with a single
-- shared "admin123" password for all of them) would race Flyway ahead of
-- DataSeeder and silently lock in the wrong password for those three roles
-- on a fresh database, since DataSeeder no-ops once user count > 1.
-- ---------------------------------------------------------------------------
-- Realign seed coupons with resort branding used across the app
-- ---------------------------------------------------------------------------
UPDATE coupons SET
    code = 'HAVEN10',
    description = '10% off on bookings above ₹20,000',
    discount_type = 'PERCENTAGE',
    discount_value = 10.00,
    min_booking_amount = 20000.00,
    max_discount = NULL,
    usage_limit = 100,
    valid_from = NOW(),
    valid_until = NOW() + INTERVAL '180 days'
WHERE id = 1;

UPDATE coupons SET
    code = 'WELCOME5000',
    description = '₹5,000 off on bookings above ₹30,000',
    discount_type = 'FIXED',
    discount_value = 5000.00,
    min_booking_amount = 30000.00,
    max_discount = 5000.00,
    usage_limit = 50,
    valid_from = NOW(),
    valid_until = NOW() + INTERVAL '150 days'
WHERE id = 2;

UPDATE coupons SET
    code = 'EARLYBIRD',
    description = '15% off on early bookings (30+ days advance)',
    discount_type = 'PERCENTAGE',
    discount_value = 15.00,
    min_booking_amount = 25000.00,
    max_discount = NULL,
    usage_limit = 30,
    valid_from = NOW(),
    valid_until = NOW() + INTERVAL '90 days'
WHERE id = 3;
