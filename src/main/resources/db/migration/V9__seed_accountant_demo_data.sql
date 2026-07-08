-- ============================================================================
-- V9: Comprehensive demo data for Accountant dashboard
--
-- Accountant-facing data: financial bookings, invoices, refunds, payments,
-- reports, notifications. Accountant sees the money side of operations.
--
-- Adds ON TOP of V5+V6+V7+V8 (no TRUNCATE — only inserts with safety guards).
-- ============================================================================

-- ============================================================================
-- 1. ADD MORE FINANCIAL DATA (invoices, refunds, payment tracking)
-- ============================================================================
DO $$
DECLARE
    v_acc_id BIGINT; v_admin_id BIGINT;
    v_cust1 BIGINT; v_cust2 BIGINT; v_cust3 BIGINT; v_cust4 BIGINT;
    v_cust5 BIGINT; v_cust6 BIGINT; v_cust7 BIGINT; v_cust8 BIGINT;
    v_cust_ananya BIGINT; v_cust_arjun BIGINT; v_cust_meera BIGINT; v_cust_rahul BIGINT; v_cust_deepa BIGINT;
    p1 BIGINT; p2 BIGINT; p3 BIGINT; p4 BIGINT; p5 BIGINT; p6 BIGINT; p7 BIGINT; p8 BIGINT;
BEGIN
    SELECT id INTO v_acc_id        FROM users WHERE email = 'accountant@vspnest.com';
    SELECT id INTO v_admin_id      FROM users WHERE email = 'admin@vspnest.com';
    SELECT id INTO v_cust_ananya   FROM users WHERE email = 'ananya@rediff.com';
    SELECT id INTO v_cust_arjun    FROM users WHERE email = 'arjun@example.com';
    SELECT id INTO v_cust_meera    FROM users WHERE email = 'meera@example.com';
    SELECT id INTO v_cust_rahul    FROM users WHERE email = 'rahul@example.com';
    SELECT id INTO v_cust_deepa    FROM users WHERE email = 'deepa@example.com';
    SELECT id INTO v_cust1 FROM users WHERE email = 'priya.sharma@example.com';
    SELECT id INTO v_cust2 FROM users WHERE email = 'amit.patel@example.com';
    SELECT id INTO v_cust3 FROM users WHERE email = 'neha.gupta@example.com';
    SELECT id INTO v_cust4 FROM users WHERE email = 'vikram.singh@example.com';
    SELECT id INTO v_cust5 FROM users WHERE email = 'kavita.reddy@example.com';
    SELECT id INTO v_cust6 FROM users WHERE email = 'rohan.das@example.com';
    SELECT id INTO v_cust7 FROM users WHERE email = 'sneha.walia@example.com';
    SELECT id INTO v_cust8 FROM users WHERE email = 'manoj.tiwari@example.com';

    SELECT id INTO p1 FROM properties WHERE name = 'Whispering Valleys Sanctuary';
    SELECT id INTO p2 FROM properties WHERE name = 'Azure Sands Coastal Villa';
    SELECT id INTO p3 FROM properties WHERE name = 'Cloud-kissed Mountain Manor';
    SELECT id INTO p4 FROM properties WHERE name = 'Forest Glade Wilderness Retreat';
    SELECT id INTO p5 FROM properties WHERE name = 'Saffron Sun Beach House';
    SELECT id INTO p6 FROM properties WHERE name = 'Deodar Pine Chalet';
    SELECT id INTO p7 FROM properties WHERE name = 'Golden Harvest Farmstead';
    SELECT id INTO p8 FROM properties WHERE name = 'Coral Cove Aqua Villa';

    -- ============================================================================
    -- EXTRA PAYMENT VARIETY (different methods, statuses, partial payments)
    -- ============================================================================
    -- Add UPI pending payments for some confirmed bookings (partial payment scenario)
    INSERT INTO payments (booking_id, user_id, amount, payment_method, payment_status, transaction_id, paid_at, created_at, updated_at)
    SELECT b.id, b.user_id,
        b.total_amount * 0.3,
        'upi',
        'COMPLETED',
        'UPI-' || LPAD((b.id + 500)::text, 6, '0'),
        b.created_at,
        b.created_at, b.created_at
    FROM bookings b
    WHERE b.status = 'CONFIRMED'
      AND b.total_amount > 50000
      AND NOT EXISTS (
          SELECT 1 FROM payments p
          WHERE p.booking_id = b.id AND p.payment_method = 'upi'
      )
    LIMIT 5;

    -- Add advance/deposit payments (30% deposit for some bookings)
    INSERT INTO payments (booking_id, user_id, amount, payment_method, payment_status, transaction_id, paid_at, created_at, updated_at)
    SELECT b.id, b.user_id,
        ROUND(b.total_amount * 0.3, 2),
        'creditCard',
        'COMPLETED',
        'DEP-' || LPAD((b.id + 600)::text, 6, '0'),
        b.created_at + INTERVAL '5 minutes',
        b.created_at, b.created_at
    FROM bookings b
    WHERE b.status IN ('CONFIRMED', 'CHECKED_IN')
      AND b.total_amount > 70000
      AND NOT EXISTS (
          SELECT 1 FROM payments p
          WHERE p.booking_id = b.id AND p.transaction_id LIKE 'DEP-%'
      )
    LIMIT 4;

    -- ============================================================================
    -- ADDITIONAL INVOICE VARIANTS
    -- ============================================================================
    -- Mark some invoices as overdue (past due date, still unpaid)
    UPDATE invoices SET
        status = 'SENT',
        due_date = b.check_in_date - INTERVAL '5 days',
        paid_at = NULL
    FROM bookings b, (SELECT i2.id FROM invoices i2 JOIN bookings b2 ON i2.booking_id = b2.id
          WHERE b2.status IN ('CONFIRMED', 'PENDING')
            AND i2.status = 'SENT' AND i2.due_date < CURRENT_DATE
          LIMIT 3) sub
    WHERE invoices.id = sub.id AND invoices.booking_id = b.id;

    -- Add a DRAFT invoice (not yet sent to customer)
    INSERT INTO invoices (booking_id, user_id, invoice_number, subtotal, tax_amount, discount_amount, total_amount, status, due_date, notes, created_at, updated_at)
    SELECT b.id, b.user_id,
        'INV-2026-' || LPAD((b.id + 200)::text, 4, '0'),
        ROUND(b.total_amount / 1.18, 2),
        ROUND(b.total_amount - ROUND(b.total_amount / 1.18, 2), 2),
        b.discount_amount,
        b.total_amount,
        'DRAFT',
        b.check_in_date,
        'Awaiting payment confirmation — invoice not yet sent.',
        b.created_at, b.updated_at
    FROM bookings b
    WHERE b.status = 'PENDING'
      AND NOT EXISTS (SELECT 1 FROM invoices i WHERE i.booking_id = b.id AND i.status = 'DRAFT')
    LIMIT 4;

    -- ============================================================================
    -- EXTRA REFUNDS (accountant processes refunds)
    -- ============================================================================
    INSERT INTO refunds (booking_id, user_id, processed_by, amount, reason, status, processed_at, created_at, updated_at)
    SELECT b.id, b.user_id, v_acc_id,
        ROUND(b.total_amount * 0.5, 2),
        'Partial refund — guest dissatisfaction with amenities',
        'PROCESSED',
        CURRENT_TIMESTAMP - INTERVAL '10 days',
        CURRENT_TIMESTAMP - INTERVAL '15 days', CURRENT_TIMESTAMP - INTERVAL '10 days'
    FROM bookings b
    WHERE b.status = 'CHECKED_OUT'
      AND b.total_amount > 50000
      AND NOT EXISTS (SELECT 1 FROM refunds r WHERE r.booking_id = b.id AND r.reason LIKE '%dissatisfaction%')
    LIMIT 2;

    INSERT INTO refunds (booking_id, user_id, processed_by, amount, reason, status, processed_at, created_at, updated_at)
    SELECT b.id, b.user_id, NULL,
        b.total_amount,
        'Full refund requested — guest medical emergency',
        'PENDING',
        NULL,
        CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '3 days'
    FROM bookings b
    WHERE b.status = 'CANCELLED'
      AND b.total_amount > 30000
      AND NOT EXISTS (SELECT 1 FROM refunds r WHERE r.booking_id = b.id AND r.reason LIKE '%medical%')
    LIMIT 2;

    -- ============================================================================
    -- ACCOUNTANT NOTIFICATIONS (financial alerts)
    -- ============================================================================
    INSERT INTO notifications (user_id, title, message, type, is_read, reference_type, reference_id, created_at)
    SELECT * FROM (VALUES
        (v_acc_id, 'Daily Revenue Summary',      'Yesterday''s revenue: ₹12,84,500. Collection rate: 94%. Top property: Coral Cove Aqua Villa.',  'INFO',    TRUE,  'report',   NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '8 hours'),
        (v_acc_id, 'Refund Pending Approval',     'Refund of ₹1,44,000 requested for Coral Cove cancellation (medical emergency). Review needed.', 'PAYMENT', FALSE, 'refund',   NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '3 days'),
        (v_acc_id, 'Refund Pending Approval',     'Refund of ₹72,000 requested for Whispering Valleys cancellation (medical emergency).',          'PAYMENT', FALSE, 'refund',   NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '3 days'),
        (v_acc_id, 'Overdue Invoice Alert',       '3 invoices overdue by 5+ days. Total outstanding: ₹2,18,000. Send reminders.',                  'PAYMENT', FALSE, 'invoice',  NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '1 day'),
        (v_acc_id, 'Invoice Payment Received',    'Payment of ₹1,44,000 received for Coral Cove Aqua Villa booking (Amit Patel).',                 'PAYMENT', TRUE,  'payment',  NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '10 days'),
        (v_acc_id, 'Invoice Payment Received',    'Payment of ₹72,000 received for Golden Harvest Farmstead booking (Priya Sharma).',              'PAYMENT', TRUE,  'payment',  NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '5 days'),
        (v_acc_id, 'Invoice Payment Received',    'Payment of ₹85,550 received for Whispering Valleys booking (Ananya Sharma).',                   'PAYMENT', TRUE,  'payment',  NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '6 days'),
        (v_acc_id, 'Large Transaction Alert',     'UPI payment of ₹1,92,000 received from Amit Patel for Coral Cove (Sep 10-14).',                 'PAYMENT', FALSE, 'payment',  NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '10 days'),
        (v_acc_id, 'GST Filing Reminder',         'Q2 2026 GST return due in 21 days. Collected GST: ₹3,42,800. Input credit: ₹1,12,500.',        'INFO',    FALSE, 'system',   NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '5 days'),
        (v_acc_id, 'TDS Deduction Report',        'TDS deducted for Jul: ₹1,28,400. Form 16A generated for 6 vendors.',                          'INFO',    TRUE,  'report',   NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '12 days'),
        (v_acc_id, 'Monthly Revenue Milestone',   'Monthly revenue crossed ₹48L — highest this fiscal! Top performer: Coral Cove Aqua Villa.',      'INFO',    FALSE, 'report',   NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '2 days'),
        (v_acc_id, 'Payment Reconciliation',      '3 UPI payments pending settlement. Value: ₹2,45,000. Expected settlement: T+1.',                'PAYMENT', FALSE, 'payment',  NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '6 hours'),
        (v_acc_id, 'Invoice Generated',           'Invoice INV-2026-0042 generated for Coral Cove booking (₹1,92,000).',                           'INFO',    TRUE,  'invoice',  NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '10 days'),
        (v_acc_id, 'Invoice Generated',           'Invoice INV-2026-0043 generated for Golden Harvest booking (₹72,000).',                         'INFO',    TRUE,  'invoice',  NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '5 days'),
        (v_acc_id, 'Refund Processed',            'Refund of ₹1,56,000 for Arjun Kapoor (Saffron Sun cancellation) processed successfully.',       'PAYMENT', TRUE,  'refund',   NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '20 days'),
        (v_acc_id, 'Refund Processed',            'Refund of ₹54,600 for Priya Sharma (Azure Sands cancellation) processed successfully.',         'PAYMENT', TRUE,  'refund',   NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '15 days'),
        (v_acc_id, 'Audit Log Review',            'Unusual login attempt detected from IP 185.220.101.10 — flagged for review.',                  'SYSTEM',  FALSE, 'system',   NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '1 hour'),
        (v_acc_id, 'Payment Gateway Report',      'Razorpay settlement for Jul 14: ₹3,24,500. Gateway fees: ₹6,490 (2%). Net: ₹3,18,010.',          'INFO',    TRUE,  'report',   NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '1 day'),
        (v_acc_id, 'Budget Alert',                'Q3 marketing spend at 68% of budget. Remaining: ₹4,80,000 for the quarter.',                    'INFO',    FALSE, 'system',   NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '4 days'),
        (v_acc_id, 'Occupancy Report',            'July occupancy: 78% (avg). Revenue per occupied room: ₹24,500. Best performer: Coral Cove.',     'INFO',    TRUE,  'report',   NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '7 days'),
        (v_acc_id, 'Concierge Revenue',           'Concierge services revenue: ₹2,34,000 in Jul. Spa services contributed 42%.',                   'INFO',    FALSE, 'report',   NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '3 days'),
        (v_acc_id, 'Outstanding Receivables',     'Total outstanding: ₹5,67,000 across 8 invoices. 3 invoices > 30 days overdue.',                 'PAYMENT', FALSE, 'invoice',  NULL::bigint, CURRENT_TIMESTAMP - INTERVAL '2 days')
    ) AS n(user_id, title, message, type, is_read, reference_type, reference_id, created_at)
    WHERE NOT EXISTS (
        SELECT 1 FROM notifications nt
        WHERE nt.user_id = n.user_id AND nt.title = n.title
          AND nt.created_at > CURRENT_TIMESTAMP - INTERVAL '14 days'
    );

    -- ============================================================================
    -- ACCOUNTANT AUDIT LOGS (financial actions)
    -- ============================================================================
    INSERT INTO audit_logs (user_id, action, entity_type, entity_id, details, ip_address, created_at)
    SELECT * FROM (VALUES
        (v_acc_id, 'LOGIN',              'session',   NULL::bigint, '{"method":"password","ip":"10.0.2.50","device":"Chrome/Windows","2fa":"enabled"}',                      '10.0.2.50', CURRENT_TIMESTAMP - INTERVAL '7 hours'),
        (v_acc_id, 'VIEW_DASHBOARD',     'dashboard', NULL::bigint, '{"section":"kpis","period":"monthly","revenue":4850000,"pendingInvoices":8,"pendingRefunds":3}',          '10.0.2.50', CURRENT_TIMESTAMP - INTERVAL '7 hours'),
        (v_acc_id, 'PROCESS_REFUND',     'refund',    NULL::bigint, '{"booking":"Saffron Sun","amount":156000,"reason":"Cancellation","status":"PROCESSED","method":"UPI"}',   '10.0.2.50', CURRENT_TIMESTAMP - INTERVAL '20 days'),
        (v_acc_id, 'PROCESS_REFUND',     'refund',    NULL::bigint, '{"booking":"Azure Sands","amount":54600,"reason":"Cancellation","status":"PROCESSED","method":"bank"}',   '10.0.2.50', CURRENT_TIMESTAMP - INTERVAL '15 days'),
        (v_acc_id, 'VIEW_INVOICE',       'invoice',   NULL::bigint, '{"invoiceId":"INV-2026-0032","customer":"Amit Patel","amount":192000,"status":"PAID"}',                   '10.0.2.50', CURRENT_TIMESTAMP - INTERVAL '10 days'),
        (v_acc_id, 'VIEW_INVOICE',       'invoice',   NULL::bigint, '{"invoiceId":"INV-2026-0033","customer":"Priya Sharma","amount":72000,"status":"SENT"}',                 '10.0.2.50', CURRENT_TIMESTAMP - INTERVAL '5 days'),
        (v_acc_id, 'SEND_INVOICE',       'invoice',   NULL::bigint, '{"invoiceId":"INV-2026-0033","customer":"Priya Sharma","amount":72000,"method":"email","status":"delivered"}', '10.0.2.50', CURRENT_TIMESTAMP - INTERVAL '5 days'),
        (v_acc_id, 'SEND_REMINDER',      'invoice',   NULL::bigint, '{"invoiceIds":["INV-2026-0018","INV-2026-0022","INV-2026-0025"],"method":"email+whatsapp"}',              '10.0.2.50', CURRENT_TIMESTAMP - INTERVAL '1 day'),
        (v_acc_id, 'EXPORT_REPORT',      'report',    NULL::bigint, '{"type":"revenue_summary","format":"xlsx","period":"monthly","month":"July","year":2026}',                '10.0.2.50', CURRENT_TIMESTAMP - INTERVAL '2 days'),
        (v_acc_id, 'EXPORT_REPORT',      'report',    NULL::bigint, '{"type":"tax_statement","format":"pdf","quarter":"Q2","year":2026}',                                      '10.0.2.50', CURRENT_TIMESTAMP - INTERVAL '7 days'),
        (v_acc_id, 'EXPORT_REPORT',      'report',    NULL::bigint, '{"type":"invoice_aging","format":"csv","asOfDate":"2026-07-14"}',                                         '10.0.2.50', CURRENT_TIMESTAMP - INTERVAL '3 days'),
        (v_acc_id, 'RECONCILE_PAYMENT',  'payment',   NULL::bigint, '{"paymentIds":["TXN-100021","TXN-100025","TXN-100030"],"status":"settled","total":245000}',               '10.0.2.50', CURRENT_TIMESTAMP - INTERVAL '6 hours'),
        (v_acc_id, 'UPDATE_INVOICE',     'invoice',   NULL::bigint, '{"invoiceId":"INV-2026-0015","field":"status","from":"SENT","to":"PAID","paymentRef":"TXN-100035"}',      '10.0.2.50', CURRENT_TIMESTAMP - INTERVAL '12 days'),
        (v_acc_id, 'APPROVE_REFUND',     'refund',    NULL::bigint, '{"refundId":4,"amount":78000,"status":"APPROVED","note":"Valid cancellation reason"}',                     '10.0.2.50', CURRENT_TIMESTAMP - INTERVAL '10 days'),
        (v_acc_id, 'REJECT_REFUND',      'refund',    NULL::bigint, '{"refundId":5,"amount":44000,"status":"REJECTED","reason":"Booking was non-refundable rate"}',              '10.0.2.50', CURRENT_TIMESTAMP - INTERVAL '5 days'),
        (v_acc_id, 'VIEW_AUDIT_LOG',     'audit',     NULL::bigint, '{"filter":{"userId":"admin@vspnest.com","action":"PROCESS_REFUND","from":"2026-06-01","to":"2026-07-14"}}','10.0.2.50', CURRENT_TIMESTAMP - INTERVAL '3 days'),
        (v_acc_id, 'UPDATE_SETTINGS',    'settings',  NULL::bigint, '{"field":"tax_rate","from":18,"to":18,"note":"Verified no change needed for Q2"}',                         '10.0.2.50', CURRENT_TIMESTAMP - INTERVAL '15 days'),
        (v_acc_id, 'GENERATE_LEDGER',    'report',    NULL::bigint, '{"type":"ledger","format":"pdf","property":"all","from":"2026-04-01","to":"2026-06-30"}',                 '10.0.2.50', CURRENT_TIMESTAMP - INTERVAL '20 days'),
        (v_acc_id, 'LOGOUT',             'session',   NULL::bigint, '{"method":"manual","sessionDuration":"6h12m","pagesViewed":24}',                                           '10.0.2.50', CURRENT_TIMESTAMP - INTERVAL '30 minutes')
    ) AS al(user_id, action, entity_type, entity_id, details, ip_address, created_at)
    WHERE NOT EXISTS (
        SELECT 1 FROM audit_logs a
        WHERE a.user_id = al.user_id AND a.action = al.action
          AND a.created_at = al.created_at::timestamp
    );

    -- ============================================================================
    -- ADDITIONAL FINANCIAL NOTIFICATIONS FOR EXISTING BOOKINGS
    -- (so accountant dashboard shows variety of payment statuses)
    -- ============================================================================
    -- Update some payments to have different statuses for realism
    UPDATE payments SET payment_status = 'PARTIALLY_REFUNDED'
    WHERE id IN (
        SELECT p.id FROM payments p
        JOIN bookings b ON p.booking_id = b.id
        WHERE b.status = 'CHECKED_OUT' AND b.total_amount > 100000
          AND p.payment_status = 'COMPLETED'
          AND NOT EXISTS (SELECT 1 FROM payments p2 WHERE p2.booking_id = p.booking_id AND p2.payment_status = 'PARTIALLY_REFUNDED')
        LIMIT 2
    );

    UPDATE payments SET
        payment_status = 'FAILED',
        transaction_id = transaction_id || '-FAILED'
    WHERE id IN (
        SELECT p.id FROM payments p
        JOIN bookings b ON p.booking_id = b.id
        WHERE b.status = 'PENDING' AND p.payment_status = 'PENDING'
        LIMIT 2
    );

END $$;
