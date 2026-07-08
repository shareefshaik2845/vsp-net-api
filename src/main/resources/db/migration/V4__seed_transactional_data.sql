-- Seed transactional data for all roles
-- Truncate existing data first to ensure clean seed (safe for development)
TRUNCATE TABLE concierge_requests, payments, invoices, refunds, housekeeping_tasks, rosters, notifications, bookings RESTART IDENTITY CASCADE;

-- ==================== Bookings ====================
INSERT INTO bookings (id, user_id, property_id, check_in_date, check_out_date, guests_count, total_amount, status, discount_amount, created_at, updated_at)
VALUES
(1,  6, 1, '2026-07-15', '2026-07-18', 2,  85550.00, 'CONFIRMED',  0,     '2026-07-10T08:00:00Z', '2026-07-10T08:00:00Z'),
(2,  6, 1, '2026-07-20', '2026-07-22', 2,  53690.00, 'CONFIRMED',  0,     '2026-07-12T14:00:00Z', '2026-07-12T14:00:00Z'),
(3,  6, 1, '2026-07-25', '2026-07-28', 2,  68204.00, 'CONFIRMED',  5700,  '2026-07-04T15:00:00Z', '2026-07-04T15:00:00Z'),
(4,  6, 2, '2026-08-01', '2026-08-05', 4, 112000.00, 'CONFIRMED',  5600,  '2026-07-05T10:30:00Z', '2026-07-05T10:30:00Z'),
(5,  6, 2, '2026-05-01', '2026-05-04', 3,  78000.00, 'CANCELLED',  0,     '2026-04-20T09:00:00Z', '2026-04-20T09:00:00Z'),
(6,  6, 1, '2026-07-20', '2026-07-22', 2,  44000.00, 'PENDING',    0,     '2026-06-15T11:00:00Z', '2026-06-15T11:00:00Z'),
(7,  6, 3, '2026-06-10', '2026-06-14', 2,  72000.00, 'CONFIRMED',  7200,  '2026-05-20T08:00:00Z', '2026-05-20T08:00:00Z'),
(8,  6, 2, '2026-07-05', '2026-07-07', 2,  56000.00, 'CHECKED_OUT', 0,    '2026-07-01T10:00:00Z', '2026-07-01T10:00:00Z'),
(9,  6, 1, '2026-07-06', '2026-07-07', 2,  54000.00, 'CHECKED_OUT', 0,    '2026-07-02T09:00:00Z', '2026-07-02T09:00:00Z');

SELECT setval('bookings_id_seq', 9);

-- ==================== Payments ====================
INSERT INTO payments (id, booking_id, user_id, amount, payment_method, payment_status, transaction_id, paid_at, created_at, updated_at)
VALUES
(1, 1, 6, 85550.00,  'creditCard',  'COMPLETED', 'TXN-100001', '2026-07-10T08:30:00Z', '2026-07-10T08:00:00Z', '2026-07-10T08:00:00Z'),
(2, 2, 6, 16107.00,  'upi',         'COMPLETED', 'TXN-100002', '2026-07-12T14:15:00Z', '2026-07-12T14:00:00Z', '2026-07-12T14:00:00Z'),
(3, 3, 6, 68204.00,  'upi',         'COMPLETED', 'TXN-100003', '2026-07-04T15:30:00Z', '2026-07-04T15:00:00Z', '2026-07-04T15:00:00Z'),
(4, 4, 6, 112000.00, 'creditCard',  'COMPLETED', 'TXN-100004', '2026-07-05T11:00:00Z', '2026-07-05T10:30:00Z', '2026-07-05T10:30:00Z'),
(5, 5, 6, 78000.00,  'netBanking',  'REFUNDED',  'TXN-100005', '2026-04-20T09:30:00Z', '2026-04-20T09:00:00Z', '2026-04-20T09:00:00Z'),
(6, 6, 6, 13200.00,  'upi',         'PENDING',   'TXN-100006', NULL,                     '2026-06-15T11:00:00Z', '2026-06-15T11:00:00Z'),
(7, 7, 6, 72000.00,  'netBanking',  'COMPLETED', 'TXN-100007', '2026-05-20T08:30:00Z', '2026-05-20T08:00:00Z', '2026-05-20T08:00:00Z'),
(8, 8, 6, 37583.00,  'creditCard',  'PARTIALLY_REFUNDED', 'TXN-100008', '2026-07-01T12:00:00Z', '2026-07-01T10:00:00Z', '2026-07-01T10:00:00Z'),
(9, 9, 6, 54000.00,  'upi',         'COMPLETED', 'TXN-100009', '2026-07-02T10:00:00Z', '2026-07-02T09:00:00Z', '2026-07-02T09:00:00Z');

SELECT setval('payments_id_seq', 9);

-- ==================== Invoices ====================
INSERT INTO invoices (id, booking_id, user_id, invoice_number, subtotal, tax_amount, discount_amount, total_amount, status, due_date, paid_at, notes, created_at, updated_at)
VALUES
(1, 1, 6, 'INV-2026-001', 72500.00, 13050.00, 0,     85550.00,  'PAID',     '2026-07-14', '2026-07-10T08:30:00Z', NULL,                        '2026-07-10T08:00:00Z', '2026-07-10T08:00:00Z'),
(2, 2, 6, 'INV-2026-002', 45500.00,  8190.00, 0,     53690.00,  'PAID',     '2026-07-19', '2026-07-12T14:15:00Z', NULL,                        '2026-07-12T14:00:00Z', '2026-07-12T14:00:00Z'),
(3, 4, 6, 'INV-2026-003', 96000.00, 17280.00, 5600, 107680.00,  'PAID',     '2026-07-31', '2026-07-05T11:00:00Z', NULL,                        '2026-07-05T10:30:00Z', '2026-07-05T10:30:00Z'),
(4, 3, 6, 'INV-2026-004', 63500.00, 10404.00, 5700,  68204.00,  'PAID',     '2026-07-24', '2026-07-04T15:30:00Z', NULL,                        '2026-07-04T15:00:00Z', '2026-07-04T15:00:00Z'),
(5, 7, 6, 'INV-2026-005', 61000.00, 10980.00, 7200,  64780.00,  'PAID',     '2026-06-09', '2026-05-20T08:30:00Z', NULL,                        '2026-05-20T08:00:00Z', '2026-05-20T08:00:00Z'),
(6, 8, 6, 'INV-2026-006', 47500.00,  8550.00, 0,     56050.00,  'PAID',     '2026-07-04', '2026-07-01T12:00:00Z', 'Partial refund processed',  '2026-07-01T10:00:00Z', '2026-07-01T10:00:00Z');

SELECT setval('invoices_id_seq', 6);

-- ==================== Refunds ====================
INSERT INTO refunds (id, booking_id, user_id, processed_by, amount, reason, status, processed_at, created_at, updated_at)
VALUES
(1, 5, 6, 5, 78000.00, 'Guest requested cancellation due to travel issues', 'PROCESSED', '2026-04-25T10:00:00Z', '2026-04-20T09:00:00Z', '2026-04-25T10:00:00Z'),
(2, 6, 6, NULL, 44000.00, 'Double booking - guest selected another property', 'PENDING', NULL, '2026-06-15T11:00:00Z', '2026-06-15T11:00:00Z');

SELECT setval('refunds_id_seq', 2);

-- ==================== Housekeeping Tasks ====================
INSERT INTO housekeeping_tasks (id, property_id, assigned_to, task_type, status, priority, scheduled_date, notes, completed_at, created_at, updated_at)
VALUES
(1, 1, 4, 'CLEANING',    'PENDING',     'HIGH',   '2026-07-07', 'Deep clean requested - guest checked out with pets. Carpet shampooing needed.', NULL,                '2026-07-07T06:00:00Z', '2026-07-07T06:00:00Z'),
(2, 1, 4, 'LINEN_CHANGE', 'IN_PROGRESS', 'MEDIUM', '2026-07-07', 'Towels laid, aromatherapy diffuser lit, private spa oils replenished.',       NULL,                '2026-07-07T07:30:00Z', '2026-07-07T07:30:00Z'),
(3, 2, 4, 'INSPECTION',  'COMPLETED',   'URGENT', '2026-07-07', 'Pre-check-in inspection completed. All amenities verified.',                    '2026-07-07T10:00:00Z', '2026-07-07T06:30:00Z', '2026-07-07T10:00:00Z'),
(4, 1, 4, 'MAINTENANCE', 'PENDING',     'LOW',    '2026-07-07', 'AC maintenance check for Valley View Suite.',                                    NULL,                '2026-07-07T08:00:00Z', '2026-07-07T08:00:00Z'),
(5, 3, 4, 'DEEP_CLEAN',  'IN_PROGRESS', 'HIGH',   '2026-07-07', 'Deep cleaning in progress. Carpet shampooing and upholstery cleaning.',          NULL,                '2026-07-07T07:00:00Z', '2026-07-07T07:00:00Z'),
(6, 2, 4, 'CLEANING',    'COMPLETED',   'MEDIUM', '2026-07-06', 'Room cleaned and ready for next guest.',                                         '2026-07-06T15:00:00Z', '2026-07-06T09:00:00Z', '2026-07-06T15:00:00Z');

SELECT setval('housekeeping_tasks_id_seq', 6);

-- ==================== Rosters ====================
INSERT INTO rosters (id, user_id, shift_date, start_time, end_time, role_duty, notes, created_at, updated_at)
VALUES
(1, 4, '2026-07-07', '08:00', '16:00', 'Morning Housekeeping',  'Focus on east wing rooms: Valley View and Terrace Suite.', '2026-07-06T18:00:00Z', '2026-07-06T18:00:00Z'),
(2, 4, '2026-07-07', '16:00', '20:00', 'Evening Turndown Service', 'Prepare rooms for night arrivals.',                       '2026-07-06T18:00:00Z', '2026-07-06T18:00:00Z'),
(3, 4, '2026-07-06', '08:00', '16:00', 'Morning Housekeeping',  'Completed all assigned rooms for east wing.',              '2026-07-05T18:00:00Z', '2026-07-05T18:00:00Z'),
(4, 4, '2026-07-08', '09:00', '17:00', 'Deep Cleaning Duty',     'Deep clean Poolside Cabana and Garden Cottage.',           '2026-07-07T08:00:00Z', '2026-07-07T08:00:00Z');

SELECT setval('rosters_id_seq', 4);

-- ==================== Notifications ====================
INSERT INTO notifications (id, user_id, title, message, type, is_read, reference_type, reference_id, created_at)
VALUES
(1, 5, 'Refund Settled',      'Processed refund transaction for reference BKG-045.',        'PAYMENT', FALSE, 'booking', 5, '2026-07-04T10:00:00Z'),
(2, 5, 'Context Switched',    'Now managing Azure Sands Coastal Villa.',                     'SYSTEM',  TRUE,  'property', 2, '2026-07-04T09:00:00Z'),
(3, 5, 'New Booking',         'New booking BKG-044 received for Azure Sands Coastal Villa.', 'BOOKING', FALSE, 'booking', 4, '2026-07-05T10:30:00Z'),
(4, 4, 'Maintenance Request', 'AC unit in Garden View Cottage needs immediate inspection.',  'SYSTEM',  TRUE,  'property', 3, '2026-07-06T18:00:00Z'),
(5, 4, 'New Arrival',         'Amit Patel checking in today (4 guests, 3 nights).',          'BOOKING', FALSE, 'booking', 4, '2026-07-07T09:00:00Z'),
(6, 4, 'Room Verified Clean', 'The Valley View Suite marked completely sanitary.',           'INFO',    FALSE, 'property', 1, '2026-07-07T12:42:49Z');

SELECT setval('notifications_id_seq', 6);
