-- ============================================================================
-- V5: Comprehensive demo data for Super Admin dashboard
--
-- Adds realistic Indian-resort data across all tables so every section of the
-- Super Admin dashboard (analytics, users, properties, bookings, invoices,
-- refunds, notifications, approvals, audit logs, roles, settings) is
-- populated with meaningful data.
--
-- Safe to re-run: uses TRUNCATE on transactional tables, ON CONFLICT DO
-- NOTHING / DO UPDATE on reference data tables.
-- ============================================================================

-- ============================================================================
-- 1. USERS (add more if missing)
-- ============================================================================
INSERT INTO users (email, password, name, phone, role, is_active)
SELECT * FROM (VALUES
    ('admin@vspnest.com',        '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Vikram Rathore',    '+91 99887 76655', 'ADMIN',       TRUE),
    ('housekeeping.staff@vspnest.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Rohit Verma',       '+91 88776 65544', 'STAFF',      TRUE),
    ('accountant@vspnest.com',   '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Priya Mehta',       '+91 77665 54433', 'ACCOUNTANT',  TRUE),
    ('ananya@rediff.com',        '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Ananya Sharma',     '+91 94432 12345', 'CUSTOMER',    TRUE),
    ('arjun@example.com',        '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Arjun Kapoor',      '+91 90011 22334', 'CUSTOMER',    TRUE),
    ('meera@example.com',        '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Meera Iyer',        '+91 91122 33445', 'CUSTOMER',    TRUE),
    ('rahul@example.com',        '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Rahul Nair',        '+91 92233 44556', 'CUSTOMER',    TRUE),
    ('deepa@example.com',        '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Deepa Krishnan',    '+91 93344 55667', 'CUSTOMER',    TRUE),
    ('staff2@vspnest.com',       '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Suresh Patel',      '+91 95566 77889', 'STAFF',       TRUE),
    ('staff3@vspnest.com',       '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Lakshmi Devi',      '+91 96677 88990', 'STAFF',       TRUE)
) AS u (email, password, name, phone, role, is_active)
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email = u.email);

-- ============================================================================
-- 2. PROPERTIES (add 2 more resorts)
-- ============================================================================
INSERT INTO properties (name, tagline, description, property_type, location, state, city, category, price_per_night, base_price_weekday, base_price_weekend, extra_guest_charge, cleaning_fee, max_guests, bedrooms, bathrooms, area_sqm, is_active, is_available, rating, review_count, amenities, house_rules, check_in_time, check_out_time)
SELECT * FROM (VALUES
    ('Saffron Sun Beach House',
     'Your private stretch of golden coastline',
     'A boutique beachfront villa with direct access to a secluded cove, featuring a saltwater pool, open-air dining pavilion, and a rooftop lounge with panoramic Arabian Sea views.',
     'VILLA', 'Varkala, Kerala', 'Kerala', 'Varkala', 'beach',
     22000.00, 22000.00, 32000.00, 3500.00, 2000.00,
     8, 4, 3, 320.00,
     TRUE, TRUE, 4.9, 42,
     '[{"icon":"pool","label":"Saltwater Infinity Pool","category":"premium"},{"icon":"deck","label":"Rooftop Lounge","category":"premium"},{"icon":"restaurant","label":"Open-Air Dining","category":"dining"},{"icon":"spa","label":"Befront Spa","category":"wellness"},{"icon":"wifi","label":"Starlink WiFi","category":"essential"},{"icon":"ac","label":"Central AC","category":"essential"}]',
     '["Check-in: 2:00 PM | Check-out: 11:00 AM","No smoking inside the villa","Pets allowed (prior approval required)","Maximum occupancy: 8 guests","Quiet hours: 10:00 PM - 7:00 AM"]',
     '14:00', '11:00'),
    ('Deodar Pine Chalet',
     'Where the pines whisper ancient stories',
     'A handcrafted cedarwood chalet nestled in a private deodar forest overlooking the Kangra Valley. Features a central fireplace, a private hiking trail, and an outdoor hot spring bath.',
     'CABIN', 'Dharamshala, Himachal Pradesh', 'Himachal Pradesh', 'Dharamshala', 'mountain',
     14000.00, 14000.00, 21000.00, 2000.00, 1500.00,
     6, 3, 2, 180.00,
     TRUE, TRUE, 4.7, 68,
     '[{"icon":"fireplace","label":"Central Stone Fireplace","category":"premium"},{"icon":"hiking","label":"Private Forest Trail","category":"premium"},{"icon":"hot_tub","label":"Outdoor Hot Spring","category":"wellness"},{"icon":"wifi","label":"High-Speed WiFi","category":"essential"},{"icon":"kitchen","label":"Modern Kitchen","category":"essential"}]',
     '["Check-in: 1:00 PM | Check-out: 10:00 AM","No smoking","Pets not allowed","No loud music outdoors","Eco-friendly guidelines apply"]',
     '13:00', '10:00')
) AS p (name, tagline, description, property_type, location, state, city, category, price_per_night, base_price_weekday, base_price_weekend, extra_guest_charge, cleaning_fee, max_guests, bedrooms, bathrooms, area_sqm, is_active, is_available, rating, review_count, amenities, house_rules, check_in_time, check_out_time)
WHERE NOT EXISTS (SELECT 1 FROM properties WHERE name = p.name);

-- Property images for new properties (assumes property IDs start incrementing from 4)
INSERT INTO property_images (property_id, image_url, caption, is_primary, sort_order)
SELECT p.id, img.url, img.caption, img.is_primary, img.sort_order
FROM properties p
CROSS JOIN (VALUES
    ('https://images.unsplash.com/photo-1564013799919-ab600027ffc6?w=800', 'Saffron Sun - Aerial View', TRUE, 1),
    ('https://images.unsplash.com/photo-1600596542815-ffad4c1539a9?w=800', 'Saffron Sun - Infinity Pool', FALSE, 2),
    ('https://images.unsplash.com/photo-1600607687939-ce8a6c25118c?w=800', 'Saffron Sun - Living Room', FALSE, 3)
) AS img(url, caption, is_primary, sort_order)
WHERE p.name = 'Saffron Sun Beach House';

INSERT INTO property_images (property_id, image_url, caption, is_primary, sort_order)
SELECT p.id, img.url, img.caption, img.is_primary, img.sort_order
FROM properties p
CROSS JOIN (VALUES
    ('https://images.unsplash.com/photo-1518780664697-55e3ad937233?w=800', 'Deodar Pine - Exterior', TRUE, 1),
    ('https://images.unsplash.com/photo-1520250497591-112f2f40a3f4?w=800', 'Deodar Pine - Fireplace Lounge', FALSE, 2),
    ('https://images.unsplash.com/photo-1560448204-e02f11c3d0e2?w=800', 'Deodar Pine - Bedroom', FALSE, 3)
) AS img(url, caption, is_primary, sort_order)
WHERE p.name = 'Deodar Pine Chalet';

-- ============================================================================
-- 3. COUPONS
-- ============================================================================
INSERT INTO coupons (code, description, discount_type, discount_value, min_booking_amount, max_discount, usage_limit, used_count, is_active, valid_from, valid_until)
SELECT * FROM (VALUES
    ('FESTIVE25', '25% off on Diwali special bookings', 'PERCENTAGE', 25.00, 30000.00, 15000.00, 50, 5, TRUE,  NOW(), NOW() + INTERVAL '180 days'),
    ('LOYALTY10', '10% off for returning guests',    'PERCENTAGE', 10.00, 15000.00, 8000.00,  200, 12, TRUE,  NOW(), NOW() + INTERVAL '365 days'),
    ('WEEKEND40', 'Flat ₹4,000 off on weekend stays', 'FIXED',     4000.00, 20000.00, 4000.00,  100, 8, TRUE,  NOW(), NOW() + INTERVAL '90 days'),
    ('REFERRAL',  'Refer-a-friend ₹2,500 credit',     'FIXED',     2500.00, 10000.00, 2500.00,  500, 3, TRUE,  NOW(), NOW() + INTERVAL '365 days')
) AS c (code, description, discount_type, discount_value, min_booking_amount, max_discount, usage_limit, used_count, is_active, valid_from, valid_until)
WHERE NOT EXISTS (SELECT 1 FROM coupons WHERE code = c.code);

-- ============================================================================
-- 4. PRICING RULES for all properties
-- ============================================================================
INSERT INTO pricing_rules (property_id, name, start_date, end_date, weekday_price, weekend_price, multiplier, is_active)
SELECT p.id, pr.name, pr.start_date, pr.end_date, pr.weekday_price, pr.weekend_price, pr.multiplier, pr.is_active
FROM properties p
CROSS JOIN (VALUES
    ('Peak Summer Escape', '04-01', '06-15', 18000.00, 26000.00, 1.2, TRUE),
    ('Monsoon Retreat',    '07-01', '08-31', 12000.00, 18000.00, 0.8, TRUE),
    ('Festive Splendour',  '12-15', '01-15', 28000.00, 38000.00, 1.5, TRUE),
    ('Winter Special',     '11-01', '02-28', 16000.00, 24000.00, 1.1, TRUE)
) AS pr(name, start_date, end_date, weekday_price, weekend_price, multiplier, is_active)
WHERE NOT EXISTS (
    SELECT 1 FROM pricing_rules r
    WHERE r.property_id = p.id AND r.name = pr.name
);

-- ============================================================================
-- 5. CALENDAR BLOCKS
-- ============================================================================
INSERT INTO calendar_blocks (property_id, start_date, end_date, reason, block_type)
SELECT p.id, '2026-08-15', '2026-08-18', 'Annual maintenance - pool and garden servicing', 'MAINTENANCE'
FROM properties p WHERE p.name = 'Whispering Valleys Sanctuary'
AND NOT EXISTS (SELECT 1 FROM calendar_blocks WHERE property_id = p.id);

INSERT INTO calendar_blocks (property_id, start_date, end_date, reason, block_type)
SELECT p.id, '2026-09-10', '2026-09-12', 'Private event - wedding booking', 'BLOCKED'
FROM properties p WHERE p.name = 'Azure Sands Coastal Villa'
AND NOT EXISTS (SELECT 1 FROM calendar_blocks WHERE property_id = p.id AND reason LIKE '%Private event%');

INSERT INTO calendar_blocks (property_id, start_date, end_date, reason, block_type)
SELECT p.id, '2026-10-01', '2026-10-05', 'OTA block - Expedia exclusive', 'OTA_BOOKED'
FROM properties p WHERE p.name = 'Saffron Sun Beach House'
AND NOT EXISTS (SELECT 1 FROM calendar_blocks WHERE property_id = p.id AND block_type = 'OTA_BOOKED');

INSERT INTO calendar_blocks (property_id, start_date, end_date, reason, block_type)
SELECT p.id, '2026-12-20', '2026-12-26', 'Christmas peak - inventory locked for dynamic pricing', 'BLOCKED'
FROM properties p WHERE p.name = 'Cloud-kissed Mountain Manor'
AND NOT EXISTS (SELECT 1 FROM calendar_blocks WHERE property_id = p.id AND reason LIKE '%Christmas%');

-- ============================================================================
-- 6. TRANSACTIONAL DATA (clear + reseed)
-- ============================================================================
TRUNCATE TABLE concierge_requests, housekeeping_tasks, rosters, notifications, refunds, invoices, payments, bookings, favorites, audit_logs, approval_requests RESTART IDENTITY CASCADE;

-- ==================== Helper: Get user IDs ====================
DO $$
DECLARE
    v_admin_id       BIGINT; v_accountant_id BIGINT; v_staff_id BIGINT;
    v_staff2_id      BIGINT; v_cust1_id BIGINT; v_cust2_id BIGINT;
    v_cust3_id       BIGINT; v_cust4_id BIGINT; v_super_admin_id BIGINT;
    p1 BIGINT; p2 BIGINT; p3 BIGINT; p4 BIGINT; p5 BIGINT; p6 BIGINT;
BEGIN
    SELECT id INTO v_super_admin_id FROM users WHERE email = 'superadmin@vspnest.com';
    SELECT id INTO v_admin_id       FROM users WHERE email = 'admin@vspnest.com';
    SELECT id INTO v_accountant_id  FROM users WHERE email = 'accountant@vspnest.com';
    SELECT id INTO v_staff_id       FROM users WHERE email = 'housekeeping.staff@vspnest.com';
    SELECT id INTO v_staff2_id      FROM users WHERE email = 'staff2@vspnest.com';
    SELECT id INTO v_cust1_id       FROM users WHERE email = 'ananya@rediff.com';
    SELECT id INTO v_cust2_id       FROM users WHERE email = 'arjun@example.com';
    SELECT id INTO v_cust3_id       FROM users WHERE email = 'meera@example.com';
    SELECT id INTO v_cust4_id       FROM users WHERE email = 'rahul@example.com';

    SELECT id INTO p1 FROM properties WHERE name = 'Whispering Valleys Sanctuary';
    SELECT id INTO p2 FROM properties WHERE name = 'Azure Sands Coastal Villa';
    SELECT id INTO p3 FROM properties WHERE name = 'Cloud-kissed Mountain Manor';
    SELECT id INTO p4 FROM properties WHERE name = 'Forest Glade Wilderness Retreat';
    SELECT id INTO p5 FROM properties WHERE name = 'Saffron Sun Beach House';
    SELECT id INTO p6 FROM properties WHERE name = 'Deodar Pine Chalet';

    -- ==================== BOOKINGS ====================
    INSERT INTO bookings (user_id, property_id, check_in_date, check_out_date, guests_count, total_amount, status, special_requests, discount_amount, created_at, updated_at) VALUES
    -- Confirmed bookings (upcoming stays)
    (v_cust1_id, p1, '2026-07-20', '2026-07-22', 2, 53690.00, 'CONFIRMED',  'Anniversary getaway - please arrange flowers in the room', 0,     '2026-07-12T14:00:00Z', '2026-07-12T14:00:00Z'),
    (v_cust1_id, p1, '2026-07-25', '2026-07-28', 2, 68204.00, 'CONFIRMED',  NULL, 5700,  '2026-07-04T15:00:00Z', '2026-07-04T15:00:00Z'),
    (v_cust1_id, p2, '2026-08-01', '2026-08-05', 4, 112000.00, 'CONFIRMED', 'Poolside barbecue on Aug 3 evening', 5600, '2026-07-05T10:30:00Z', '2026-07-05T10:30:00Z'),
    (v_cust1_id, p3, '2026-06-10', '2026-06-14', 2, 72000.00, 'CONFIRMED',  NULL, 7200,  '2026-05-20T08:00:00Z', '2026-05-20T08:00:00Z'),
    (v_cust2_id, p1, '2026-08-10', '2026-08-13', 4, 82000.00, 'CONFIRMED',  'Need 2 extra beds for children', 4000, '2026-07-20T09:00:00Z', '2026-07-20T09:00:00Z'),
    (v_cust2_id, p5, '2026-09-01', '2026-09-04', 2, 96000.00, 'CONFIRMED',  'Honeymoon suite setup requested', 0,    '2026-08-01T11:00:00Z', '2026-08-01T11:00:00Z'),
    (v_cust3_id, p2, '2026-08-20', '2026-08-23', 3, 78000.00, 'CONFIRMED',  NULL, 0,     '2026-08-01T14:00:00Z', '2026-08-01T14:00:00Z'),
    (v_cust3_id, p6, '2026-10-15', '2026-10-18', 2, 63000.00, 'CONFIRMED',  'Fireplace to be lit on arrival', 0, '2026-09-10T08:00:00Z', '2026-09-10T08:00:00Z'),
    (v_cust4_id, p4, '2026-09-12', '2026-09-15', 3, 42000.00, 'CONFIRMED',  'Nature trail guide requested', 0,   '2026-08-15T10:00:00Z', '2026-08-15T10:00:00Z'),
    (v_cust4_id, p3, '2026-11-05', '2026-11-08', 2, 54000.00, 'CONFIRMED',  NULL, 0,     '2026-10-01T12:00:00Z', '2026-10-01T12:00:00Z'),

    -- Checked-in (currently staying)
    (v_cust1_id, p1, '2026-07-15', '2026-07-18', 2, 85550.00, 'CHECKED_IN', NULL, 0,     '2026-07-10T08:00:00Z', '2026-07-15T14:00:00Z'),

    -- Checked-out (past stays)
    (v_cust1_id, p2, '2026-07-05', '2026-07-07', 2, 56000.00, 'CHECKED_OUT', NULL, 0,   '2026-07-01T10:00:00Z', '2026-07-07T11:00:00Z'),
    (v_cust1_id, p1, '2026-07-06', '2026-07-07', 2, 54000.00, 'CHECKED_OUT', NULL, 0,   '2026-07-02T09:00:00Z', '2026-07-07T12:00:00Z'),
    (v_cust2_id, p4, '2026-05-20', '2026-05-23', 2, 27000.00, 'CHECKED_OUT', 'Loved the treehouse!', 0, '2026-05-01T08:00:00Z', '2026-05-23T10:00:00Z'),

    -- Cancelled bookings
    (v_cust1_id, p2, '2026-05-01', '2026-05-04', 3, 78000.00, 'CANCELLED',  'Trip cancelled due to family emergency', 0, '2026-04-20T09:00:00Z', '2026-04-25T10:00:00Z'),
    (v_cust3_id, p5, '2026-06-15', '2026-06-18', 2, 66000.00, 'CANCELLED',  'Changed travel plans', 0, '2026-05-10T11:00:00Z', '2026-05-20T08:00:00Z'),

    -- Pending bookings (awaiting payment)
    (v_cust1_id, p1, '2026-07-20', '2026-07-22', 2, 44000.00, 'PENDING',    NULL, 0,     '2026-06-15T11:00:00Z', '2026-06-15T11:00:00Z'),
    (v_cust2_id, p5, '2026-09-20', '2026-09-23', 4, 96000.00, 'PENDING',    'Early check-in please', 0, '2026-08-20T16:00:00Z', '2026-08-20T16:00:00Z'),
    (v_cust4_id, p6, '2026-11-20', '2026-11-23', 2, 42000.00, 'PENDING',    NULL, 0,     '2026-10-25T09:00:00Z', '2026-10-25T09:00:00Z'),

    -- Refunded bookings
    (v_cust1_id, p3, '2026-04-10', '2026-04-13', 2, 54000.00, 'REFUNDED',   'Double booking error', 0, '2026-03-15T08:00:00Z', '2026-04-01T10:00:00Z');

    -- ==================== PAYMENTS ====================
    INSERT INTO payments (booking_id, user_id, amount, payment_method, payment_status, transaction_id, paid_at, created_at, updated_at)
    SELECT b.id, b.user_id,
        CASE
            WHEN b.status = 'CANCELLED' OR b.status = 'REFUNDED' THEN b.total_amount * 0.3
            ELSE b.total_amount
        END,
        CASE (b.id::int % 4)
            WHEN 0 THEN 'creditCard'
            WHEN 1 THEN 'upi'
            WHEN 2 THEN 'netBanking'
            ELSE 'creditCard'
        END,
        CASE
            WHEN b.status = 'REFUNDED' THEN 'REFUNDED'
            WHEN b.status = 'CANCELLED' THEN 'REFUNDED'
            WHEN b.status = 'PENDING' THEN 'PENDING'
            WHEN b.status = 'CONFIRMED' THEN 'COMPLETED'
            WHEN b.status = 'CHECKED_IN' THEN 'COMPLETED'
            WHEN b.status = 'CHECKED_OUT' THEN 'COMPLETED'
        END,
        'TXN-' || LPAD((b.id + 100)::text, 6, '0'),
        CASE
            WHEN b.status IN ('CONFIRMED','CHECKED_IN','CHECKED_OUT') THEN b.created_at + INTERVAL '30 minutes'
            ELSE NULL
        END,
        b.created_at, b.created_at
    FROM bookings b;

    -- ==================== INVOICES ====================
    INSERT INTO invoices (booking_id, user_id, invoice_number, subtotal, tax_amount, discount_amount, total_amount, status, due_date, paid_at, notes, created_at, updated_at)
    SELECT
        b.id, b.user_id,
        'INV-2026-' || LPAD(b.id::text, 4, '0'),
        ROUND(b.total_amount / 1.18, 2),
        ROUND(b.total_amount - ROUND(b.total_amount / 1.18, 2), 2),
        b.discount_amount,
        b.total_amount,
        CASE
            WHEN b.status = 'REFUNDED' THEN 'REFUNDED'
            WHEN b.status = 'CANCELLED' THEN 'CANCELLED'
            WHEN b.status = 'CHECKED_OUT' THEN 'PAID'
            WHEN b.status = 'CHECKED_IN' THEN 'PAID'
            WHEN b.status = 'CONFIRMED' THEN 'SENT'
            WHEN b.status = 'PENDING' THEN 'DRAFT'
        END,
        b.check_in_date - INTERVAL '1 day',
        CASE WHEN b.status IN ('CHECKED_OUT','CHECKED_IN','REFUNDED') THEN b.updated_at ELSE NULL END,
        CASE WHEN b.status IN ('CANCELLED','REFUNDED') THEN 'Auto-cancelled' ELSE NULL END,
        b.created_at, b.updated_at
    FROM bookings b;

    -- ==================== REFUNDS ====================
    INSERT INTO refunds (booking_id, user_id, processed_by, amount, reason, status, processed_at, created_at, updated_at)
    SELECT b.id, b.user_id, v_accountant_id, b.total_amount,
           'Guest cancellation - ' || COALESCE(b.special_requests, 'no specific reason provided'),
           CASE WHEN b.status = 'REFUNDED' THEN 'PROCESSED' ELSE 'PENDING' END,
           CASE WHEN b.status = 'REFUNDED' THEN b.updated_at ELSE NULL END,
           b.created_at + INTERVAL '1 day', b.created_at + INTERVAL '1 day'
    FROM bookings b
    WHERE b.status IN ('CANCELLED','REFUNDED');

    -- ==================== HOUSEKEEPING TASKS ====================
    INSERT INTO housekeeping_tasks (property_id, assigned_to, task_type, status, priority, scheduled_date, notes, completed_at, created_at, updated_at)
    VALUES
    -- Today's tasks
    (p1, v_staff_id, 'CLEANING',    'IN_PROGRESS', 'HIGH',   CURRENT_DATE, 'Deep clean requested - Valley View Suite had pet guests. Carpet shampooing needed.', NULL, CURRENT_TIMESTAMP - INTERVAL '3 hours', CURRENT_TIMESTAMP),
    (p1, v_staff_id, 'LINEN_CHANGE', 'PENDING',    'MEDIUM', CURRENT_DATE, 'Fresh linen for Terrace Suite. Stock spa amenities.', NULL, CURRENT_TIMESTAMP - INTERVAL '4 hours', CURRENT_TIMESTAMP - INTERVAL '2 hours'),
    (p2, v_staff2_id,'CLEANING',     'PENDING',    'HIGH',   CURRENT_DATE, 'Guest checking out at 11 AM. Quick turnaround needed.', NULL, CURRENT_TIMESTAMP - INTERVAL '2 hours', CURRENT_TIMESTAMP - INTERVAL '2 hours'),
    (p3, v_staff_id, 'INSPECTION',   'PENDING',    'URGENT', CURRENT_DATE, 'Pre-arrival inspection for VIP guest tomorrow.', NULL, CURRENT_TIMESTAMP - INTERVAL '1 hour', CURRENT_TIMESTAMP),
    (p5, v_staff2_id,'DEEP_CLEAN',   'PENDING',    'HIGH',   CURRENT_DATE + 1, 'Full deep clean after monsoon season. Check for mold.', NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    -- Past completed tasks
    (p4, v_staff_id, 'CLEANING',     'COMPLETED',  'MEDIUM', CURRENT_DATE - 1, 'Forest Glade morning clean.', CURRENT_TIMESTAMP - INTERVAL '18 hours', CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '18 hours'),
    (p2, v_staff_id, 'INSPECTION',   'COMPLETED',  'URGENT', CURRENT_DATE - 2, 'Pre-check-in inspection. All amenities verified.', CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '2 days'),
    (p1, v_staff2_id,'CLEANING',     'COMPLETED',  'MEDIUM', CURRENT_DATE - 1, 'Routine cleaning for mid-stay guest.', CURRENT_TIMESTAMP - INTERVAL '20 hours', CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '20 hours'),
    (p6, v_staff_id, 'MAINTENANCE',  'COMPLETED',  'LOW',    CURRENT_DATE - 3, 'Chimney sweep and fireplace inspection.', CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '4 days', CURRENT_TIMESTAMP - INTERVAL '3 days'),

    -- Future scheduled tasks
    (p1, v_staff_id, 'CLEANING',    'PENDING', 'MEDIUM', CURRENT_DATE + 1, 'Post-checkout cleaning for Villa.', NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (p5, v_staff2_id,'LINEN_CHANGE', 'PENDING', 'LOW',    CURRENT_DATE + 2, 'Pre-arrival linen change for weekend booking.', NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (p3, v_staff_id, 'RESTOCK',     'PENDING', 'LOW',    CURRENT_DATE + 1, 'Restock minibar and pantry items.', NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

    -- ==================== ROSTERS ====================
    INSERT INTO rosters (user_id, shift_date, start_time, end_time, role_duty, notes, created_at, updated_at)
    VALUES
    (v_staff_id,  CURRENT_DATE, '08:00', '16:00', 'Morning Housekeeping',  'Focus on east wing: Valley View, Terrace Suite.', CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '1 day'),
    (v_staff_id,  CURRENT_DATE, '16:00', '20:00', 'Evening Turndown',      'Prepare rooms for night arrivals.', CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '1 day'),
    (v_staff2_id, CURRENT_DATE + 1, '09:00', '17:00', 'Deep Cleaning Duty',  'Deep clean Saffron Sun and Poolside areas.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (v_staff_id,  CURRENT_DATE + 1, '08:00', '16:00', 'Morning Inspections', 'Pre-arrival inspection for 3 incoming bookings.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    (v_staff2_id, CURRENT_DATE + 2, '10:00', '18:00', 'Lawn & Garden Duty', 'Garden maintenance at Azure Sands.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

    -- ==================== CONCIERGE REQUESTS ====================
    INSERT INTO concierge_requests (user_id, booking_id, request_type, description, status, preferred_date_time, created_at, updated_at)
    SELECT v_cust1_id, b.id, 'SPA', 'Book a couples Ayurvedic massage for July 16 afternoon', 'IN_PROGRESS',
           '2026-07-16T15:00:00Z', '2026-07-14T10:00:00Z', '2026-07-14T12:00:00Z'
    FROM bookings b WHERE b.user_id = v_cust1_id AND b.status = 'CHECKED_IN' LIMIT 1;

    INSERT INTO concierge_requests (user_id, booking_id, request_type, description, status, preferred_date_time, created_at, updated_at)
    SELECT v_cust2_id, b.id, 'DINING', 'Arrange a private candlelight dinner on the beach for Aug 11', 'PENDING',
           '2026-08-11T19:30:00Z', '2026-08-05T14:00:00Z', '2026-08-05T14:00:00Z'
    FROM bookings b WHERE b.user_id = v_cust2_id AND b.status = 'CONFIRMED' ORDER BY b.check_in_date LIMIT 1;

    INSERT INTO concierge_requests (user_id, booking_id, request_type, description, status, preferred_date_time, created_at, updated_at)
    SELECT v_cust3_id, b.id, 'TRANSPORT', 'Arrange airport pickup from Calicut International on Sep 1 at 2 PM', 'PENDING',
           '2026-09-01T14:00:00Z', '2026-08-22T09:00:00Z', '2026-08-22T09:00:00Z'
    FROM bookings b WHERE b.user_id = v_cust3_id AND b.status = 'CONFIRMED' ORDER BY b.check_in_date LIMIT 1;

    INSERT INTO concierge_requests (user_id, booking_id, request_type, description, status, preferred_date_time, created_at, updated_at)
    SELECT v_cust4_id, b.id, 'ACTIVITY', 'Book a guided nature trail walk for Sep 13 morning', 'COMPLETED',
           '2026-09-13T07:00:00Z', '2026-09-10T11:00:00Z', '2026-09-11T08:00:00Z'
    FROM bookings b WHERE b.user_id = v_cust4_id AND b.status = 'CONFIRMED' ORDER BY b.check_in_date LIMIT 1;

    INSERT INTO concierge_requests (user_id, booking_id, request_type, description, status, preferred_date_time, created_at, updated_at)
    SELECT v_cust2_id, b.id, 'OTHER', 'Request for birthday cake and decorations in the room on arrival', 'COMPLETED',
           '2026-09-01T15:00:00Z', '2026-08-20T12:00:00Z', '2026-08-25T09:00:00Z'
    FROM bookings b WHERE b.user_id = v_cust2_id AND b.status = 'CONFIRMED' ORDER BY b.check_in_date DESC LIMIT 1;

    -- ==================== NOTIFICATIONS ====================
    INSERT INTO notifications (user_id, title, message, type, is_read, reference_type, reference_id, created_at)
    VALUES
    -- Super Admin notifications
    (v_super_admin_id, 'New Property Onboarded',    'Saffron Sun Beach House has been added successfully.',                         'INFO',     FALSE, 'property', p5, CURRENT_TIMESTAMP - INTERVAL '2 days'),
    (v_super_admin_id, 'Approval Request Pending',  'Admin Vikram Rathore has requested approval for a coupon override.',            'SYSTEM',   FALSE, 'approval', NULL, CURRENT_TIMESTAMP - INTERVAL '1 day'),
    (v_super_admin_id, 'Monthly Revenue Update',    'July revenue crossed ₹12L. Check analytics for detailed breakdown.',           'INFO',     TRUE,  'report',   NULL, CURRENT_TIMESTAMP - INTERVAL '5 days'),

    -- Admin notifications
    (v_admin_id, 'New Booking Received',        'Booking confirmed for Whispering Valleys (Jul 20-22).',                   'BOOKING', FALSE, 'booking', NULL, CURRENT_TIMESTAMP - INTERVAL '6 hours'),
    (v_admin_id, 'Payment Pending',             'Payment for booking #18 is pending for 5+ days. Follow up.',              'PAYMENT', TRUE,  'booking', NULL, CURRENT_TIMESTAMP - INTERVAL '2 days'),
    (v_admin_id, 'Low Inventory Alert',         'Azure Sands Coastal Villa has only 2 rooms available for Aug weekend.',  'SYSTEM',  FALSE, 'property', p2,  CURRENT_TIMESTAMP - INTERVAL '1 day'),
    (v_admin_id, 'Staff Overtime Recorded',     'Rohit Verma logged 2 hours overtime on Jul 12.',                         'SYSTEM',  TRUE,  'staff',   NULL, CURRENT_TIMESTAMP - INTERVAL '3 days'),
    (v_admin_id, 'Refund Processed',            'Refund for cancelled booking (May 1-4) has been processed.',             'PAYMENT', FALSE, 'booking', NULL, CURRENT_TIMESTAMP - INTERVAL '10 days'),
    (v_admin_id, 'Coupon Expiry Warning',       'Coupon SUMMER20 expires in 7 days. Consider creating a replacement.',    'INFO',    FALSE, 'coupon',  NULL, CURRENT_TIMESTAMP - INTERVAL '12 hours'),

    -- Accountant notifications
    (v_accountant_id, 'Refund Pending Approval',   'Refund request for ₹78,000 needs your review.',                     'PAYMENT', FALSE, 'refund',  NULL, CURRENT_TIMESTAMP - INTERVAL '1 day'),
    (v_accountant_id, 'Invoice Overdue',           'Invoice INV-2026-0018 is 5 days overdue. Send reminder.',            'PAYMENT', TRUE,  'invoice', NULL, CURRENT_TIMESTAMP - INTERVAL '4 days'),
    (v_accountant_id, 'Monthly Report Ready',      'July financial report has been generated. Download from Reports.',   'INFO',    FALSE, 'report',  NULL, CURRENT_TIMESTAMP - INTERVAL '6 hours'),
    (v_accountant_id, 'Tax Filing Reminder',       'Q2 GST filing due in 15 days. Gather all invoice data.',            'INFO',    TRUE,  'system',  NULL, CURRENT_TIMESTAMP - INTERVAL '7 days'),
    (v_accountant_id, 'Transaction Alert',         'Large payment of ₹1,12,000 received for Azure Sands booking.',      'PAYMENT', FALSE, 'booking', NULL, CURRENT_TIMESTAMP - INTERVAL '10 days'),

    -- Staff notifications
    (v_staff_id, 'New Cleaning Task',           'Deep clean assigned for Whispering Valleys - Valley View Suite.',     'INFO',    FALSE, 'task',    NULL, CURRENT_TIMESTAMP - INTERVAL '4 hours'),
    (v_staff_id, 'Check-out Alert',             'Guest at Terrace Suite checking out at 11 AM. Prepare for turnover.', 'BOOKING', TRUE,  'booking', NULL, CURRENT_TIMESTAMP - INTERVAL '1 hour'),
    (v_staff2_id,'Schedule Change',             'Your shift for tomorrow changed to 09:00-17:00 (Deep Cleaning).',    'INFO',    FALSE, 'roster',  NULL, CURRENT_TIMESTAMP - INTERVAL '2 hours'),
    (v_staff_id, 'Maintenance Request',         'AC unit in Garden View Cottage needs immediate inspection.',          'SYSTEM',  FALSE, 'property', p3,  CURRENT_TIMESTAMP - INTERVAL '1 day'),
    (v_staff_id, 'Supply Low',                  'Eco-friendly cleaning supplies running low. Reorder this week.',      'INFO',    TRUE,  'system',  NULL, CURRENT_TIMESTAMP - INTERVAL '3 days'),

    -- Customer notifications
    (v_cust1_id, 'Booking Confirmed',           'Your stay at Whispering Valleys Sanctuary (Jul 15-18) is confirmed!',   'BOOKING', TRUE,  'booking', NULL, CURRENT_TIMESTAMP - INTERVAL '5 days'),
    (v_cust1_id, 'Payment Successful',          'Payment of ₹85,550 received. Invoice INV-2026-0001 generated.',         'PAYMENT', TRUE,  'booking', NULL, CURRENT_TIMESTAMP - INTERVAL '5 days'),
    (v_cust1_id, 'Concierge Update',            'Your spa booking request is being processed. We will confirm shortly.', 'BOOKING', FALSE, 'concierge', NULL, CURRENT_TIMESTAMP - INTERVAL '1 day'),
    (v_cust2_id, 'Booking Confirmed',           'Your honeymoon stay at Saffron Sun Beach House is confirmed!',          'BOOKING', TRUE,  'booking', NULL, CURRENT_TIMESTAMP - INTERVAL '7 days'),
    (v_cust2_id, 'Special Offer',               'EARLYBIRD coupon: 15% off on your next booking of ₹25,000+.',          'PROMO',   FALSE, 'coupon',  NULL, CURRENT_TIMESTAMP - INTERVAL '2 days'),
    (v_cust3_id, 'Booking Reminder',            'Your Azure Sands stay starts in 14 days. Check-in: 2 PM.',             'REMINDER', FALSE, 'booking', NULL, CURRENT_TIMESTAMP - INTERVAL '1 hour'),
    (v_cust4_id, 'Concierge Request Completed', 'Your nature trail guide is confirmed for Sep 13 at 7 AM. Meet at lobby.','BOOKING', FALSE, 'concierge', NULL, CURRENT_TIMESTAMP - INTERVAL '2 days');

    -- ==================== FAVORITES ====================
    INSERT INTO favorites (user_id, property_id, created_at)
    SELECT * FROM (VALUES
        (v_cust1_id, p2, CURRENT_TIMESTAMP - INTERVAL '30 days'),
        (v_cust1_id, p5, CURRENT_TIMESTAMP - INTERVAL '15 days'),
        (v_cust2_id, p1, CURRENT_TIMESTAMP - INTERVAL '20 days'),
        (v_cust2_id, p5, CURRENT_TIMESTAMP - INTERVAL '10 days'),
        (v_cust3_id, p2, CURRENT_TIMESTAMP - INTERVAL '25 days'),
        (v_cust3_id, p6, CURRENT_TIMESTAMP - INTERVAL '5 days'),
        (v_cust4_id, p4, CURRENT_TIMESTAMP - INTERVAL '12 days')
    ) AS f (user_id, property_id, created_at)
    WHERE NOT EXISTS (
        SELECT 1 FROM favorites WHERE user_id = f.user_id AND property_id = f.property_id
    );

    -- ==================== APPROVAL REQUESTS ====================
    INSERT INTO approval_requests (resource_type, resource_id, action, payload, requested_by, status, created_at)
    VALUES
    ('coupon',  '4', 'create',
     '{"action":"create_coupon","details":"New coupon FESTIVE25 - 25% off Diwali special","requestedBy":"Vikram Rathore"}',
     v_admin_id, 'PENDING', CURRENT_TIMESTAMP - INTERVAL '2 days'),
    ('refund',  '2', 'approve',
     '{"action":"process_refund","amount":44000,"reason":"Double booking","bookingId":"18","requestedBy":"Accountant"}',
     v_accountant_id, 'PENDING', CURRENT_TIMESTAMP - INTERVAL '1 day'),
    ('property', '6', 'update',
     '{"action":"update_pricing","details":"Increase base price for Deodar Pine Chalet peak season","requestedBy":"Vikram Rathore"}',
     v_admin_id, 'APPROVED', CURRENT_TIMESTAMP - INTERVAL '5 days'),
    ('coupon',  '5', 'create',
     '{"action":"create_coupon","details":"New coupon LOYALTY10 - Returning guest discount","requestedBy":"Vikram Rathore"}',
     v_admin_id, 'APPROVED', CURRENT_TIMESTAMP - INTERVAL '20 days'),
    ('booking', '16', 'cancel',
     '{"action":"cancel_booking","reason":"Guest requested cancellation","bookingAmount":66000,"requestedBy":"Vikram Rathore"}',
     v_admin_id, 'REJECTED', CURRENT_TIMESTAMP - INTERVAL '15 days');

    -- ==================== AUDIT LOGS ====================
    INSERT INTO audit_logs (user_id, action, entity_type, entity_id, details, ip_address, created_at)
    VALUES
    (v_super_admin_id, 'LOGIN',           'session',    NULL::bigint, '{"method":"password","ip":"192.168.1.100"}',                     '192.168.1.100', CURRENT_TIMESTAMP - INTERVAL '2 hours'),
    (v_admin_id,       'LOGIN',           'session',    NULL::bigint, '{"method":"password","ip":"192.168.1.101"}',                     '192.168.1.101', CURRENT_TIMESTAMP - INTERVAL '4 hours'),
    (v_accountant_id,  'LOGIN',           'session',    NULL::bigint, '{"method":"password","ip":"192.168.1.102"}',                     '192.168.1.102', CURRENT_TIMESTAMP - INTERVAL '3 hours'),
    (v_admin_id,       'UPDATE_BOOKING',  'booking',    NULL::bigint, '{"action":"status_change","from":"PENDING","to":"CONFIRMED"}',   '192.168.1.101', CURRENT_TIMESTAMP - INTERVAL '5 hours'),
    (v_admin_id,       'CREATE_COUPON',   'coupon',     NULL::bigint, '{"code":"FESTIVE25","discount":"25%"}',                         '192.168.1.101', CURRENT_TIMESTAMP - INTERVAL '2 days'),
    (v_super_admin_id, 'UPDATE_SETTINGS', 'settings',   NULL::bigint, '{"taxRate":18,"depositRate":30,"freeCancellationDays":7}',       '192.168.1.100', CURRENT_TIMESTAMP - INTERVAL '7 days'),
    (v_super_admin_id, 'CREATE_USER',     'user',       NULL::bigint, '{"name":"Arjun Kapoor","role":"CUSTOMER"}',                      '192.168.1.100', CURRENT_TIMESTAMP - INTERVAL '14 days'),
    (v_admin_id,       'UPDATE_PRICING',  'pricing',    NULL::bigint, '{"ruleId":1,"weekdayPrice":18000,"weekendPrice":26000}',            '192.168.1.101', CURRENT_TIMESTAMP - INTERVAL '3 days'),
    (v_accountant_id,  'PROCESS_REFUND',  'refund',     NULL::bigint, '{"amount":78000,"status":"PROCESSED","reason":"Cancellation"}',  '192.168.1.102', CURRENT_TIMESTAMP - INTERVAL '10 days'),
    (v_super_admin_id, 'APPROVE_APPROVAL','approval',   NULL::bigint, '{"approvalId":3,"resource":"property","action":"update"}',        '192.168.1.100', CURRENT_TIMESTAMP - INTERVAL '5 days'),
    (v_admin_id,       'EXPORT_REPORT',   'report',     NULL::bigint, '{"type":"revenue","format":"xlsx","from":"2026-06-01","to":"2026-06-30"}', '192.168.1.101', CURRENT_TIMESTAMP - INTERVAL '5 days'),
    (v_staff_id,       'LOGIN',           'session',    NULL::bigint, '{"method":"password","ip":"192.168.1.200"}',                     '192.168.1.200', CURRENT_TIMESTAMP - INTERVAL '6 hours'),
    (v_staff_id,       'UPDATE_TASK',     'housekeeping',NULL::bigint, '{"taskId":1,"status":"IN_PROGRESS"}',                          '192.168.1.200', CURRENT_TIMESTAMP - INTERVAL '3 hours');
END $$;

-- ============================================================================
-- 7. UPDATE APP SETTINGS with richer config
-- ============================================================================
UPDATE app_settings SET
    tax_rate = 18.00,
    deposit_rate = 30.00,
    multi_property_enabled = TRUE,
    default_currency = 'INR',
    timezone = 'Asia/Kolkata',
    free_cancellation_days = 7,
    penalty_percent_after = 50,
    no_show_penalty_percent = 100,
    active_property_id = (SELECT id FROM properties WHERE name = 'Whispering Valleys Sanctuary')
WHERE id = 1;

-- ============================================================================
-- 8. NOTIFY ANALYZER (update sequence values to avoid conflicts)
-- ============================================================================
SELECT setval('bookings_id_seq',        (SELECT COALESCE(MAX(id), 0) FROM bookings));
SELECT setval('payments_id_seq',        (SELECT COALESCE(MAX(id), 0) FROM payments));
SELECT setval('invoices_id_seq',        (SELECT COALESCE(MAX(id), 0) FROM invoices));
SELECT setval('refunds_id_seq',         (SELECT COALESCE(MAX(id), 0) FROM refunds));
SELECT setval('housekeeping_tasks_id_seq', (SELECT COALESCE(MAX(id), 0) FROM housekeeping_tasks));
SELECT setval('rosters_id_seq',         (SELECT COALESCE(MAX(id), 0) FROM rosters));
SELECT setval('notifications_id_seq',   (SELECT COALESCE(MAX(id), 0) FROM notifications));
SELECT setval('concierge_requests_id_seq', (SELECT COALESCE(MAX(id), 0) FROM concierge_requests));
SELECT setval('favorites_id_seq',       (SELECT COALESCE(MAX(id), 0) FROM favorites));
SELECT setval('approval_requests_id_seq',   (SELECT COALESCE(MAX(id), 0) FROM approval_requests));
SELECT setval('audit_logs_id_seq',      (SELECT COALESCE(MAX(id), 0) FROM audit_logs));
