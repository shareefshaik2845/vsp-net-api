-- ============================================================================
-- V6: Comprehensive demo data for Admin dashboard
--
-- Adds operational data the Admin manages day-to-day: property inventory,
-- guest bookings, pricing rules, coupons, OTA channels, calendar blocks,
-- housekeeping, staff rosters, notifications, and approval workflows.
--
-- Adds ON TOP of V5 data (no TRUNCATE — only inserts with safety guards).
-- ============================================================================

-- ============================================================================
-- 1. ADD 2 MORE PROPERTIES (admin manages 8 total)
-- ============================================================================
INSERT INTO properties (name, tagline, description, property_type, location, state, city, category, price_per_night, base_price_weekday, base_price_weekend, extra_guest_charge, cleaning_fee, max_guests, bedrooms, bathrooms, area_sqm, is_active, is_available, rating, review_count, amenities, house_rules, check_in_time, check_out_time)
SELECT * FROM (VALUES
    ('Golden Harvest Farmstead',
     'Wake up to the smell of fresh earth and blooming mustard',
     'A restored 150-year-old farmstead set amid endless mustard and lavender fields. Experience authentic village life with modern luxury — farm-to-table dining, bullock cart rides, and starlit campfires.',
     'VILLA', 'Shahpura, Rajasthan', 'Rajasthan', 'Shahpura', 'luxury',
     16000.00, 16000.00, 24000.00, 2500.00, 1800.00,
     10, 5, 4, 450.00,
     TRUE, TRUE, 4.6, 31,
     '[{"icon":"agriculture","label":"Organic Farm","category":"premium"},{"icon":"local_dining","label":"Farm-to-Table Dining","category":"dining"},{"icon":"campfire","label":"Starlit Campfire","category":"premium"},{"icon":"pool","label":"Infinity Pool","category":"premium"},{"icon":"wifi","label":"WiFi","category":"essential"},{"icon":"ac","label":"AC","category":"essential"}]',
     '["Check-in: 1:00 PM | Check-out: 11:00 AM","No smoking inside","Pets allowed on prior approval","Respect farm operations","Maximum occupancy: 10 guests"]',
     '13:00', '11:00'),
    ('Coral Cove Aqua Villa',
     'Float above a living coral reef',
     'An overwater villa perched above a private coral lagoon with a glass-floor living room, private infinity pool, and a submerged dining table surrounded by tropical fish.',
     'VILLA', 'Havelock Island, Andaman', 'Andaman & Nicobar', 'Havelock', 'beach',
     35000.00, 35000.00, 48000.00, 5000.00, 3000.00,
     6, 3, 3, 280.00,
     TRUE, TRUE, 4.9, 87,
     '[{"icon":"pool","label":"Glass-Floor Living","category":"premium"},{"icon":"anchor","label":"Private Jetty","category":"premium"},{"icon":"deck","label":"Sundeck","category":"premium"},{"icon":"restaurant","label":"Underwater Dining","category":"dining"},{"icon":"wifi","label":"Starlink WiFi","category":"essential"},{"icon":"ac","label":"AC","category":"essential"}]',
     '["Check-in: 2:00 PM | Check-out: 10:00 AM","No smoking","No single-use plastics","Reef-safe sunscreen only","Quiet hours: 9:00 PM - 7:00 AM"]',
     '14:00', '10:00')
) AS p (name, tagline, description, property_type, location, state, city, category, price_per_night, base_price_weekday, base_price_weekend, extra_guest_charge, cleaning_fee, max_guests, bedrooms, bathrooms, area_sqm, is_active, is_available, rating, review_count, amenities, house_rules, check_in_time, check_out_time)
WHERE NOT EXISTS (SELECT 1 FROM properties WHERE name = p.name);

-- Property images for new properties
INSERT INTO property_images (property_id, image_url, caption, is_primary, sort_order)
SELECT p.id, img.url, img.caption, img.is_primary, img.sort_order
FROM properties p
CROSS JOIN (VALUES
    ('https://images.unsplash.com/photo-1582268611958-ebfd161ef9cf?w=800', 'Golden Harvest - Aerial View', TRUE, 1),
    ('https://images.unsplash.com/photo-1600585154340-be6161a56a0c?w=800', 'Golden Harvest - Farm Fields', FALSE, 2),
    ('https://images.unsplash.com/photo-1615571022219-eb45cf7faa36?w=800', 'Golden Harvest - Interior', FALSE, 3)
) AS img(url, caption, is_primary, sort_order)
WHERE p.name = 'Golden Harvest Farmstead'
AND NOT EXISTS (SELECT 1 FROM property_images pi WHERE pi.property_id = p.id);

INSERT INTO property_images (property_id, image_url, caption, is_primary, sort_order)
SELECT p.id, img.url, img.caption, img.is_primary, img.sort_order
FROM properties p
CROSS JOIN (VALUES
    ('https://images.unsplash.com/photo-1571003123894-1f0594d2b5d9?w=800', 'Coral Cove - Overwater View', TRUE, 1),
    ('https://images.unsplash.com/photo-1578683010236-d716f9a3f461?w=800', 'Coral Cove - Glass Floor', FALSE, 2),
    ('https://images.unsplash.com/photo-1582719478250-c89cae4dc85b?w=800', 'Coral Cove - Infinity Pool', FALSE, 3)
) AS img(url, caption, is_primary, sort_order)
WHERE p.name = 'Coral Cove Aqua Villa'
AND NOT EXISTS (SELECT 1 FROM property_images pi WHERE pi.property_id = p.id);

-- ============================================================================
-- 2. SEASONAL PRICING RULES for new properties
-- ============================================================================
INSERT INTO pricing_rules (property_id, name, start_date, end_date, weekday_price, weekend_price, multiplier, is_active)
SELECT p.id, pr.name, pr.start_date, pr.end_date, pr.weekday_price, pr.weekend_price, pr.multiplier, pr.is_active
FROM properties p
CROSS JOIN (VALUES
    ('Summer Premium',      '04-01', '06-15', 20000.00, 30000.00, 1.25, TRUE),
    ('Monsoon Discount',    '07-01', '08-31', 12000.00, 18000.00, 0.75, TRUE),
    ('Harvest Festival',    '10-01', '11-15', 22000.00, 32000.00, 1.35, TRUE),
    ('Winter Special',      '12-01', '02-28', 18000.00, 26000.00, 1.1,  TRUE)
) AS pr(name, start_date, end_date, weekday_price, weekend_price, multiplier, is_active)
WHERE p.name IN ('Golden Harvest Farmstead', 'Coral Cove Aqua Villa')
AND NOT EXISTS (
    SELECT 1 FROM pricing_rules r
    WHERE r.property_id = p.id AND r.name = pr.name
);

-- ============================================================================
-- 3. ADDITIONAL COUPONS (admin-managed promotions)
-- ============================================================================
INSERT INTO coupons (code, description, discount_type, discount_value, min_booking_amount, max_discount, usage_limit, used_count, is_active, valid_from, valid_until)
SELECT * FROM (VALUES
    ('MONSOON30', '30% off monsoon special — beat the heat!',          'PERCENTAGE', 30.00, 25000.00, 12000.00, 30, 2, TRUE,  NOW(), NOW() + INTERVAL '90 days'),
    ('FAMILY40',  'Flat ₹4,000 off for family bookings (4+ guests)',   'FIXED',      4000.00, 40000.00, 4000.00,  20, 1, TRUE,  NOW(), NOW() + INTERVAL '120 days'),
    ('HONEYMOON', 'Complimentary candlelight dinner + ₹5,000 off',     'FIXED',      5000.00, 50000.00, 5000.00,  15, 0, TRUE,  NOW(), NOW() + INTERVAL '180 days'),
    ('LASTMIN25', '25% off on last-minute bookings (within 3 days)',   'PERCENTAGE', 25.00, 20000.00, 8000.00,   50, 7, TRUE,  NOW(), NOW() + INTERVAL '60 days'),
    ('CORPORATE', '15% off for corporate retreats (5+ rooms)',         'PERCENTAGE', 15.00, 100000.00, 25000.00, 10, 0, TRUE,  NOW(), NOW() + INTERVAL '365 days')
) AS c (code, description, discount_type, discount_value, min_booking_amount, max_discount, usage_limit, used_count, is_active, valid_from, valid_until)
WHERE NOT EXISTS (SELECT 1 FROM coupons WHERE code = c.code);

-- ============================================================================
-- 4. CALENDAR BLOCKS — admin manages availability
-- ============================================================================
INSERT INTO calendar_blocks (property_id, start_date, end_date, reason, block_type)
SELECT p.id, '2026-09-18', '2026-09-20', 'Annual pest control — villa closed', 'MAINTENANCE'
FROM properties p WHERE p.name = 'Golden Harvest Farmstead'
AND NOT EXISTS (SELECT 1 FROM calendar_blocks WHERE property_id = p.id AND reason LIKE '%pest control%');

INSERT INTO calendar_blocks (property_id, start_date, end_date, reason, block_type)
SELECT p.id, '2026-11-01', '2026-11-07', 'Deep cleaning and carpet replacement', 'MAINTENANCE'
FROM properties p WHERE p.name = 'Coral Cove Aqua Villa'
AND NOT EXISTS (SELECT 1 FROM calendar_blocks WHERE property_id = p.id AND reason LIKE '%Deep cleaning%');

INSERT INTO calendar_blocks (property_id, start_date, end_date, reason, block_type)
SELECT p.id, '2026-08-25', '2026-08-27', 'Full buyout — private corporate event', 'BLOCKED'
FROM properties p WHERE p.name = 'Azure Sands Coastal Villa'
AND NOT EXISTS (SELECT 1 FROM calendar_blocks WHERE property_id = p.id AND reason LIKE '%corporate event%');

INSERT INTO calendar_blocks (property_id, start_date, end_date, reason, block_type)
SELECT p.id, '2026-07-28', '2026-07-30', 'Pool maintenance and water treatment', 'MAINTENANCE'
FROM properties p WHERE p.name = 'Whispering Valleys Sanctuary'
AND NOT EXISTS (SELECT 1 FROM calendar_blocks WHERE property_id = p.id AND reason LIKE '%Pool maintenance%');

INSERT INTO calendar_blocks (property_id, start_date, end_date, reason, block_type)
SELECT p.id, '2026-10-10', '2026-10-14', 'Diwali celebrations — property reserved', 'BLOCKED'
FROM properties p WHERE p.name = 'Saffron Sun Beach House'
AND NOT EXISTS (SELECT 1 FROM calendar_blocks WHERE property_id = p.id AND reason LIKE '%Diwali%');

INSERT INTO calendar_blocks (property_id, start_date, end_date, reason, block_type)
SELECT p.id, '2026-08-10', '2026-08-12', 'Booking.com OTA block — channel exclusive', 'OTA_BOOKED'
FROM properties p WHERE p.name = 'Cloud-kissed Mountain Manor'
AND NOT EXISTS (SELECT 1 FROM calendar_blocks WHERE property_id = p.id AND block_type = 'OTA_BOOKED' AND reason LIKE '%Booking.com%');

-- ============================================================================
-- 5. OTA CHANNELS — connect some for realistic admin view
-- ============================================================================
UPDATE ota_configs SET
    is_connected = TRUE,
    sync_enabled = TRUE,
    last_sync_at = CURRENT_TIMESTAMP - INTERVAL '3 hours'
WHERE platform = 'AIRBNB' AND NOT is_connected;

UPDATE ota_configs SET
    is_connected = TRUE,
    sync_enabled = TRUE,
    last_sync_at = CURRENT_TIMESTAMP - INTERVAL '2 hours'
WHERE platform = 'BOOKING_COM' AND NOT is_connected;

UPDATE ota_configs SET
    is_connected = TRUE,
    sync_enabled = TRUE,
    last_sync_at = CURRENT_TIMESTAMP - INTERVAL '1 hour'
WHERE platform = 'EXPEDIA' AND NOT is_connected;

-- ============================================================================
-- 6. ADMIN-CENTRIC BOOKINGS (admin-created, walk-in, special cases)
-- ============================================================================
DO $$
DECLARE
    v_admin_id       BIGINT; v_accountant_id BIGINT; v_staff_id BIGINT; v_staff2_id BIGINT;
    v_cust1_id       BIGINT; v_cust2_id BIGINT; v_cust3_id BIGINT; v_cust4_id BIGINT; v_cust5_id BIGINT;
    p1 BIGINT; p2 BIGINT; p3 BIGINT; p4 BIGINT; p5 BIGINT; p6 BIGINT; p7 BIGINT; p8 BIGINT;
    v_deepa_id       BIGINT;
BEGIN
    SELECT id INTO v_admin_id  FROM users WHERE email = 'admin@vspnest.com';
    SELECT id INTO v_staff_id  FROM users WHERE email = 'housekeeping.staff@vspnest.com';
    SELECT id INTO v_staff2_id FROM users WHERE email = 'staff2@vspnest.com';
    SELECT id INTO v_accountant_id FROM users WHERE email = 'accountant@vspnest.com';
    SELECT id INTO v_cust1_id  FROM users WHERE email = 'ananya@rediff.com';
    SELECT id INTO v_cust2_id  FROM users WHERE email = 'arjun@example.com';
    SELECT id INTO v_cust3_id  FROM users WHERE email = 'meera@example.com';
    SELECT id INTO v_cust4_id  FROM users WHERE email = 'rahul@example.com';
    SELECT id INTO v_cust5_id  FROM users WHERE email = 'deepa@example.com';
    SELECT id INTO v_deepa_id  FROM users WHERE email = 'deepa@example.com';

    SELECT id INTO p1 FROM properties WHERE name = 'Whispering Valleys Sanctuary';
    SELECT id INTO p2 FROM properties WHERE name = 'Azure Sands Coastal Villa';
    SELECT id INTO p3 FROM properties WHERE name = 'Cloud-kissed Mountain Manor';
    SELECT id INTO p4 FROM properties WHERE name = 'Forest Glade Wilderness Retreat';
    SELECT id INTO p5 FROM properties WHERE name = 'Saffron Sun Beach House';
    SELECT id INTO p6 FROM properties WHERE name = 'Deodar Pine Chalet';
    SELECT id INTO p7 FROM properties WHERE name = 'Golden Harvest Farmstead';
    SELECT id INTO p8 FROM properties WHERE name = 'Coral Cove Aqua Villa';

    -- Admin-created bookings (admin creates bookings on behalf of walk-in guests)
    INSERT INTO bookings (user_id, property_id, check_in_date, check_out_date, guests_count, total_amount, status, special_requests, discount_amount, created_at, updated_at)
    SELECT * FROM (VALUES
        (v_cust5_id, p7, '2026-07-22'::date, '2026-07-25'::date, 8, 72000.00, 'CHECKED_IN',  'Family reunion — arrange traditional Rajasthani dinner', 4000, CURRENT_TIMESTAMP - INTERVAL '5 days', CURRENT_TIMESTAMP - INTERVAL '1 day'),
        (v_cust3_id, p8, '2026-08-05'::date, '2026-08-08'::date, 2, 144000.00, 'CONFIRMED',  'Anniversary celebration — glass floor dinner setup', 0,  CURRENT_TIMESTAMP - INTERVAL '10 days', CURRENT_TIMESTAMP - INTERVAL '10 days'),
        (v_cust4_id, p5, '2026-09-25'::date, '2026-09-28'::date, 4, 96000.00, 'CONFIRMED',   'Birthday surprise — cake and decorations', 5000,     CURRENT_TIMESTAMP - INTERVAL '15 days', CURRENT_TIMESTAMP - INTERVAL '15 days'),
        (v_cust2_id, p6, '2026-08-18'::date, '2026-08-20'::date, 2, 42000.00, 'CHECKED_OUT', 'Couple retreat — fireplace and hiking', 0,           CURRENT_TIMESTAMP - INTERVAL '20 days', CURRENT_TIMESTAMP - INTERVAL '18 days'),
        (v_cust1_id, p4, '2026-09-05'::date, '2026-09-07'::date, 2, 28000.00, 'PENDING',     'Eco-retreat — need vegan meal options', 0,           CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '2 days'),
        (v_deepa_id, p3, '2026-08-28'::date, '2026-08-30'::date, 2, 36000.00, 'PENDING',     'Workation — need desk setup and strong WiFi', 0,      CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '1 day'),
        (v_cust5_id, p2, '2026-08-12'::date, '2026-08-14'::date, 4, 52000.00, 'CANCELLED',   'Weather concerns — cyclone watch', 0,                CURRENT_TIMESTAMP - INTERVAL '7 days', CURRENT_TIMESTAMP - INTERVAL '3 days'),
        (v_cust3_id, p1, '2026-07-30'::date, '2026-08-01'::date, 2, 44000.00, 'CANCELLED',   'Flight cancelled due to strike', 0,                  CURRENT_TIMESTAMP - INTERVAL '4 days', CURRENT_TIMESTAMP - INTERVAL '2 days')
    ) AS b(user_id, property_id, check_in_date, check_out_date, guests_count, total_amount, status, special_requests, discount_amount, created_at, updated_at)
    WHERE NOT EXISTS (
        SELECT 1 FROM bookings bk
        WHERE bk.user_id = b.user_id AND bk.property_id = b.property_id
          AND bk.check_in_date = b.check_in_date::date
    );

    -- Payments for new bookings
    INSERT INTO payments (booking_id, user_id, amount, payment_method, payment_status, transaction_id, paid_at, created_at, updated_at)
    SELECT b.id, b.user_id,
        CASE WHEN b.status = 'CANCELLED' THEN ROUND(b.total_amount * 0.3, 2) ELSE b.total_amount END,
        CASE (b.id::int % 3)
            WHEN 0 THEN 'creditCard' WHEN 1 THEN 'upi' ELSE 'netBanking'
        END,
        CASE
            WHEN b.status = 'REFUNDED' THEN 'REFUNDED'
            WHEN b.status = 'CANCELLED' THEN 'REFUNDED'
            WHEN b.status = 'PENDING' THEN 'PENDING'
            ELSE 'COMPLETED'
        END,
        'TXN-' || LPAD((b.id + 200)::text, 6, '0'),
        CASE WHEN b.status NOT IN ('PENDING','CANCELLED') THEN b.created_at + INTERVAL '30 minutes' ELSE NULL END,
        b.created_at, b.created_at
    FROM bookings b
    WHERE b.id > (SELECT COALESCE(MAX(id), 0) - 8 FROM bookings)
      AND NOT EXISTS (SELECT 1 FROM payments p WHERE p.booking_id = b.id);

    -- Invoices for new bookings
    INSERT INTO invoices (booking_id, user_id, invoice_number, subtotal, tax_amount, discount_amount, total_amount, status, due_date, paid_at, notes, created_at, updated_at)
    SELECT b.id, b.user_id,
        'INV-2026-' || LPAD(b.id::text, 4, '0'),
        ROUND(b.total_amount / 1.18, 2),
        ROUND(b.total_amount - ROUND(b.total_amount / 1.18, 2), 2),
        b.discount_amount,
        b.total_amount,
        CASE
            WHEN b.status = 'REFUNDED' THEN 'REFUNDED'
            WHEN b.status = 'CANCELLED' THEN 'CANCELLED'
            WHEN b.status = 'CHECKED_IN' THEN 'SENT'
            WHEN b.status = 'CHECKED_OUT' THEN 'PAID'
            WHEN b.status = 'CONFIRMED' THEN 'SENT'
            WHEN b.status = 'PENDING' THEN 'DRAFT'
        END,
        b.check_in_date - INTERVAL '1 day',
        CASE WHEN b.status IN ('CHECKED_OUT','CHECKED_IN') THEN b.updated_at ELSE NULL END,
        CASE WHEN b.status IN ('CANCELLED','REFUNDED') THEN 'Walk-in booking cancelled' ELSE NULL END,
        b.created_at, b.updated_at
    FROM bookings b
    WHERE b.id > (SELECT COALESCE(MAX(id), 0) - 8 FROM bookings)
      AND NOT EXISTS (SELECT 1 FROM invoices i WHERE i.booking_id = b.id);

    -- ============================================================================
    -- 7. EXTRA HOUSEKEEPING TASKS
    -- ============================================================================
    INSERT INTO housekeeping_tasks (property_id, assigned_to, task_type, status, priority, scheduled_date, notes, completed_at, created_at, updated_at)
    SELECT * FROM (VALUES
        (p7, v_staff_id,  'DEEP_CLEAN', 'IN_PROGRESS', 'HIGH',   CURRENT_DATE, 'Post-harvest deep clean of farmstay kitchen and dining hall.', NULL, CURRENT_TIMESTAMP - INTERVAL '4 hours', CURRENT_TIMESTAMP),
        (p8, v_staff2_id, 'INSPECTION', 'PENDING',     'URGENT', CURRENT_DATE, 'VIP pre-arrival inspection for Coral Cove — check glass floor, pool chemistry.', NULL, CURRENT_TIMESTAMP - INTERVAL '2 hours', CURRENT_TIMESTAMP),
        (p5, v_staff_id,  'CLEANING',   'PENDING',     'MEDIUM', CURRENT_DATE, 'Guest checked out early. Quick turnaround for afternoon check-in.', NULL, CURRENT_TIMESTAMP - INTERVAL '1 hour', CURRENT_TIMESTAMP),
        (p2, v_staff2_id, 'LINEN_CHANGE','PENDING',    'MEDIUM', CURRENT_DATE, 'Weekly linen change for Azure Sands — use premium cotton set.', NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
        (p6, v_staff_id,  'RESTOCK',    'PENDING',     'LOW',    CURRENT_DATE, 'Restock pantry, firewood, and spa amenities.', NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
        (p3, v_staff_id,  'MAINTENANCE','PENDING',     'LOW',    CURRENT_DATE + 1, 'Fireplace flue cleaning and chimney sweep before winter season.', NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
        (p7, v_staff2_id, 'CLEANING',   'COMPLETED',   'MEDIUM', CURRENT_DATE - 1, 'Pre-arrival cleaning for Harvest Farmstead family booking.', CURRENT_TIMESTAMP - INTERVAL '20 hours', CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '20 hours'),
        (p8, v_staff_id,  'CLEANING',   'COMPLETED',   'HIGH',   CURRENT_DATE - 2, 'Post-stay cleaning after honeymoon guests — restock minibar.', CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '4 days', CURRENT_TIMESTAMP - INTERVAL '2 days'),
        (p4, v_staff2_id, 'DEEP_CLEAN', 'COMPLETED',   'LOW',    CURRENT_DATE - 3, 'Forest Glade monsoon deep clean — checked for damp, mildew.', CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '5 days', CURRENT_TIMESTAMP - INTERVAL '3 days')
    ) AS t(property_id, assigned_to, task_type, status, priority, scheduled_date, notes, completed_at, created_at, updated_at)
    WHERE NOT EXISTS (SELECT 1 FROM housekeeping_tasks h WHERE h.property_id = t.property_id AND h.task_type = t.task_type AND h.scheduled_date = t.scheduled_date::date);

    -- ============================================================================
    -- 8. STAFF ROSTERS (extended)
    -- ============================================================================
    INSERT INTO rosters (user_id, shift_date, start_time, end_time, role_duty, notes, created_at, updated_at)
    SELECT * FROM (VALUES
        (v_staff_id,  CURRENT_DATE,     '06:00'::time, '14:00'::time, 'Early Morning Detail',   'Pre-breakfast room checks and public area refresh.', CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '1 day'),
        (v_staff2_id, CURRENT_DATE,     '14:00'::time, '22:00'::time, 'Afternoon Operations',   'Check-in support, turndown service, evening rounds.', CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '1 day'),
        (v_staff_id,  CURRENT_DATE + 1, '08:00'::time, '16:00'::time, 'Standard Housekeeping',  'Focus on checked-out rooms: Valley View, Terrace Suite.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
        (v_staff2_id, CURRENT_DATE + 1, '09:00'::time, '17:00'::time, 'Deep Cleaning Rotation', 'Weekly deep clean of Golden Harvest and Saffron Sun.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
        (v_staff_id,  CURRENT_DATE + 2, '07:00'::time, '15:00'::time, 'Morning Inspections',    'Pre-arrival checks for 4 incoming bookings this weekend.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
        (v_staff2_id, CURRENT_DATE + 2, '15:00'::time, '23:00'::time, 'Late Shift',              'Evening turndown and guest request fulfilment.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
    ) AS r(user_id, shift_date, start_time, end_time, role_duty, notes, created_at, updated_at)
    WHERE NOT EXISTS (SELECT 1 FROM rosters ro WHERE ro.user_id = r.user_id AND ro.shift_date = r.shift_date::date AND ro.start_time = r.start_time::time);

    -- ============================================================================
    -- 9. ADMIN NOTIFICATIONS
    -- ============================================================================
    INSERT INTO notifications (user_id, title, message, type, is_read, reference_type, reference_id, created_at)
    SELECT * FROM (VALUES
        (v_admin_id, 'New Walk-in Booking',         'Deepa Krishnan checked in at Golden Harvest Farmstead (8 guests, 3 nights).',                            'BOOKING', FALSE, 'booking', NULL, CURRENT_TIMESTAMP - INTERVAL '4 hours'),
        (v_admin_id, 'OTA Sync Complete',           'Airbnb calendar synced successfully. 2 new reservations imported.',                                         'SYSTEM',  TRUE,  'ota',     NULL, CURRENT_TIMESTAMP - INTERVAL '6 hours'),
        (v_admin_id, 'Booking.com Alert',            'Booking.com Pending — overwater villa Coral Cove has 5 enquiries awaiting response.',                       'BOOKING', FALSE, 'ota',     NULL, CURRENT_TIMESTAMP - INTERVAL '2 hours'),
        (v_admin_id, 'Housekeeping Bottleneck',      'Deep clean queue has 3 pending tasks. Consider assigning additional staff for tomorrow.',                    'SYSTEM',  FALSE, 'task',    NULL, CURRENT_TIMESTAMP - INTERVAL '30 minutes'),
        (v_admin_id, 'Peak Season Alert',            'November occupancy at 82%. Consider releasing dynamic pricing rules.',                                       'INFO',    FALSE, 'pricing', NULL, CURRENT_TIMESTAMP - INTERVAL '1 day'),
        (v_admin_id, 'Coupon Performance Report',    'LOYALTY10 redeemed 12 times this month. Revenue impact: +₹2.4L. Keep active.',                                'INFO',    TRUE,  'coupon',  NULL, CURRENT_TIMESTAMP - INTERVAL '3 days'),
        (v_admin_id, 'Low Inventory Warning',         'Golden Harvest Farmstead has 1 room left for Oct 10-14 (Diwali).',                                         'SYSTEM',  FALSE, 'property', p7, CURRENT_TIMESTAMP - INTERVAL '5 hours'),
        (v_admin_id, 'Staff Clock-in Reminder',      'Suresh Patel has not clocked in. Scheduled shift started 30 mins ago.',                                      'INFO',    FALSE, 'staff',   NULL, CURRENT_TIMESTAMP - INTERVAL '30 minutes'),
        (v_admin_id, 'Payment Follow-up Required',   'Booking #25 (Rahul Nair — Deodar Pine) payment pending for 2 days. Send reminder.',                          'PAYMENT', FALSE, 'booking', NULL, CURRENT_TIMESTAMP - INTERVAL '1 day'),
        (v_admin_id, 'Applause Notice',               'Azure Sands Coastal Villa received a 5-star review from guest Meera Iyer! "Absolutely magical stay."',     'INFO',    TRUE,  'property', p2, CURRENT_TIMESTAMP - INTERVAL '2 days'),
        (v_admin_id, 'Maintenance Report',           'AC unit in Villa 3 (Whispering Valleys) serviced and back online.',                                          'SYSTEM',  TRUE,  'property', p1, CURRENT_TIMESTAMP - INTERVAL '12 hours'),
        (v_admin_id, 'Pricing Rule Expiry',          'Summer Premium rule for Golden Harvest expires in 7 days. Create off-season replacement?',                   'INFO',    FALSE, 'pricing', NULL, CURRENT_TIMESTAMP - INTERVAL '1 day'),
        (v_admin_id, 'Refund Requested',             'Arjun Kapoor requested cancellation refund of ₹15,600 for walk-in booking. Review needed.',                  'PAYMENT', FALSE, 'refund',  NULL, CURRENT_TIMESTAMP - INTERVAL '3 hours')
    ) AS n(user_id, title, message, type, is_read, reference_type, reference_id, created_at)
    WHERE NOT EXISTS (SELECT 1 FROM notifications nt WHERE nt.user_id = n.user_id AND nt.title = n.title);

    -- ============================================================================
    -- 10. CONCIERGE REQUESTS (admin manages concierge)
    -- ============================================================================
    INSERT INTO concierge_requests (user_id, booking_id, request_type, description, status, preferred_date_time, created_at, updated_at)
    SELECT v_deepa_id, b.id, 'DINING', 'Arrange a farm-to-table dinner for 8 people on Jul 23 evening with Rajasthani folk music', 'IN_PROGRESS',
           '2026-07-23T19:30:00Z', CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '1 day'
    FROM bookings b WHERE b.user_id = v_deepa_id AND b.property_id = p7 AND b.status = 'CHECKED_IN'
    AND NOT EXISTS (SELECT 1 FROM concierge_requests c WHERE c.booking_id = b.id AND c.request_type = 'DINING')
    LIMIT 1;

    INSERT INTO concierge_requests (user_id, booking_id, request_type, description, status, preferred_date_time, created_at, updated_at)
    SELECT v_cust3_id, b.id, 'SPA', 'Book underwater spa session — couples massage with coral reef view', 'PENDING',
           '2026-08-06T11:00:00Z', CURRENT_TIMESTAMP - INTERVAL '8 days', CURRENT_TIMESTAMP - INTERVAL '8 days'
    FROM bookings b WHERE b.user_id = v_cust3_id AND b.property_id = p8 AND b.status = 'CONFIRMED'
    AND NOT EXISTS (SELECT 1 FROM concierge_requests c WHERE c.booking_id = b.id AND c.request_type = 'SPA')
    LIMIT 1;

    INSERT INTO concierge_requests (user_id, booking_id, request_type, description, status, preferred_date_time, created_at, updated_at)
    SELECT v_cust5_id, b.id, 'TRANSPORT', 'Arrange round-trip airport transfer from Jaipur to Shahpura for 8 guests', 'CANCELLED',
           '2026-07-22T12:00:00Z', CURRENT_TIMESTAMP - INTERVAL '4 days', CURRENT_TIMESTAMP - INTERVAL '3 days'
    FROM bookings b WHERE b.user_id = v_cust5_id AND b.property_id = p7 AND b.check_in_date = '2026-07-22'
    AND NOT EXISTS (SELECT 1 FROM concierge_requests c WHERE c.booking_id = b.id AND c.request_type = 'TRANSPORT')
    LIMIT 1;

    INSERT INTO concierge_requests (user_id, booking_id, request_type, description, status, preferred_date_time, created_at, updated_at)
    SELECT v_cust4_id, b.id, 'ACTIVITY', 'Book a guided bird-watching walk and photography tour for Sep 26 morning', 'PENDING',
           '2026-09-26T06:00:00Z', CURRENT_TIMESTAMP - INTERVAL '12 days', CURRENT_TIMESTAMP - INTERVAL '12 days'
    FROM bookings b WHERE b.user_id = v_cust4_id AND b.property_id = p5 AND b.status = 'CONFIRMED'
    AND NOT EXISTS (SELECT 1 FROM concierge_requests c WHERE c.booking_id = b.id AND c.request_type = 'ACTIVITY')
    LIMIT 1;

    -- ============================================================================
    -- 11. APPROVAL REQUESTS (admin initiates, super admin approves)
    -- ============================================================================
    INSERT INTO approval_requests (resource_type, resource_id, action, payload, requested_by, status, created_at)
    SELECT * FROM (VALUES
        ('pricing', '7', 'update',
         '{"action":"update_pricing_rule","ruleName":"Harvest Festival","property":"Golden Harvest Farmstead","newWeekday":22000,"newWeekend":32000,"requestedBy":"Vikram Rathore"}',
         v_admin_id, 'PENDING', CURRENT_TIMESTAMP - INTERVAL '1 day'),
        ('property', '5', 'update',
         '{"action":"update_property_amenities","property":"Saffron Sun Beach House","details":"Add EV charging station and solar panels","requestedBy":"Vikram Rathore"}',
         v_admin_id, 'PENDING', CURRENT_TIMESTAMP - INTERVAL '12 hours'),
        ('booking', '22', 'refund',
         '{"action":"process_partial_refund","bookingId":"22","amount":15600,"reason":"Weather cancellation — guest requested 30% refund","requestedBy":"Vikram Rathore"}',
         v_admin_id, 'PENDING', CURRENT_TIMESTAMP - INTERVAL '3 hours'),
        ('coupon', '11', 'activate',
         '{"action":"activate_coupon","code":"MONSOON30","details":"Approve monsoon promotional campaign","requestedBy":"Vikram Rathore","budget":360000}',
         v_admin_id, 'PENDING', CURRENT_TIMESTAMP - INTERVAL '2 days'),
        ('ota', '1', 'update',
         '{"action":"enable_ota_channel","platform":"VRBO","details":"Integrate VRBO for Coral Cove and Azure Sands only","requestedBy":"Vikram Rathore"}',
         v_admin_id, 'APPROVED', CURRENT_TIMESTAMP - INTERVAL '10 days'),
        ('staff', '10', 'create',
         '{"action":"hire_staff","name":"Lakshmi Devi","role":"STAFF","department":"Housekeeping","salary":18000,"requestedBy":"Vikram Rathore"}',
         v_admin_id, 'APPROVED', CURRENT_TIMESTAMP - INTERVAL '30 days')
    ) AS ar(resource_type, resource_id, action, payload, requested_by, status, created_at)
    WHERE NOT EXISTS (SELECT 1 FROM approval_requests a WHERE a.resource_type = ar.resource_type AND a.resource_id = ar.resource_id AND a.action LIKE ar.action);

    -- ============================================================================
    -- 12. AUDIT LOGS — admin actions
    -- ============================================================================
    INSERT INTO audit_logs (user_id, action, entity_type, entity_id, details, ip_address, created_at)
    SELECT * FROM (VALUES
        (v_admin_id, 'LOGIN',             'session',    NULL::bigint, '{"method":"password","ip":"10.0.1.50","device":"Chrome/Windows"}',              '10.0.1.50', CURRENT_TIMESTAMP - INTERVAL '5 hours'),
        (v_admin_id, 'CREATE_BOOKING',    'booking',    NULL::bigint, '{"guest":"Deepa Krishnan","property":"Golden Harvest Farmstead","nights":3,"amount":72000}', '10.0.1.50', CURRENT_TIMESTAMP - INTERVAL '5 hours'),
        (v_admin_id, 'UPDATE_BOOKING',    'booking',    NULL::bigint, '{"action":"status_change","from":"PENDING","to":"CONFIRMED","bookingId":"21"}', '10.0.1.50', CURRENT_TIMESTAMP - INTERVAL '8 hours'),
        (v_admin_id, 'CREATE_COUPON',     'coupon',     NULL::bigint, '{"code":"MONSOON30","type":"PERCENTAGE","value":30,"usageLimit":30}',           '10.0.1.50', CURRENT_TIMESTAMP - INTERVAL '3 days'),
        (v_admin_id, 'CREATE_COUPON',     'coupon',     NULL::bigint, '{"code":"FAMILY40","type":"FIXED","value":4000,"usageLimit":20}',               '10.0.1.50', CURRENT_TIMESTAMP - INTERVAL '7 days'),
        (v_admin_id, 'UPDATE_PRICING',    'pricing',    NULL::bigint, '{"ruleId":7,"name":"Summer Premium","weekdayPrice":20000,"weekendPrice":30000,"property":"Golden Harvest"}', '10.0.1.50', CURRENT_TIMESTAMP - INTERVAL '14 days'),
        (v_admin_id, 'SYNC_OTA',          'ota',        NULL::bigint, '{"platform":"AIRBNB","status":"success","imported":2,"exported":5}',             '10.0.1.50', CURRENT_TIMESTAMP - INTERVAL '6 hours'),
        (v_admin_id, 'BLOCK_CALENDAR',    'calendar',   NULL::bigint, '{"property":"Azure Sands","start":"2026-08-25","end":"2026-08-27","reason":"Corporate buyout"}', '10.0.1.50', CURRENT_TIMESTAMP - INTERVAL '3 days'),
        (v_admin_id, 'UPDATE_ROOM_STATUS','rooms',      NULL::bigint, '{"roomId":"3F","property":"Whispering Valleys","status":"OCCUPIED","guest":"Ananya Sharma"}', '10.0.1.50', CURRENT_TIMESTAMP - INTERVAL '2 days'),
        (v_admin_id, 'ASSIGN_TASK',       'housekeeping', NULL::bigint, '{"taskId":13,"staff":"Rohit Verma","task":"Deep Clean","priority":"HIGH","property":"Golden Harvest"}', '10.0.1.50', CURRENT_TIMESTAMP - INTERVAL '4 hours'),
        (v_admin_id, 'UPDATE_ROSTER',     'roster',     NULL::bigint, '{"staff":"Suresh Patel","date":"2026-07-09","shift":"14:00-22:00","notes":"Afternoon ops"}', '10.0.1.50', CURRENT_TIMESTAMP - INTERVAL '1 day'),
        (v_admin_id, 'APPROVE_REQUEST',   'approval',   NULL::bigint, '{"approvalId":7,"resource":"ota","action":"enable_vrbo","decision":"approved"}', '10.0.1.50', CURRENT_TIMESTAMP - INTERVAL '10 days'),
        (v_admin_id, 'EXPORT_REPORT',     'report',     NULL::bigint, '{"type":"occupancy","format":"pdf","month":"July","year":2026}',                 '10.0.1.50', CURRENT_TIMESTAMP - INTERVAL '2 days'),
        (v_admin_id, 'LOGOUT',            'session',    NULL::bigint, '{"method":"manual","sessionDuration":"4h32m"}',                                 '10.0.1.50', CURRENT_TIMESTAMP - INTERVAL '30 minutes')
    ) AS al(user_id, action, entity_type, entity_id, details, ip_address, created_at)
    WHERE NOT EXISTS (SELECT 1 FROM audit_logs a WHERE a.user_id = al.user_id AND a.action = al.action AND a.created_at = al.created_at::timestamp);

    -- ============================================================================
    -- 13. FAVORITES — add for new properties
    -- ============================================================================
    INSERT INTO favorites (user_id, property_id, created_at)
    SELECT * FROM (VALUES
        (v_cust1_id, p7, CURRENT_TIMESTAMP - INTERVAL '5 days'),
        (v_cust2_id, p8, CURRENT_TIMESTAMP - INTERVAL '3 days'),
        (v_cust3_id, p7, CURRENT_TIMESTAMP - INTERVAL '7 days'),
        (v_cust4_id, p8, CURRENT_TIMESTAMP - INTERVAL '2 days'),
        (v_cust5_id, p7, CURRENT_TIMESTAMP - INTERVAL '4 days'),
        (v_deepa_id, p3, CURRENT_TIMESTAMP - INTERVAL '1 day')
    ) AS f(user_id, property_id, created_at)
    WHERE NOT EXISTS (SELECT 1 FROM favorites fav WHERE fav.user_id = f.user_id AND fav.property_id = f.property_id);

END $$;
