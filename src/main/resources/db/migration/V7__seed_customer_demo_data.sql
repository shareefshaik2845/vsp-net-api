-- ============================================================================
-- V7: Comprehensive demo data for Customer dashboard
--
-- Customer-facing data: personal bookings, payment history, invoices,
-- notifications, favorites, concierge requests, and discoverable properties.
--
-- Adds ON TOP of V5+V6 data (no TRUNCATE — only inserts with safety guards).
-- ============================================================================

-- ============================================================================
-- 1. ADD MORE CUSTOMER ACCOUNTS
-- ============================================================================
INSERT INTO users (email, password, name, phone, role, is_active)
SELECT * FROM (VALUES
    ('priya.sharma@example.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Priya Sharma',     '+91 98765 01111', 'CUSTOMER', TRUE),
    ('amit.patel@example.com',   '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Amit Patel',       '+91 98765 02222', 'CUSTOMER', TRUE),
    ('neha.gupta@example.com',   '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Neha Gupta',       '+91 98765 03333', 'CUSTOMER', TRUE),
    ('vikram.singh@example.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Vikram Singh',     '+91 98765 04444', 'CUSTOMER', TRUE),
    ('kavita.reddy@example.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Kavita Reddy',     '+91 98765 05555', 'CUSTOMER', TRUE),
    ('rohan.das@example.com',    '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Rohan Das',        '+91 98765 06666', 'CUSTOMER', TRUE),
    ('sneha.walia@example.com',  '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Sneha Walia',      '+91 98765 07777', 'CUSTOMER', TRUE),
    ('manoj.tiwari@example.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Manoj Tiwari',     '+91 98765 08888', 'CUSTOMER', TRUE)
) AS u (email, password, name, phone, role, is_active)
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email = u.email);

-- ============================================================================
-- 2. CUSTOMER BOOKINGS — past, present, future, cancelled
-- ============================================================================
DO $$
DECLARE
    v_c1 BIGINT; v_c2 BIGINT; v_c3 BIGINT; v_c4 BIGINT; v_c5 BIGINT; v_c6 BIGINT; v_c7 BIGINT; v_c8 BIGINT;
    v_cust_ananya BIGINT; v_cust_arjun BIGINT; v_cust_meera BIGINT; v_cust_rahul BIGINT; v_cust_deepa BIGINT;
    p1 BIGINT; p2 BIGINT; p3 BIGINT; p4 BIGINT; p5 BIGINT; p6 BIGINT; p7 BIGINT; p8 BIGINT;
BEGIN
    SELECT id INTO v_cust_ananya FROM users WHERE email = 'ananya@rediff.com';
    SELECT id INTO v_cust_arjun  FROM users WHERE email = 'arjun@example.com';
    SELECT id INTO v_cust_meera  FROM users WHERE email = 'meera@example.com';
    SELECT id INTO v_cust_rahul  FROM users WHERE email = 'rahul@example.com';
    SELECT id INTO v_cust_deepa  FROM users WHERE email = 'deepa@example.com';
    SELECT id INTO v_c1 FROM users WHERE email = 'priya.sharma@example.com';
    SELECT id INTO v_c2 FROM users WHERE email = 'amit.patel@example.com';
    SELECT id INTO v_c3 FROM users WHERE email = 'neha.gupta@example.com';
    SELECT id INTO v_c4 FROM users WHERE email = 'vikram.singh@example.com';
    SELECT id INTO v_c5 FROM users WHERE email = 'kavita.reddy@example.com';
    SELECT id INTO v_c6 FROM users WHERE email = 'rohan.das@example.com';
    SELECT id INTO v_c7 FROM users WHERE email = 'sneha.walia@example.com';
    SELECT id INTO v_c8 FROM users WHERE email = 'manoj.tiwari@example.com';

    SELECT id INTO p1 FROM properties WHERE name = 'Whispering Valleys Sanctuary';
    SELECT id INTO p2 FROM properties WHERE name = 'Azure Sands Coastal Villa';
    SELECT id INTO p3 FROM properties WHERE name = 'Cloud-kissed Mountain Manor';
    SELECT id INTO p4 FROM properties WHERE name = 'Forest Glade Wilderness Retreat';
    SELECT id INTO p5 FROM properties WHERE name = 'Saffron Sun Beach House';
    SELECT id INTO p6 FROM properties WHERE name = 'Deodar Pine Chalet';
    SELECT id INTO p7 FROM properties WHERE name = 'Golden Harvest Farmstead';
    SELECT id INTO p8 FROM properties WHERE name = 'Coral Cove Aqua Villa';

    -- ==================== PREVIOUS STAYS (past bookings) ====================
    INSERT INTO bookings (user_id, property_id, check_in_date, check_out_date, guests_count, total_amount, status, special_requests, discount_amount, created_at, updated_at)
    SELECT * FROM (VALUES
        (v_c1, p1, '2026-03-10'::date, '2026-03-13'::date, 2, 45000.00, 'CHECKED_OUT', 'Anniversary trip — thank you for the flowers!', 0, '2026-02-20T10:00:00Z'::timestamp, '2026-03-13T11:00:00Z'::timestamp),
        (v_c1, p4, '2026-01-15'::date, '2026-01-17'::date, 2, 18000.00, 'CHECKED_OUT', 'New Year retreat — loved the treehouse!', 0, '2025-12-20T08:00:00Z'::timestamp, '2026-01-17T10:00:00Z'::timestamp),
        (v_c1, p5, '2026-05-20'::date, '2026-05-23'::date, 4, 96000.00, 'CHECKED_OUT', 'Family vacation — kids loved the pool', 5000, '2026-04-10T12:00:00Z'::timestamp, '2026-05-23T10:00:00Z'::timestamp),
        (v_c2, p2, '2026-02-14'::date, '2026-02-16'::date, 2, 52000.00, 'CHECKED_OUT', 'Valentine''s surprise — beach dinner setup', 0, '2026-01-20T09:00:00Z'::timestamp, '2026-02-16T11:00:00Z'::timestamp),
        (v_c2, p7, '2026-04-05'::date, '2026-04-07'::date, 4, 48000.00, 'CHECKED_OUT', 'Weekend getaway with friends', 0, '2026-03-15T14:00:00Z'::timestamp, '2026-04-07T10:00:00Z'::timestamp),
        (v_c3, p3, '2026-03-20'::date, '2026-03-23'::date, 2, 54000.00, 'CHECKED_OUT', 'Birthday trip — fireplace was magical', 5400, '2026-02-25T11:00:00Z'::timestamp, '2026-03-23T10:00:00Z'::timestamp),
        (v_c3, p6, '2026-05-10'::date, '2026-05-12'::date, 2, 28000.00, 'CHECKED_OUT', 'Peaceful weekend — exactly what I needed', 0, '2026-04-15T08:00:00Z'::timestamp, '2026-05-12T10:00:00Z'::timestamp),
        (v_c4, p1, '2026-04-18'::date, '2026-04-20'::date, 4, 44000.00, 'CHECKED_OUT', 'Family gathering — great hospitality', 0, '2026-03-25T15:00:00Z'::timestamp, '2026-04-20T11:00:00Z'::timestamp),
        (v_c4, p8, '2026-05-25'::date, '2026-05-28'::date, 2, 144000.00, 'CHECKED_OUT', 'Honeymoon — absolutely breathtaking!', 0, '2026-04-20T10:00:00Z'::timestamp, '2026-05-28T10:00:00Z'::timestamp),
        (v_c5, p4, '2026-02-01'::date, '2026-02-03'::date, 2, 18000.00, 'CHECKED_OUT', 'Nature escape — saw amazing birds', 0, '2026-01-10T09:00:00Z'::timestamp, '2026-02-03T11:00:00Z'::timestamp),
        (v_c6, p5, '2026-04-10'::date, '2026-04-13'::date, 3, 72000.00, 'CHECKED_OUT', 'Friend''s bachelor party', 4000, '2026-03-10T14:00:00Z'::timestamp, '2026-04-13T10:00:00Z'::timestamp),
        (v_c7, p2, '2026-05-05'::date, '2026-05-07'::date, 2, 36000.00, 'CHECKED_OUT', 'Solo trip — very relaxing', 0, '2026-04-15T08:00:00Z'::timestamp, '2026-05-07T11:00:00Z'::timestamp),
        (v_c8, p7, '2026-03-01'::date, '2026-03-04'::date, 6, 72000.00, 'CHECKED_OUT', 'Family reunion — farm tour was highlight', 4000, '2026-02-01T10:00:00Z'::timestamp, '2026-03-04T10:00:00Z'::timestamp)
    ) AS b(user_id, property_id, check_in_date, check_out_date, guests_count, total_amount, status, special_requests, discount_amount, created_at, updated_at)
    WHERE NOT EXISTS (
        SELECT 1 FROM bookings bk
        WHERE bk.user_id = b.user_id AND bk.property_id = b.property_id
          AND bk.check_in_date = b.check_in_date::date
          AND bk.status = 'CHECKED_OUT'
    );

    -- ==================== UPCOMING BOOKINGS (confirmed future) ====================
    INSERT INTO bookings (user_id, property_id, check_in_date, check_out_date, guests_count, total_amount, status, special_requests, discount_amount, created_at, updated_at)
    SELECT * FROM (VALUES
        (v_c1, p7, '2026-08-15'::date, '2026-08-18'::date, 4, 72000.00, 'CONFIRMED', 'Harvest festival visit — bring camera!', 0, CURRENT_TIMESTAMP - INTERVAL '5 days', CURRENT_TIMESTAMP - INTERVAL '5 days'),
        (v_c2, p8, '2026-09-10'::date, '2026-09-14'::date, 2, 192000.00, 'CONFIRMED', 'Honeymoon — glass floor room preferred', 0, CURRENT_TIMESTAMP - INTERVAL '10 days', CURRENT_TIMESTAMP - INTERVAL '10 days'),
        (v_c3, p5, '2026-10-05'::date, '2026-10-07'::date, 2, 64000.00, 'CONFIRMED', 'Diwali getaway — need balcony for lights', 6400, CURRENT_TIMESTAMP - INTERVAL '15 days', CURRENT_TIMESTAMP - INTERVAL '15 days'),
        (v_c4, p7, '2026-11-10'::date, '2026-11-13'::date, 6, 72000.00, 'CONFIRMED', 'Family Diwali celebration', 4000, CURRENT_TIMESTAMP - INTERVAL '20 days', CURRENT_TIMESTAMP - INTERVAL '20 days'),
        (v_c5, p6, '2026-08-22'::date, '2026-08-24'::date, 2, 42000.00, 'CONFIRMED', 'Birthday weekend — fireplace please', 0, CURRENT_TIMESTAMP - INTERVAL '7 days', CURRENT_TIMESTAMP - INTERVAL '7 days'),
        (v_c6, p1, '2026-09-18'::date, '2026-09-21'::date, 4, 66000.00, 'CONFIRMED', 'Friends reunion — pool party', 0, CURRENT_TIMESTAMP - INTERVAL '12 days', CURRENT_TIMESTAMP - INTERVAL '12 days'),
        (v_c7, p3, '2026-10-20'::date, '2026-10-22'::date, 2, 36000.00, 'CONFIRMED', 'Workation — need desk and good WiFi', 0, CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '3 days'),
        (v_c8, p4, '2026-08-28'::date, '2026-08-30'::date, 2, 28000.00, 'CONFIRMED', 'Nature photography trip', 0, CURRENT_TIMESTAMP - INTERVAL '6 days', CURRENT_TIMESTAMP - INTERVAL '6 days'),
        (v_c1, p2, '2026-12-20'::date, '2026-12-24'::date, 4, 156000.00, 'CONFIRMED', 'Christmas family vacation — full decorations', 10000, CURRENT_TIMESTAMP - INTERVAL '30 days', CURRENT_TIMESTAMP - INTERVAL '30 days'),
        (v_c3, p8, '2026-11-25'::date, '2026-11-28'::date, 2, 144000.00, 'CONFIRMED', 'Anniversary trip', 0, CURRENT_TIMESTAMP - INTERVAL '14 days', CURRENT_TIMESTAMP - INTERVAL '14 days')
    ) AS b(user_id, property_id, check_in_date, check_out_date, guests_count, total_amount, status, special_requests, discount_amount, created_at, updated_at)
    WHERE NOT EXISTS (
        SELECT 1 FROM bookings bk
        WHERE bk.user_id = b.user_id AND bk.property_id = b.property_id
          AND bk.check_in_date = b.check_in_date::date
          AND bk.status = 'CONFIRMED'
    );

    -- ==================== CANCELLED BOOKINGS ====================
    INSERT INTO bookings (user_id, property_id, check_in_date, check_out_date, guests_count, total_amount, status, special_requests, discount_amount, created_at, updated_at)
    SELECT * FROM (VALUES
        (v_c2, p1, '2026-06-10'::date, '2026-06-12'::date, 2, 30000.00, 'CANCELLED', 'Emergency — had to cancel last minute', 0, '2026-05-10T10:00:00Z'::timestamp, '2026-06-05T08:00:00Z'::timestamp),
        (v_c4, p5, '2026-07-01'::date, '2026-07-04'::date, 2, 72000.00, 'CANCELLED', 'Visa issues — couldn''t travel', 0, '2026-05-20T12:00:00Z'::timestamp, '2026-06-25T09:00:00Z'::timestamp),
        (v_c5, p2, '2026-06-20'::date, '2026-06-22'::date, 2, 36000.00, 'CANCELLED', 'Medical emergency in family', 0, '2026-05-25T14:00:00Z'::timestamp, '2026-06-15T10:00:00Z'::timestamp),
        (v_c6, p7, '2026-07-15'::date, '2026-07-17'::date, 4, 32000.00, 'CANCELLED', 'Changed travel plans — going abroad', 0, '2026-06-01T09:00:00Z'::timestamp, '2026-07-01T11:00:00Z'::timestamp),
        (v_c8, p3, '2026-05-30'::date, '2026-06-01'::date, 2, 24000.00, 'CANCELLED', 'Flight cancelled by airline', 0, '2026-04-25T08:00:00Z'::timestamp, '2026-05-28T12:00:00Z'::timestamp)
    ) AS b(user_id, property_id, check_in_date, check_out_date, guests_count, total_amount, status, special_requests, discount_amount, created_at, updated_at)
    WHERE NOT EXISTS (
        SELECT 1 FROM bookings bk
        WHERE bk.user_id = b.user_id AND bk.property_id = b.property_id
          AND bk.check_in_date = b.check_in_date::date
          AND bk.status = 'CANCELLED'
    );

    -- ==================== PENDING BOOKINGS (awaiting payment) ====================
    INSERT INTO bookings (user_id, property_id, check_in_date, check_out_date, guests_count, total_amount, status, special_requests, discount_amount, created_at, updated_at)
    SELECT * FROM (VALUES
        (v_c1, p8, '2026-10-15'::date, '2026-10-18'::date, 2, 144000.00, 'PENDING', 'Checking dates — will confirm soon', 0, CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '1 day'),
        (v_c5, p1, '2026-09-05'::date, '2026-09-07'::date, 2, 30000.00, 'PENDING', 'Need vegetarian meal options', 0, CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '2 days'),
        (v_c6, p5, '2026-11-15'::date, '2026-11-17'::date, 2, 48000.00, 'PENDING', NULL, 0, CURRENT_TIMESTAMP - INTERVAL '12 hours', CURRENT_TIMESTAMP - INTERVAL '12 hours'),
        (v_c7, p4, '2026-12-05'::date, '2026-12-07'::date, 2, 18000.00, 'PENDING', NULL, 0, CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '3 days'),
        (v_c8, p2, '2026-11-01'::date, '2026-11-03'::date, 4, 52000.00, 'PENDING', 'Poolside barbecue on Nov 2', 0, CURRENT_TIMESTAMP - INTERVAL '6 hours', CURRENT_TIMESTAMP - INTERVAL '6 hours'),
        (v_c3, p7, '2026-12-12'::date, '2026-12-14'::date, 2, 32000.00, 'PENDING', 'Shopping cart — planning ahead', 0, CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '2 days')
    ) AS b(user_id, property_id, check_in_date, check_out_date, guests_count, total_amount, status, special_requests, discount_amount, created_at, updated_at)
    WHERE NOT EXISTS (
        SELECT 1 FROM bookings bk
        WHERE bk.user_id = b.user_id AND bk.property_id = b.property_id
          AND bk.check_in_date = b.check_in_date::date
          AND bk.status = 'PENDING'
    );

    -- ==================== PAYMENTS ====================
    INSERT INTO payments (booking_id, user_id, amount, payment_method, payment_status, transaction_id, paid_at, created_at, updated_at)
    SELECT b.id, b.user_id,
        CASE WHEN b.status = 'CANCELLED' THEN ROUND(b.total_amount * 0.3, 2) ELSE b.total_amount END,
        CASE (ROW_NUMBER() OVER (ORDER BY b.id) % 4)
            WHEN 0 THEN 'creditCard' WHEN 1 THEN 'upi' WHEN 2 THEN 'netBanking' ELSE 'creditCard'
        END,
        CASE
            WHEN b.status = 'REFUNDED' THEN 'REFUNDED'
            WHEN b.status = 'CANCELLED' THEN 'REFUNDED'
            WHEN b.status = 'PENDING' THEN 'PENDING'
            ELSE 'COMPLETED'
        END,
        'TXN-' || LPAD((b.id + 300)::text, 6, '0'),
        CASE WHEN b.status NOT IN ('PENDING','CANCELLED') THEN b.created_at + INTERVAL '30 minutes' ELSE NULL END,
        b.created_at, b.created_at
    FROM bookings b
    WHERE NOT EXISTS (SELECT 1 FROM payments p WHERE p.booking_id = b.id);

    -- ==================== INVOICES ====================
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
        CASE WHEN b.status IN ('CHECKED_OUT','CHECKED_IN','REFUNDED') THEN b.updated_at ELSE NULL END,
        CASE WHEN b.status IN ('CANCELLED','REFUNDED') THEN 'Auto-cancelled — no charge' ELSE NULL END,
        b.created_at, b.updated_at
    FROM bookings b
    WHERE NOT EXISTS (SELECT 1 FROM invoices i WHERE i.booking_id = b.id);

    -- ==================== REFUNDS for cancelled bookings ====================
    INSERT INTO refunds (booking_id, user_id, processed_by, amount, reason, status, processed_at, created_at, updated_at)
    SELECT b.id, b.user_id,
        (SELECT id FROM users WHERE email = 'accountant@vspnest.com'),
        ROUND(b.total_amount * 0.7, 2),
        'Partial refund after cancellation — ' || COALESCE(b.special_requests, 'no reason specified'),
        'PROCESSED',
        b.updated_at,
        b.created_at + INTERVAL '1 day',
        b.created_at + INTERVAL '1 day'
    FROM bookings b
    WHERE b.status = 'CANCELLED'
      AND NOT EXISTS (SELECT 1 FROM refunds r WHERE r.booking_id = b.id);

    -- ==================== CUSTOMER NOTIFICATIONS ====================
    INSERT INTO notifications (user_id, title, message, type, is_read, reference_type, reference_id, created_at)
    SELECT * FROM (VALUES
        -- Priya Sharma (v_c1)
        ((SELECT id FROM users WHERE email = 'priya.sharma@example.com'), 'Welcome to VSP Nest!',       'Your account is ready. Start exploring our resorts!', 'INFO', TRUE, 'system', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '60 days'),
        ((SELECT id FROM users WHERE email = 'priya.sharma@example.com'), 'Booking Confirmed',           'Whispering Valleys Sanctuary (Aug 15-18) is confirmed!', 'BOOKING', TRUE, 'booking', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '5 days'),
        ((SELECT id FROM users WHERE email = 'priya.sharma@example.com'), 'Payment Successful',          'Payment of ₹72,000 for Golden Harvest Farmstead received.', 'PAYMENT', TRUE, 'payment', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '5 days'),
        ((SELECT id FROM users WHERE email = 'priya.sharma@example.com'), 'Harvest Festival Alert',      'Golden Harvest Farmstead has special events during your stay!', 'INFO', FALSE, 'property', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '1 day'),
        ((SELECT id FROM users WHERE email = 'priya.sharma@example.com'), 'Christmas Booking Confirmed', 'Azure Sands Coastal Villa (Dec 20-24) confirmed!', 'BOOKING', FALSE, 'booking', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '30 days'),
        ((SELECT id FROM users WHERE email = 'priya.sharma@example.com'), 'Review Request',              'How was your stay at Forest Glade Wilderness Retreat?', 'INFO', FALSE, 'booking', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '5 days'),
        ((SELECT id FROM users WHERE email = 'priya.sharma@example.com'), 'Special Offer: MONSOON30',    '30% off on monsoon bookings! Escape the heat.', 'PROMO', FALSE, 'coupon', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '2 days'),
        ((SELECT id FROM users WHERE email = 'priya.sharma@example.com'), 'Concierge Available',         'Need anything for your upcoming stay? We are here to help!', 'INFO', FALSE, 'concierge', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '3 days'),

        -- Amit Patel (v_c2)
        ((SELECT id FROM users WHERE email = 'amit.patel@example.com'), 'Honeymoon Package Upgrade',     'Complimentary candlelight dinner and spa session included!', 'INFO', TRUE, 'booking', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '10 days'),
        ((SELECT id FROM users WHERE email = 'amit.patel@example.com'), 'Booking Confirmed',             'Coral Cove Aqua Villa (Sep 10-14) — get ready for paradise!', 'BOOKING', FALSE, 'booking', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '10 days'),
        ((SELECT id FROM users WHERE email = 'amit.patel@example.com'), 'Weather Update: Andaman',       'Sunny skies expected during your stay at Coral Cove.', 'INFO', FALSE, 'booking', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '1 day'),
        ((SELECT id FROM users WHERE email = 'amit.patel@example.com'), 'Trip Memory',                   'Your Valentine''s stay at Azure Sands — here''s a photo album!', 'INFO', TRUE, 'booking', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '60 days'),

        -- Neha Gupta (v_c3)
        ((SELECT id FROM users WHERE email = 'neha.gupta@example.com'), 'Booking Confirmed',             'Saffron Sun Beach House (Oct 5-7) — Diwali special!', 'BOOKING', FALSE, 'booking', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '15 days'),
        ((SELECT id FROM users WHERE email = 'neha.gupta@example.com'), 'Anniversary Surprise',          'Coral Cove Aqua Villa (Nov 25-28) — cake and flowers arranged!', 'INFO', TRUE, 'booking', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '14 days'),
        ((SELECT id FROM users WHERE email = 'neha.gupta@example.com'), 'Coupon Available',              'LOYALTY10: 10% off your next booking as a returning guest!', 'PROMO', FALSE, 'coupon', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '7 days'),
        ((SELECT id FROM users WHERE email = 'neha.gupta@example.com'), 'Review Request',                'You stayed at Cloud-kissed Mountain Manor — share your experience!', 'INFO', TRUE, 'booking', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '45 days'),

        -- Vikram Singh (v_c4)
        ((SELECT id FROM users WHERE email = 'vikram.singh@example.com'), 'Honeymoon Memories',           'Coral Cove — your honeymoon album is ready! Share with family.', 'INFO', TRUE, 'booking', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '30 days'),
        ((SELECT id FROM users WHERE email = 'vikram.singh@example.com'), 'Booking Confirmed',           'Golden Harvest Farmstead (Nov 10-13) — Diwali with family!', 'BOOKING', FALSE, 'booking', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '20 days'),
        ((SELECT id FROM users WHERE email = 'vikram.singh@example.com'), 'Payment Due Reminder',        'Your booking for Golden Harvest Farmstead needs confirmation.', 'PAYMENT', TRUE, 'booking', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '2 days'),
        ((SELECT id FROM users WHERE email = 'vikram.singh@example.com'), 'Cancellation Confirmed',      'Saffron Sun Beach House cancellation processed. Refund initiated.', 'BOOKING', TRUE, 'booking', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '14 days'),

        -- Kavita Reddy (v_c5)
        ((SELECT id FROM users WHERE email = 'kavita.reddy@example.com'), 'Booking Confirmed',           'Deodar Pine Chalet (Aug 22-24) — fireplace ready for you!', 'BOOKING', FALSE, 'booking', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '7 days'),
        ((SELECT id FROM users WHERE email = 'kavita.reddy@example.com'), 'Nature Trail Guide',          'Bird watching guide available at Forest Glade. Book now!', 'INFO', FALSE, 'concierge', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '60 days'),
        ((SELECT id FROM users WHERE email = 'kavita.reddy@example.com'), 'Refund Processed',            'Refund of ₹25,200 for Azure Sands cancellation processed.', 'PAYMENT', TRUE, 'refund', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '25 days'),

        -- Rohan Das (v_c6)
        ((SELECT id FROM users WHERE email = 'rohan.das@example.com'), 'Booking Confirmed',              'Whispering Valleys Sanctuary (Sep 18-21) — pool party!', 'BOOKING', FALSE, 'booking', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '12 days'),
        ((SELECT id FROM users WHERE email = 'rohan.das@example.com'), 'Bachelor Party Tips',            'Poolside barbecue, bonfire, and spa — we have it all planned!', 'INFO', FALSE, 'concierge', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '60 days'),
        ((SELECT id FROM users WHERE email = 'rohan.das@example.com'), 'Cancellation Processed',         'Golden Harvest booking cancelled. Refund of ₹22,400 initiated.', 'BOOKING', TRUE, 'booking', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '10 days'),

        -- Sneha Walia (v_c7)
        ((SELECT id FROM users WHERE email = 'sneha.walia@example.com'), 'Booking Confirmed',            'Cloud-kissed Mountain Manor (Oct 20-22) — workation mode!', 'BOOKING', FALSE, 'booking', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '3 days'),
        ((SELECT id FROM users WHERE email = 'sneha.walia@example.com'), 'Solo Traveler Guide',          'Check out our curated solo travel experiences!', 'INFO', FALSE, 'system', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '30 days'),
        ((SELECT id FROM users WHERE email = 'sneha.walia@example.com'), 'Weekend Getaway Idea',         'Forest Glade Wilderness Retreat — 2 nights from ₹18,000 only!', 'PROMO', TRUE, 'property', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '15 days'),

        -- Manoj Tiwari (v_c8)
        ((SELECT id FROM users WHERE email = 'manoj.tiwari@example.com'), 'Welcome to VSP Nest!',        'Explore India''s most beautiful resorts. Book your first stay!', 'INFO', TRUE, 'system', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '45 days'),
        ((SELECT id FROM users WHERE email = 'manoj.tiwari@example.com'), 'Booking Confirmed',           'Forest Glade Wilderness Retreat (Aug 28-30) confirmed!', 'BOOKING', FALSE, 'booking', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '6 days'),
        ((SELECT id FROM users WHERE email = 'manoj.tiwari@example.com'), 'Flight Cancelled Alert',      'We noticed your earlier flight cancellation. Book with peace of mind!', 'INFO', TRUE, 'booking', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '20 days'),
        ((SELECT id FROM users WHERE email = 'manoj.tiwari@example.com'), 'Photography Guide',           'Best sunrise spots near Forest Glade for your photography trip!', 'INFO', FALSE, 'concierge', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '3 days'),

        -- Ananya Sharma (existing customer — more notifications)
        ((SELECT id FROM users WHERE email = 'ananya@rediff.com'), 'Weekend Flash Sale!',                'Get 25% off on all properties booked within 48 hours!', 'PROMO', FALSE, 'coupon', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '1 day'),
        ((SELECT id FROM users WHERE email = 'ananya@rediff.com'), 'Concierge Request Update',          'Your spa booking at Whispering Valleys is confirmed for Jul 16!', 'BOOKING', FALSE, 'concierge', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '2 days'),
        ((SELECT id FROM users WHERE email = 'ananya@rediff.com'), 'Check-in Reminder',                 'You check in tomorrow at Whispering Valleys Sanctuary at 2 PM!', 'REMINDER', FALSE, 'booking', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '6 hours'),

        -- Arjun Kapoor (existing customer)
        ((SELECT id FROM users WHERE email = 'arjun@example.com'), 'Honeymoon Countdown',               'Your Saffron Sun Beach House stay starts in 10 days!', 'REMINDER', FALSE, 'booking', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '2 days'),
        ((SELECT id FROM users WHERE email = 'arjun@example.com'), 'Underwater Dining Experience',      'Book the glass-floor dinner table for a magical evening!', 'INFO', FALSE, 'concierge', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '5 days'),

        -- Meera Iyer (existing customer)
        ((SELECT id FROM users WHERE email = 'meera@example.com'), 'Booking Reminder',                  'Azure Sands Coastal Villa — check-in in 14 days!', 'REMINDER', TRUE, 'booking', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '7 days'),
        ((SELECT id FROM users WHERE email = 'meera@example.com'), 'Anniversary Planning',              'Coral Cove Aqua Villa (Nov 25) — expect a cake and flowers!', 'INFO', FALSE, 'booking', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '14 days'),

        -- Rahul Nair (existing customer)
        ((SELECT id FROM users WHERE email = 'rahul@example.com'), 'Weekend Plan Confirmed',            'Deodar Pine Chalet — hiking trails and fireplace await!', 'BOOKING', TRUE, 'booking', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '20 days'),
        ((SELECT id FROM users WHERE email = 'rahul@example.com'), 'Bird Watching Guide',               'Early morning guided tour available. 6 AM meet at lobby.', 'INFO', FALSE, 'concierge', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '50 days'),

        -- Deepa Krishnan (existing customer)
        ((SELECT id FROM users WHERE email = 'deepa@example.com'), 'Farm Experience',                   'Golden Harvest Farmstead — bullock cart ride and pottery workshop!', 'INFO', TRUE, 'property', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '3 days'),
        ((SELECT id FROM users WHERE email = 'deepa@example.com'), 'Check-out Reminder',                'Check out tomorrow at 11 AM. Need luggage assistance?', 'REMINDER', FALSE, 'booking', NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '12 hours')
    ) AS n(user_id, title, message, type, is_read, reference_type, reference_id, created_at)
    WHERE NOT EXISTS (SELECT 1 FROM notifications nt WHERE nt.user_id = n.user_id AND nt.title = n.title AND nt.created_at = n.created_at::timestamp);

    -- ==================== CUSTOMER FAVORITES ====================
    INSERT INTO favorites (user_id, property_id, created_at)
    SELECT * FROM (VALUES
        ((SELECT id FROM users WHERE email = 'priya.sharma@example.com'),  (SELECT id FROM properties WHERE name = 'Whispering Valleys Sanctuary'), CURRENT_TIMESTAMP - INTERVAL '10 days'),
        ((SELECT id FROM users WHERE email = 'priya.sharma@example.com'),  (SELECT id FROM properties WHERE name = 'Coral Cove Aqua Villa'),      CURRENT_TIMESTAMP - INTERVAL '5 days'),
        ((SELECT id FROM users WHERE email = 'amit.patel@example.com'),    (SELECT id FROM properties WHERE name = 'Coral Cove Aqua Villa'),      CURRENT_TIMESTAMP - INTERVAL '8 days'),
        ((SELECT id FROM users WHERE email = 'amit.patel@example.com'),    (SELECT id FROM properties WHERE name = 'Saffron Sun Beach House'),    CURRENT_TIMESTAMP - INTERVAL '3 days'),
        ((SELECT id FROM users WHERE email = 'neha.gupta@example.com'),    (SELECT id FROM properties WHERE name = 'Saffron Sun Beach House'),    CURRENT_TIMESTAMP - INTERVAL '12 days'),
        ((SELECT id FROM users WHERE email = 'neha.gupta@example.com'),    (SELECT id FROM properties WHERE name = 'Coral Cove Aqua Villa'),      CURRENT_TIMESTAMP - INTERVAL '7 days'),
        ((SELECT id FROM users WHERE email = 'neha.gupta@example.com'),    (SELECT id FROM properties WHERE name = 'Deodar Pine Chalet'),         CURRENT_TIMESTAMP - INTERVAL '2 days'),
        ((SELECT id FROM users WHERE email = 'vikram.singh@example.com'),  (SELECT id FROM properties WHERE name = 'Golden Harvest Farmstead'),  CURRENT_TIMESTAMP - INTERVAL '15 days'),
        ((SELECT id FROM users WHERE email = 'kavita.reddy@example.com'),  (SELECT id FROM properties WHERE name = 'Deodar Pine Chalet'),        CURRENT_TIMESTAMP - INTERVAL '6 days'),
        ((SELECT id FROM users WHERE email = 'rohan.das@example.com'),     (SELECT id FROM properties WHERE name = 'Whispering Valleys Sanctuary'), CURRENT_TIMESTAMP - INTERVAL '4 days'),
        ((SELECT id FROM users WHERE email = 'sneha.walia@example.com'),   (SELECT id FROM properties WHERE name = 'Cloud-kissed Mountain Manor'), CURRENT_TIMESTAMP - INTERVAL '9 days'),
        ((SELECT id FROM users WHERE email = 'sneha.walia@example.com'),   (SELECT id FROM properties WHERE name = 'Forest Glade Wilderness Retreat'), CURRENT_TIMESTAMP - INTERVAL '1 day'),
        ((SELECT id FROM users WHERE email = 'manoj.tiwari@example.com'),  (SELECT id FROM properties WHERE name = 'Forest Glade Wilderness Retreat'), CURRENT_TIMESTAMP - INTERVAL '5 days'),
        ((SELECT id FROM users WHERE email = 'ananya@rediff.com'),         (SELECT id FROM properties WHERE name = 'Azure Sands Coastal Villa'),  CURRENT_TIMESTAMP - INTERVAL '20 days'),
        ((SELECT id FROM users WHERE email = 'arjun@example.com'),         (SELECT id FROM properties WHERE name = 'Coral Cove Aqua Villa'),      CURRENT_TIMESTAMP - INTERVAL '10 days'),
        ((SELECT id FROM users WHERE email = 'meera@example.com'),         (SELECT id FROM properties WHERE name = 'Azure Sands Coastal Villa'),  CURRENT_TIMESTAMP - INTERVAL '15 days'),
        ((SELECT id FROM users WHERE email = 'rahul@example.com'),         (SELECT id FROM properties WHERE name = 'Deodar Pine Chalet'),         CURRENT_TIMESTAMP - INTERVAL '8 days'),
        ((SELECT id FROM users WHERE email = 'deepa@example.com'),         (SELECT id FROM properties WHERE name = 'Golden Harvest Farmstead'),  CURRENT_TIMESTAMP - INTERVAL '4 days')
    ) AS f(user_id, property_id, created_at)
    WHERE NOT EXISTS (SELECT 1 FROM favorites fav WHERE fav.user_id = f.user_id AND fav.property_id = f.property_id);

    -- ==================== CONCIERGE REQUESTS ====================
    INSERT INTO concierge_requests (user_id, booking_id, request_type, description, status, preferred_date_time, created_at, updated_at)
    SELECT * FROM (VALUES
        ((SELECT id FROM users WHERE email = 'priya.sharma@example.com'), NULL::bigint, 'SPA', 'Book Ayurvedic massage for 2 on Aug 16 afternoon', 'PENDING',
         '2026-08-16T15:00:00Z'::timestamp, CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '3 days'),
        ((SELECT id FROM users WHERE email = 'amit.patel@example.com'),  NULL::bigint, 'DINING', 'Arrange candlelight dinner on the deck for Sep 11 evening', 'PENDING',
         '2026-09-11T19:00:00Z'::timestamp, CURRENT_TIMESTAMP - INTERVAL '8 days', CURRENT_TIMESTAMP - INTERVAL '8 days'),
        ((SELECT id FROM users WHERE email = 'neha.gupta@example.com'),  NULL::bigint, 'TRANSPORT', 'Need airport pickup from Trivandrum on Oct 5 at 12 PM', 'PENDING',
         '2026-10-05T12:00:00Z'::timestamp, CURRENT_TIMESTAMP - INTERVAL '12 days', CURRENT_TIMESTAMP - INTERVAL '12 days'),
        ((SELECT id FROM users WHERE email = 'vikram.singh@example.com'), NULL::bigint, 'OTHER', 'Arrange Diwali pooja items and decorations in the room', 'PENDING',
         '2026-11-10T18:00:00Z'::timestamp, CURRENT_TIMESTAMP - INTERVAL '18 days', CURRENT_TIMESTAMP - INTERVAL '18 days'),
        ((SELECT id FROM users WHERE email = 'kavita.reddy@example.com'), NULL::bigint, 'ACTIVITY', 'Book a guided trek to nearby waterfall on Aug 23 morning', 'PENDING',
         '2026-08-23T06:00:00Z'::timestamp, CURRENT_TIMESTAMP - INTERVAL '5 days', CURRENT_TIMESTAMP - INTERVAL '5 days'),
        ((SELECT id FROM users WHERE email = 'rohan.das@example.com'),   NULL::bigint, 'DINING', 'Arrange poolside barbecue for 4 people on Sep 19 evening', 'PENDING',
         '2026-09-19T19:30:00Z'::timestamp, CURRENT_TIMESTAMP - INTERVAL '10 days', CURRENT_TIMESTAMP - INTERVAL '10 days'),
        ((SELECT id FROM users WHERE email = 'sneha.walia@example.com'), NULL::bigint, 'OTHER', 'Need a quiet desk with good natural light for work', 'COMPLETED',
         '2026-10-20T09:00:00Z'::timestamp, CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '1 day'),
        ((SELECT id FROM users WHERE email = 'manoj.tiwari@example.com'), NULL::bigint, 'ACTIVITY', 'Book sunrise photography guide at Forest Glade', 'PENDING',
         '2026-08-29T05:30:00Z'::timestamp, CURRENT_TIMESTAMP - INTERVAL '4 days', CURRENT_TIMESTAMP - INTERVAL '4 days'),
        ((SELECT id FROM users WHERE email = 'ananya@rediff.com'),       NULL::bigint, 'DINING', 'Private dinner on the valley view deck with traditional music', 'COMPLETED',
         '2026-07-16T19:30:00Z'::timestamp, CURRENT_TIMESTAMP - INTERVAL '10 days', CURRENT_TIMESTAMP - INTERVAL '8 days'),
        ((SELECT id FROM users WHERE email = 'arjun@example.com'),      NULL::bigint, 'SPA', 'Couples spa session with underwater view at Coral Cove', 'PENDING',
         '2026-09-12T10:00:00Z'::timestamp, CURRENT_TIMESTAMP - INTERVAL '7 days', CURRENT_TIMESTAMP - INTERVAL '7 days'),
        ((SELECT id FROM users WHERE email = 'meera@example.com'),      NULL::bigint, 'TRANSPORT', 'Arrange taxi from Madgaon station to Azure Sands on Aug 20', 'PENDING',
         '2026-08-20T14:00:00Z'::timestamp, CURRENT_TIMESTAMP - INTERVAL '10 days', CURRENT_TIMESTAMP - INTERVAL '10 days'),
        ((SELECT id FROM users WHERE email = 'deepa@example.com'),      NULL::bigint, 'ACTIVITY', 'Book pottery workshop and farm tour for the family', 'COMPLETED',
         '2026-07-23T10:00:00Z'::timestamp, CURRENT_TIMESTAMP - INTERVAL '5 days', CURRENT_TIMESTAMP - INTERVAL '3 days')
    ) AS cr(user_id, booking_id, request_type, description, status, preferred_date_time, created_at, updated_at)
    WHERE NOT EXISTS (SELECT 1 FROM concierge_requests c WHERE c.user_id = cr.user_id AND c.request_type = cr.request_type AND c.description = cr.description);

END $$;

