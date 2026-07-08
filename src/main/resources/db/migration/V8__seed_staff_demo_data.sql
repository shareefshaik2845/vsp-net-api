-- ============================================================================
-- V8: Comprehensive demo data for Staff dashboard
--
-- Staff-facing data: housekeeping tasks, rosters, notifications, properties,
-- room statuses. Staff see operational data for their daily workflow.
--
-- Adds ON TOP of V5+V6+V7 (no TRUNCATE — only inserts with safety guards).
-- ============================================================================

-- ============================================================================
-- 1. ADD MORE STAFF USERS
-- ============================================================================
INSERT INTO users (email, password, name, phone, role, is_active)
SELECT * FROM (VALUES
    ('sunil.yadav@vspnest.com',  '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Sunil Yadav',   '+91 98888 11111', 'STAFF', TRUE),
    ('anita.desai@vspnest.com',  '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Anita Desai',   '+91 98888 22222', 'STAFF', TRUE),
    ('raj.kumar@vspnest.com',    '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Raj Kumar',     '+91 98888 33333', 'STAFF', TRUE),
    ('pooja.nair@vspnest.com',   '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Pooja Nair',    '+91 98888 44444', 'STAFF', TRUE)
) AS u (email, password, name, phone, role, is_active)
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email = u.email);

-- ============================================================================
-- 2. EXTENDED HOUSEKEEPING TASKS (staff daily workflow)
-- ============================================================================
DO $$
DECLARE
    v_staff_rohit BIGINT; v_staff_suresh BIGINT; v_staff_lakshmi BIGINT;
    v_staff_sunil BIGINT; v_staff_anita BIGINT; v_staff_raj BIGINT; v_staff_pooja BIGINT;
    v_admin_id BIGINT;
    p1 BIGINT; p2 BIGINT; p3 BIGINT; p4 BIGINT; p5 BIGINT; p6 BIGINT; p7 BIGINT; p8 BIGINT;
BEGIN
    SELECT id INTO v_staff_rohit   FROM users WHERE email = 'housekeeping.staff@vspnest.com';
    SELECT id INTO v_staff_suresh  FROM users WHERE email = 'staff2@vspnest.com';
    SELECT id INTO v_staff_lakshmi FROM users WHERE email = 'staff3@vspnest.com';
    SELECT id INTO v_staff_sunil   FROM users WHERE email = 'sunil.yadav@vspnest.com';
    SELECT id INTO v_staff_anita   FROM users WHERE email = 'anita.desai@vspnest.com';
    SELECT id INTO v_staff_raj     FROM users WHERE email = 'raj.kumar@vspnest.com';
    SELECT id INTO v_staff_pooja   FROM users WHERE email = 'pooja.nair@vspnest.com';
    SELECT id INTO v_admin_id      FROM users WHERE email = 'admin@vspnest.com';

    SELECT id INTO p1 FROM properties WHERE name = 'Whispering Valleys Sanctuary';
    SELECT id INTO p2 FROM properties WHERE name = 'Azure Sands Coastal Villa';
    SELECT id INTO p3 FROM properties WHERE name = 'Cloud-kissed Mountain Manor';
    SELECT id INTO p4 FROM properties WHERE name = 'Forest Glade Wilderness Retreat';
    SELECT id INTO p5 FROM properties WHERE name = 'Saffron Sun Beach House';
    SELECT id INTO p6 FROM properties WHERE name = 'Deodar Pine Chalet';
    SELECT id INTO p7 FROM properties WHERE name = 'Golden Harvest Farmstead';
    SELECT id INTO p8 FROM properties WHERE name = 'Coral Cove Aqua Villa';

    -- ============================================================================
    -- HOUSEKEEPING TASKS — today's workload across all staff
    -- ============================================================================
    INSERT INTO housekeeping_tasks (property_id, assigned_to, task_type, status, priority, scheduled_date, notes, completed_at, created_at, updated_at)
    SELECT * FROM (VALUES
        -- Rohit Verma — morning shift tasks
        (p1, v_staff_rohit, 'CLEANING',    'IN_PROGRESS', 'HIGH',   CURRENT_DATE,
         'Valley View Suite — guest checked out with pets. Carpet shampoo, balcony wash, full sanitisation.', NULL,
         CURRENT_TIMESTAMP - INTERVAL '4 hours', CURRENT_TIMESTAMP - INTERVAL '30 minutes'),
        (p1, v_staff_rohit, 'LINEN_CHANGE', 'COMPLETED',  'MEDIUM', CURRENT_DATE,
         'Terrace Suite — fresh premium linen, towel art, replenish spa amenities.',
         CURRENT_TIMESTAMP - INTERVAL '1 hour', CURRENT_TIMESTAMP - INTERVAL '6 hours', CURRENT_TIMESTAMP - INTERVAL '1 hour'),
        (p3, v_staff_rohit, 'INSPECTION',   'PENDING',     'URGENT', CURRENT_DATE,
         'VIP pre-arrival inspection — check fireplace, deck, hot tub, welcome hamper.', NULL,
         CURRENT_TIMESTAMP - INTERVAL '2 hours', CURRENT_TIMESTAMP),
        (p6, v_staff_rohit, 'RESTOCK',      'PENDING',     'LOW',    CURRENT_DATE,
         'Restock firewood basket, pantry items, spa amenities.', NULL,
         CURRENT_TIMESTAMP - INTERVAL '1 hour', CURRENT_TIMESTAMP),
        (p4, v_staff_rohit, 'CLEANING',     'PENDING',     'MEDIUM', CURRENT_DATE + 1,
         'Morning clean — Forest Glade, eco-friendly products only.', NULL,
         CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

        -- Suresh Patel — afternoon shift
        (p2, v_staff_suresh, 'CLEANING',    'COMPLETED',   'HIGH',   CURRENT_DATE,
         'Azure Sands — check-out clean. Focus on pool area and outdoor furniture.',
         CURRENT_TIMESTAMP - INTERVAL '3 hours', CURRENT_TIMESTAMP - INTERVAL '8 hours', CURRENT_TIMESTAMP - INTERVAL '3 hours'),
        (p2, v_staff_suresh, 'LINEN_CHANGE', 'IN_PROGRESS', 'MEDIUM', CURRENT_DATE,
         'Azure Sands — fresh linen for incoming guests. Extra pillows requested.', NULL,
         CURRENT_TIMESTAMP - INTERVAL '5 hours', CURRENT_TIMESTAMP - INTERVAL '2 hours'),
        (p5, v_staff_suresh, 'DEEP_CLEAN',   'PENDING',     'HIGH',   CURRENT_DATE,
         'Saffron Sun — post-monsoon deep clean. Check for damp, re-seal deck wood.', NULL,
         CURRENT_TIMESTAMP - INTERVAL '3 hours', CURRENT_TIMESTAMP),
        (p8, v_staff_suresh, 'MAINTENANCE',  'PENDING',     'MEDIUM', CURRENT_DATE + 1,
         'Coral Cove — glass floor polishing and sealant inspection.', NULL,
         CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

        -- Lakshmi Devi — morning shift
        (p7, v_staff_lakshmi, 'CLEANING',    'COMPLETED',   'HIGH',   CURRENT_DATE,
         'Golden Harvest — main farmhouse clean. Guest arriving this afternoon.',
         CURRENT_TIMESTAMP - INTERVAL '2 hours', CURRENT_TIMESTAMP - INTERVAL '7 hours', CURRENT_TIMESTAMP - INTERVAL '2 hours'),
        (p7, v_staff_lakshmi, 'INSPECTION',  'COMPLETED',   'MEDIUM', CURRENT_DATE,
         'Golden Harvest — pre-arrival check: bathrooms, kitchen, garden.',
         CURRENT_TIMESTAMP - INTERVAL '1 hour', CURRENT_TIMESTAMP - INTERVAL '6 hours', CURRENT_TIMESTAMP - INTERVAL '1 hour'),
        (p3, v_staff_lakshmi, 'DEEP_CLEAN',  'IN_PROGRESS', 'HIGH',   CURRENT_DATE,
         'Mountain Manor — chimney clean, carpet deep clean, window wash.', NULL,
         CURRENT_TIMESTAMP - INTERVAL '5 hours', CURRENT_TIMESTAMP - INTERVAL '1 hour'),
        (p4, v_staff_lakshmi, 'RESTOCK',     'PENDING',     'LOW',    CURRENT_DATE,
         'Forest Glade — restock organic toiletries, trail maps, mosquito repellent.', NULL,
         CURRENT_TIMESTAMP - INTERVAL '2 hours', CURRENT_TIMESTAMP),

        -- Sunil Yadav — new staff, training
        (p1, v_staff_sunil, 'CLEANING',     'PENDING',     'LOW',    CURRENT_DATE,
         'Shadow Rohit — assist with Valley View Suite deep clean (training).', NULL,
         CURRENT_TIMESTAMP - INTERVAL '4 hours', CURRENT_TIMESTAMP),
        (p6, v_staff_sunil, 'LINEN_CHANGE',  'PENDING',     'LOW',    CURRENT_DATE + 1,
         'Deodar Pine — assist with linen change under supervision.', NULL,
         CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

        -- Anita Desai — turndown specialist
        (p1, v_staff_anita, 'LINEN_CHANGE',  'PENDING',     'MEDIUM', CURRENT_DATE,
         'Valley View — evening turndown: aromatherapy, dim lighting, bed prep.', NULL,
         CURRENT_TIMESTAMP - INTERVAL '3 hours', CURRENT_TIMESTAMP),
        (p2, v_staff_anita, 'LINEN_CHANGE',  'PENDING',     'MEDIUM', CURRENT_DATE,
         'Azure Sands — turndown with fresh towels, chocolates, room spray.', NULL,
         CURRENT_TIMESTAMP - INTERVAL '3 hours', CURRENT_TIMESTAMP),
        (p5, v_staff_anita, 'CLEANING',      'PENDING',     'LOW',    CURRENT_DATE,
         'Saffron Sun — light evening tidy-up and trash removal.', NULL,
         CURRENT_TIMESTAMP - INTERVAL '2 hours', CURRENT_TIMESTAMP),

        -- Raj Kumar — maintenance specialist
        (p3, v_staff_raj, 'MAINTENANCE',    'IN_PROGRESS', 'HIGH',   CURRENT_DATE,
         'Cloud-kissed — fix fireplace flue damper. Guest checking in tomorrow.', NULL,
         CURRENT_TIMESTAMP - INTERVAL '6 hours', CURRENT_TIMESTAMP - INTERVAL '2 hours'),
        (p2, v_staff_raj, 'MAINTENANCE',    'PENDING',     'MEDIUM', CURRENT_DATE + 1,
         'Azure Sands — pool pump filter cleaning and chemical balance.', NULL,
         CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
        (p8, v_staff_raj, 'INSPECTION',      'PENDING',     'URGENT', CURRENT_DATE,
         'Coral Cove — structural inspection of glass floor panels and jetty.', NULL,
         CURRENT_TIMESTAMP - INTERVAL '1 hour', CURRENT_TIMESTAMP),

        -- Pooja Nair — housekeeping lead
        (p5, v_staff_pooja, 'INSPECTION',   'COMPLETED',   'HIGH',   CURRENT_DATE,
         'Saffron Sun — quality check after deep clean. All standards met.',
         CURRENT_TIMESTAMP - INTERVAL '2 hours', CURRENT_TIMESTAMP - INTERVAL '10 hours', CURRENT_TIMESTAMP - INTERVAL '2 hours'),
        (p7, v_staff_pooja, 'INSPECTION',   'COMPLETED',   'HIGH',   CURRENT_DATE,
         'Golden Harvest — quality check post-cleaning. Verified ready for guest.',
         CURRENT_TIMESTAMP - INTERVAL '1 hour', CURRENT_TIMESTAMP - INTERVAL '8 hours', CURRENT_TIMESTAMP - INTERVAL '1 hour'),
        (p1, v_staff_pooja, 'INSPECTION',   'PENDING',     'HIGH',   CURRENT_DATE,
         'Valley View — final quality check after deep clean before new guest arrival.', NULL,
         CURRENT_TIMESTAMP - INTERVAL '2 hours', CURRENT_TIMESTAMP),
        (p4, v_staff_pooja, 'CLEANING',     'COMPLETED',   'MEDIUM', CURRENT_DATE - 1,
         'Forest Glade — weekly deep clean completed.',
         CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '1 day')
    ) AS t(property_id, assigned_to, task_type, status, priority, scheduled_date, notes, completed_at, created_at, updated_at)
    WHERE NOT EXISTS (
        SELECT 1 FROM housekeeping_tasks h
        WHERE h.assigned_to = t.assigned_to AND h.task_type = t.task_type
          AND h.scheduled_date = t.scheduled_date::date
          AND h.property_id = t.property_id
    );

    -- ============================================================================
    -- ROSTERS — weekly staff schedule
    -- ============================================================================
    INSERT INTO rosters (user_id, shift_date, start_time, end_time, role_duty, notes, created_at, updated_at)
    SELECT * FROM (VALUES
        -- This week
        (v_staff_rohit,   CURRENT_DATE,     '06:00'::time, '14:00'::time, 'Morning Housekeeping',
         'Valley View deep clean, Terrace Suite prep, Mountain Manor inspection.', CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '2 days'),
        (v_staff_suresh,  CURRENT_DATE,     '14:00'::time, '22:00'::time, 'Afternoon Operations',
         'Check-out cleans, deep cleaning rotation, evening rounds.', CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '2 days'),
        (v_staff_lakshmi, CURRENT_DATE,     '06:00'::time, '14:00'::time, 'Morning Deep Clean',
         'Golden Harvest main clean, Mountain Manor deep clean.', CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '2 days'),
        (v_staff_sunil,   CURRENT_DATE,     '06:00'::time, '14:00'::time, 'Trainee — Shadow Rohit',
         'On-the-job training: cleaning protocols, product usage, safety.', CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '2 days'),
        (v_staff_anita,   CURRENT_DATE,     '16:00'::time, '22:00'::time, 'Turndown Service',
         'Evening turndown for occupied rooms: Valley View, Azure Sands, Saffron Sun.', CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '2 days'),
        (v_staff_raj,     CURRENT_DATE,     '09:00'::time, '17:00'::time, 'Maintenance & Repairs',
         'Fireplace flue fix, pool pump service, glass floor inspection.', CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '2 days'),
        (v_staff_pooja,   CURRENT_DATE,     '08:00'::time, '16:00'::time, 'Housekeeping Lead',
         'Quality inspections, task assignment, supply inventory.', CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '2 days'),

        -- Tomorrow
        (v_staff_rohit,   CURRENT_DATE + 1, '06:00'::time, '14:00'::time, 'Morning Housekeeping',
         'Forest Glade morning clean, restock supplies.', CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '1 day'),
        (v_staff_suresh,  CURRENT_DATE + 1, '14:00'::time, '22:00'::time, 'Afternoon Operations',
         'Coral Cove maintenance assist, check-in support.', CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '1 day'),
        (v_staff_lakshmi, CURRENT_DATE + 1, '06:00'::time, '14:00'::time, 'Morning Inspections',
         'Pre-arrival inspections for 3 upcoming bookings.', CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '1 day'),
        (v_staff_sunil,   CURRENT_DATE + 1, '06:00'::time, '14:00'::time, 'Trainee — Shadow Lakshmi',
         'Learn inspection protocols and quality standards.', CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '1 day'),
        (v_staff_anita,   CURRENT_DATE + 1, '16:00'::time, '22:00'::time, 'Turndown Service',
         'Turndown for Deodar Pine, Whispering Valleys, Azure Sands.', CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '1 day'),
        (v_staff_raj,     CURRENT_DATE + 1, '08:00'::time, '16:00'::time, 'Preventive Maintenance',
         'AC filter cleaning across all properties, pool chemical check.', CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '1 day'),
        (v_staff_pooja,   CURRENT_DATE + 1, '09:00'::time, '17:00'::time, 'Weekly Planning',
         'Roster planning for next week, supply ordering, team meeting.', CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '1 day'),

        -- Day after tomorrow
        (v_staff_rohit,   CURRENT_DATE + 2, '07:00'::time, '15:00'::time, 'Morning Inspections',
         'Pre-weekend arrival checks for 4 properties.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
        (v_staff_suresh,  CURRENT_DATE + 2, '07:00'::time, '15:00'::time, 'Morning Deep Clean',
         'Deep clean rotation — Saffron Sun Beach House.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
        (v_staff_anita,   CURRENT_DATE + 2, '15:00'::time, '23:00'::time, 'Late Turndown',
         'All occupied rooms turndown + weekend event setup.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
        (v_staff_raj,     CURRENT_DATE + 2, '09:00'::time, '17:00'::time, 'Garden & Grounds',
         'Lawn mowing, hedge trimming, garden furniture maintenance.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
        (v_staff_pooja,   CURRENT_DATE + 2, '08:00'::time, '16:00'::time, 'Supply & Inventory',
         'Monthly inventory audit, place orders for Q4 supplies.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
    ) AS r(user_id, shift_date, start_time, end_time, role_duty, notes, created_at, updated_at)
    WHERE NOT EXISTS (
        SELECT 1 FROM rosters ro
        WHERE ro.user_id = r.user_id AND ro.shift_date = r.shift_date::date
    );

    -- ============================================================================
    -- STAFF NOTIFICATIONS
    -- ============================================================================
    INSERT INTO notifications (user_id, title, message, type, is_read, reference_type, reference_id, created_at)
    SELECT * FROM (VALUES
        -- Rohit Verma
        (v_staff_rohit, 'New Task Assigned',            'Valley View Suite deep clean — HIGH priority. Guest had pets. Carpet shampoo needed.',                'INFO',    FALSE, 'task',    NULL, CURRENT_TIMESTAMP - INTERVAL '4 hours'),
        (v_staff_rohit, 'Task Completed',               'Terrace Suite linen change marked complete.',                                                             'INFO',    TRUE,  'task',    NULL, CURRENT_TIMESTAMP - INTERVAL '1 hour'),
        (v_staff_rohit, 'VIP Alert',                    'Mountain Manor VIP arrival tomorrow. Pre-inspection required — fireplace and hot tub check.',           'SYSTEM',  FALSE, 'property', p3,  CURRENT_TIMESTAMP - INTERVAL '2 hours'),
        (v_staff_rohit, 'Schedule Update',              'Your shift tomorrow: 6 AM - 2 PM. Forest Glade clean + restock.',                                        'INFO',    TRUE,  'roster',  NULL, CURRENT_TIMESTAMP - INTERVAL '1 day'),
        (v_staff_rohit, 'Supply Low Reminder',           'Eco-friendly cleaning spray running low. Reorder from housekeeping lead.',                              'SYSTEM',  FALSE, 'system',  NULL, CURRENT_TIMESTAMP - INTERVAL '3 hours'),
        (v_staff_rohit, 'Applause!',                     'Guest review: "Room was immaculate! Thank you Rohit!" — 5 stars.',                                       'INFO',    TRUE,  'property', p1,  CURRENT_TIMESTAMP - INTERVAL '2 days'),

        -- Suresh Patel
        (v_staff_suresh, 'New Task Assigned',            'Azure Sands check-out clean completed. Now assigned Saffron Sun deep clean.',                          'INFO',    FALSE, 'task',    NULL, CURRENT_TIMESTAMP - INTERVAL '3 hours'),
        (v_staff_suresh, 'Quality Alert',                'Pool area at Azure Sands needs extra attention — guest reported slippery tiles.',                       'SYSTEM',  TRUE,  'property', p2,  CURRENT_TIMESTAMP - INTERVAL '5 hours'),
        (v_staff_suresh, 'Shift Change',                 'Your shift tomorrow changed to 2 PM - 10 PM. Coral Cove maintenance assist added.',                    'INFO',    FALSE, 'roster',  NULL, CURRENT_TIMESTAMP - INTERVAL '1 day'),
        (v_staff_suresh, 'Training Reminder',             'Monthly safety training tomorrow at 9 AM. Mandatory attendance.',                                      'INFO',    TRUE,  'system',  NULL, CURRENT_TIMESTAMP - INTERVAL '5 days'),

        -- Lakshmi Devi
        (v_staff_lakshmi, 'New Task Assigned',            'Golden Harvest main house clean completed. Now assigned Mountain Manor deep clean.',                  'INFO',    TRUE,  'task',    NULL, CURRENT_TIMESTAMP - INTERVAL '5 hours'),
        (v_staff_lakshmi, 'Inspection Passed',            'Golden Harvest pre-arrival check: All clear. Room ready for guest.',                                  'INFO',    TRUE,  'task',    NULL, CURRENT_TIMESTAMP - INTERVAL '1 hour'),
        (v_staff_lakshmi, 'Restock Reminder',             'Forest Glade — organic toiletries and trail maps need restocking today.',                             'INFO',    FALSE, 'task',    NULL, CURRENT_TIMESTAMP - INTERVAL '2 hours'),
        (v_staff_lakshmi, 'Day Off Approved',             'Your day off on ' || TO_CHAR(CURRENT_DATE + 2, 'DD Mon') || ' is approved.',                          'INFO',    FALSE, 'roster',  NULL, CURRENT_TIMESTAMP - INTERVAL '1 day'),

        -- Sunil Yadav (trainee)
        (v_staff_sunil, 'Welcome Aboard!',                'Welcome to the housekeeping team! Your mentor is Rohit Verma for this week.',                        'INFO',    TRUE,  'system',  NULL, CURRENT_TIMESTAMP - INTERVAL '7 days'),
        (v_staff_sunil, 'Training Schedule',              'Week 2 training: Deep cleaning protocols. Shadow Lakshmi Devi from tomorrow.',                       'INFO',    FALSE, 'roster',  NULL, CURRENT_TIMESTAMP - INTERVAL '1 day'),
        (v_staff_sunil, 'Uniform Issued',                 'Your uniforms (3 sets) and safety kit have been issued. Report to Pooja Nair for induction.',         'INFO',    TRUE,  'system',  NULL, CURRENT_TIMESTAMP - INTERVAL '6 days'),

        -- Anita Desai (turndown specialist)
        (v_staff_anita, 'Turndown Checklist',              'Valley View — aromatherapy + dim lights. Azure Sands — chocolates + fresh towels. Saffron Sun — light tidy.', 'INFO', FALSE, 'task', NULL, CURRENT_TIMESTAMP - INTERVAL '3 hours'),
        (v_staff_anita, 'Guest Preference Alert',          'Valley View guest prefers lavender scent and no feather pillows on bed.',                         'INFO',    TRUE,  'system',  NULL, CURRENT_TIMESTAMP - INTERVAL '2 hours'),
        (v_staff_anita, 'Extended Shift',                  'Saturday shift extended to 11 PM for Diwali event setup. Overtime approved.',                      'INFO',    FALSE, 'roster',  NULL, CURRENT_TIMESTAMP - INTERVAL '3 days'),

        -- Raj Kumar (maintenance)
        (v_staff_raj, 'Urgent Repair',                     'Cloud-kissed Mountain Manor — fireplace damper stuck. VIP guest arriving tomorrow.',               'SYSTEM',  FALSE, 'property', p3,  CURRENT_TIMESTAMP - INTERVAL '6 hours'),
        (v_staff_raj, 'Maintenance Log',                   'Fireplace flue repaired and tested. Working order restored.',                                       'INFO',    TRUE,  'task',    NULL, CURRENT_TIMESTAMP - INTERVAL '2 hours'),
        (v_staff_raj, 'Scheduled Inspection',              'Coral Cove — glass floor structural inspection due today. Coordinate with dive team.',             'SYSTEM',  FALSE, 'property', p8,  CURRENT_TIMESTAMP - INTERVAL '1 hour'),
        (v_staff_raj, 'Parts Order',                       'Pool pump filter cartridges delivered. Schedule replacement for Azure Sands tomorrow.',             'INFO',    TRUE,  'system',  NULL, CURRENT_TIMESTAMP - INTERVAL '4 hours'),
        (v_staff_raj, 'Preventive Maintenance Due',        'AC filter cleaning due for all properties this week. Schedule slots.',                             'SYSTEM',  FALSE, 'system',  NULL, CURRENT_TIMESTAMP - INTERVAL '1 day'),

        -- Pooja Nair (housekeeping lead)
        (v_staff_pooja, 'Quality Report',                  'Daily inspections complete. 2 passed, 1 pending (Valley View deep clean in progress).',            'INFO',    FALSE, 'task',    NULL, CURRENT_TIMESTAMP - INTERVAL '2 hours'),
        (v_staff_pooja, 'Staff Attendance',                'All staff clocked in. Sunil Yadav on track with training. Suresh late by 10 mins (noted).',        'INFO',    TRUE,  'staff',   NULL, CURRENT_TIMESTAMP - INTERVAL '8 hours'),
        (v_staff_pooja, 'Supply Order',                    'Monthly inventory: 80% stocked. Need to order: eco-cleaner, lavender oil, premium toiletries.',    'SYSTEM',  FALSE, 'system',  NULL, CURRENT_TIMESTAMP - INTERVAL '1 day'),
        (v_staff_pooja, 'Weekly Report Ready',             'Housekeeping weekly summary generated. Occupancy: 72%. Avg turnaround: 2.5 hrs.',                  'INFO',    TRUE,  'report',  NULL, CURRENT_TIMESTAMP - INTERVAL '2 days'),
        (v_staff_pooja, 'Team Announcement',               'Team meeting Fri 9 AM — Q3 targets, new eco-products, safety refresher. Attendance mandatory.',     'INFO',    FALSE, 'system',  NULL, CURRENT_TIMESTAMP - INTERVAL '3 days')
    ) AS n(user_id, title, message, type, is_read, reference_type, reference_id, created_at)
    WHERE NOT EXISTS (
        SELECT 1 FROM notifications nt
        WHERE nt.user_id = n.user_id AND nt.title = n.title
          AND nt.created_at > CURRENT_TIMESTAMP - INTERVAL '14 days'
    );

    -- ============================================================================
    -- ACTIVATE PROPERTIES (staff can activate a property as their current context)
    -- ============================================================================
    -- Add audit log entries for property activations by staff (realistic usage)
    INSERT INTO audit_logs (user_id, action, entity_type, entity_id, details, ip_address, created_at)
    SELECT * FROM (VALUES
        (v_staff_rohit,   'ACTIVATE_PROPERTY', 'property', p1, '{"property":"Whispering Valleys Sanctuary","device":"Mobile App","location":"On-site"}',       '10.0.1.201', CURRENT_TIMESTAMP - INTERVAL '6 hours'),
        (v_staff_suresh,  'ACTIVATE_PROPERTY', 'property', p2, '{"property":"Azure Sands Coastal Villa","device":"Mobile App","location":"Pool Area"}',       '10.0.1.202', CURRENT_TIMESTAMP - INTERVAL '5 hours'),
        (v_staff_lakshmi, 'ACTIVATE_PROPERTY', 'property', p7, '{"property":"Golden Harvest Farmstead","device":"Tablet","location":"Main Farmhouse"}',       '10.0.1.203', CURRENT_TIMESTAMP - INTERVAL '4 hours'),
        (v_staff_pooja,   'ACTIVATE_PROPERTY', 'property', p1, '{"property":"Whispering Valleys Sanctuary","device":"Desktop","location":"Office"}',          '10.0.1.200', CURRENT_TIMESTAMP - INTERVAL '3 hours'),
        (v_staff_anita,   'ACTIVATE_PROPERTY', 'property', p1, '{"property":"Whispering Valleys Sanctuary","device":"Mobile App","location":"Valley View"}',   '10.0.1.204', CURRENT_TIMESTAMP - INTERVAL '2 hours'),
        (v_staff_raj,     'ACTIVATE_PROPERTY', 'property', p3, '{"property":"Cloud-kissed Mountain Manor","device":"Mobile App","location":"Manor Deck"}',    '10.0.1.205', CURRENT_TIMESTAMP - INTERVAL '1 hour'),
        (v_staff_rohit,   'UPDATE_TASK',       'task',     NULL, '{"taskId":"valley_view_clean","status":"IN_PROGRESS","startedAt":"06:30"}',                   '10.0.1.201', CURRENT_TIMESTAMP - INTERVAL '4 hours'),
        (v_staff_rohit,   'UPDATE_TASK',       'task',     NULL, '{"taskId":"terrace_linen","status":"COMPLETED","completedAt":"09:15"}',                       '10.0.1.201', CURRENT_TIMESTAMP - INTERVAL '1 hour'),
        (v_staff_suresh,  'UPDATE_TASK',       'task',     NULL, '{"taskId":"azure_clean","status":"COMPLETED","completedAt":"11:30"}',                         '10.0.1.202', CURRENT_TIMESTAMP - INTERVAL '3 hours'),
        (v_staff_lakshmi, 'UPDATE_TASK',       'task',     NULL, '{"taskId":"golden_harvest_clean","status":"COMPLETED","completedAt":"08:45"}',               '10.0.1.203', CURRENT_TIMESTAMP - INTERVAL '2 hours'),
        (v_staff_pooja,   'QUALITY_CHECK',     'task',     NULL, '{"property":"Golden Harvest","result":"PASS","score":96,"notes":"Exceeds standards"}',       '10.0.1.200', CURRENT_TIMESTAMP - INTERVAL '1 hour'),
        (v_staff_pooja,   'QUALITY_CHECK',     'task',     NULL, '{"property":"Saffron Sun","result":"PASS","score":92,"notes":"Minor touch-up on deck"}',     '10.0.1.200', CURRENT_TIMESTAMP - INTERVAL '2 hours'),
        (v_staff_raj,     'COMPLETE_MAINTENANCE','task',    NULL, '{"property":"Cloud-kissed","task":"fireplace_damper","status":"FIXED","partsCost":0}',       '10.0.1.205', CURRENT_TIMESTAMP - INTERVAL '2 hours'),
        (v_staff_sunil,   'CLOCK_IN',           'attendance', NULL, '{"method":"biometric","timestamp":"06:02","status":"on_time"}',                             '10.0.1.206', CURRENT_TIMESTAMP - INTERVAL '6 hours'),
        (v_staff_anita,   'CLOCK_IN',           'attendance', NULL, '{"method":"biometric","timestamp":"15:55","status":"early"}',                              '10.0.1.204', CURRENT_TIMESTAMP - INTERVAL '2 hours')
    ) AS al(user_id, action, entity_type, entity_id, details, ip_address, created_at)
    WHERE NOT EXISTS (
        SELECT 1 FROM audit_logs a
        WHERE a.user_id = al.user_id AND a.action = al.action
          AND a.created_at = al.created_at::timestamp
    );

END $$;
