CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    name VARCHAR(100) NOT NULL,
    phone VARCHAR(20),
    role VARCHAR(20) NOT NULL CHECK (role IN ('SUPER_ADMIN', 'ADMIN', 'CUSTOMER', 'ACCOUNTANT', 'STAFF')),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    profile_image_url VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE properties (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    description TEXT,
    property_type VARCHAR(50) NOT NULL CHECK (property_type IN ('VILLA', 'APARTMENT', 'PENTHOUSE', 'CABIN', 'TREEHOUSE', 'TENT', 'ROOM')),
    location VARCHAR(300),
    price_per_night DECIMAL(10, 2) NOT NULL,
    max_guests INTEGER NOT NULL DEFAULT 2,
    bedrooms INTEGER NOT NULL DEFAULT 1,
    bathrooms INTEGER NOT NULL DEFAULT 1,
    area_sqm DECIMAL(8, 2),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    is_available BOOLEAN NOT NULL DEFAULT TRUE,
    rating DECIMAL(2, 1) DEFAULT 0.0,
    review_count INTEGER DEFAULT 0,
    amenities TEXT,
    house_rules TEXT,
    check_in_time VARCHAR(10) DEFAULT '14:00',
    check_out_time VARCHAR(10) DEFAULT '11:00',
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE property_images (
    id BIGSERIAL PRIMARY KEY,
    property_id BIGINT NOT NULL REFERENCES properties(id) ON DELETE CASCADE,
    image_url VARCHAR(500) NOT NULL,
    caption VARCHAR(200),
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    sort_order INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE bookings (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    property_id BIGINT NOT NULL REFERENCES properties(id),
    check_in_date DATE NOT NULL,
    check_out_date DATE NOT NULL,
    guests_count INTEGER NOT NULL DEFAULT 1,
    total_amount DECIMAL(12, 2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'CONFIRMED', 'CHECKED_IN', 'CHECKED_OUT', 'CANCELLED', 'REFUNDED')),
    special_requests TEXT,
    ota_platform VARCHAR(50),
    ota_booking_ref VARCHAR(100),
    coupon_id BIGINT,
    discount_amount DECIMAL(10, 2) DEFAULT 0.00,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE payments (
    id BIGSERIAL PRIMARY KEY,
    booking_id BIGINT NOT NULL REFERENCES bookings(id),
    user_id BIGINT NOT NULL REFERENCES users(id),
    amount DECIMAL(12, 2) NOT NULL,
    payment_method VARCHAR(50),
    payment_status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (payment_status IN ('PENDING', 'COMPLETED', 'FAILED', 'REFUNDED', 'PARTIALLY_REFUNDED')),
    transaction_id VARCHAR(200),
    paid_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE coupons (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    description TEXT,
    discount_type VARCHAR(10) NOT NULL CHECK (discount_type IN ('PERCENTAGE', 'FIXED')),
    discount_value DECIMAL(10, 2) NOT NULL,
    min_booking_amount DECIMAL(10, 2) DEFAULT 0.00,
    max_discount DECIMAL(10, 2),
    usage_limit INTEGER,
    used_count INTEGER DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    valid_from TIMESTAMP NOT NULL,
    valid_until TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE favorites (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    property_id BIGINT NOT NULL REFERENCES properties(id) ON DELETE CASCADE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE(user_id, property_id)
);

CREATE TABLE notifications (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    title VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,
    type VARCHAR(30) NOT NULL DEFAULT 'INFO' CHECK (type IN ('BOOKING', 'PAYMENT', 'SYSTEM', 'PROMO', 'REMINDER', 'INFO')),
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    reference_type VARCHAR(50),
    reference_id BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE calendar_blocks (
    id BIGSERIAL PRIMARY KEY,
    property_id BIGINT NOT NULL REFERENCES properties(id) ON DELETE CASCADE,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    reason VARCHAR(300),
    block_type VARCHAR(20) NOT NULL DEFAULT 'MAINTENANCE' CHECK (block_type IN ('MAINTENANCE', 'BLOCKED', 'OTA_BOOKED')),
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE housekeeping_tasks (
    id BIGSERIAL PRIMARY KEY,
    property_id BIGINT NOT NULL REFERENCES properties(id),
    assigned_to BIGINT REFERENCES users(id),
    task_type VARCHAR(30) NOT NULL CHECK (task_type IN ('CLEANING', 'DEEP_CLEAN', 'MAINTENANCE', 'INSPECTION', 'LINEN_CHANGE', 'RESTOCK')),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'IN_PROGRESS', 'COMPLETED', 'VERIFIED', 'CANCELLED')),
    priority VARCHAR(10) NOT NULL DEFAULT 'MEDIUM' CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT')),
    scheduled_date DATE,
    notes TEXT,
    completed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE rosters (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    shift_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    role_duty VARCHAR(100),
    notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE audit_logs (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT REFERENCES users(id),
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(50),
    entity_id BIGINT,
    details TEXT,
    ip_address VARCHAR(50),
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE ota_configs (
    id BIGSERIAL PRIMARY KEY,
    platform VARCHAR(50) NOT NULL UNIQUE CHECK (platform IN ('AIRBNB', 'BOOKING_COM', 'EXPEDIA', 'AGODA', 'VRBO')),
    is_connected BOOLEAN NOT NULL DEFAULT FALSE,
    api_key_encrypted TEXT,
    webhook_secret TEXT,
    sync_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    last_sync_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE concierge_requests (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    booking_id BIGINT REFERENCES bookings(id),
    request_type VARCHAR(30) NOT NULL CHECK (request_type IN ('TRANSPORT', 'DINING', 'SPA', 'ACTIVITY', 'OTHER')),
    description TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    preferred_date_time TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE refunds (
    id BIGSERIAL PRIMARY KEY,
    booking_id BIGINT NOT NULL REFERENCES bookings(id),
    user_id BIGINT NOT NULL REFERENCES users(id),
    processed_by BIGINT REFERENCES users(id),
    amount DECIMAL(12, 2) NOT NULL,
    reason TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'PROCESSED', 'REJECTED')),
    processed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE invoices (
    id BIGSERIAL PRIMARY KEY,
    booking_id BIGINT NOT NULL REFERENCES bookings(id),
    user_id BIGINT NOT NULL REFERENCES users(id),
    invoice_number VARCHAR(50) NOT NULL UNIQUE,
    subtotal DECIMAL(12, 2) NOT NULL,
    tax_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    discount_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    total_amount DECIMAL(12, 2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SENT', 'PAID', 'CANCELLED', 'REFUNDED')),
    due_date DATE,
    paid_at TIMESTAMP,
    notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

-- Seed data: Default Super Admin
-- Password: admin123 (BCrypt hash)
INSERT INTO users (email, password, name, phone, role, is_active)
VALUES ('superadmin@vspnest.com',
        '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy',
        'Super Admin',
        '+1-555-0100',
        'SUPER_ADMIN',
        TRUE);

-- Seed data: Sample properties
INSERT INTO properties (name, description, property_type, location, price_per_night, max_guests, bedrooms, bathrooms, area_sqm, amenities)
VALUES
('Sunset Villa', 'Luxurious beachfront villa with stunning ocean views', 'VILLA', 'Bali, Indonesia', 450.00, 8, 4, 3, 250.00, '["WiFi","Pool","AC","Kitchen","Parking","Beach Access"]'),
('Mountain Cabin', 'Cozy cabin nestled in the pine forest', 'CABIN', 'Swiss Alps, Switzerland', 280.00, 4, 2, 1, 80.00, '["WiFi","Fireplace","Kitchen","Parking","Hiking Trails"]'),
('Penthouse Suite', 'Modern penthouse with panoramic city views', 'PENTHOUSE', 'Dubai, UAE', 890.00, 6, 3, 2, 180.00, '["WiFi","Pool","AC","Gym","Concierge","Valet Parking"]'),
('Treehouse Retreat', 'Magical treehouse experience in the canopy', 'TREEHOUSE', 'Costa Rica', 195.00, 2, 1, 1, 35.00, '["WiFi","Kitchen","Breakfast Included","Nature Trails"]');

-- Seed data: Property images
INSERT INTO property_images (property_id, image_url, caption, is_primary, sort_order) VALUES
(1, 'https://images.unsplash.com/photo-1580587771525-78b9dba3b9fb?w=800', 'Sunset Villa - Exterior', TRUE, 1),
(1, 'https://images.unsplash.com/photo-1571896349842-9c6b5e27d6e0?w=800', 'Sunset Villa - Living Room', FALSE, 2),
(1, 'https://images.unsplash.com/photo-1613490493576-7fde63acd811?w=800', 'Sunset Villa - Bedroom', FALSE, 3),
(2, 'https://images.unsplash.com/photo-1476514525535-07fb3b4ae5f1?w=800', 'Mountain Cabin - Front View', TRUE, 1),
(2, 'https://images.unsplash.com/photo-1502672260266-1c1ef2d93688?w=800', 'Mountain Cabin - Interior', FALSE, 2),
(3, 'https://images.unsplash.com/photo-1613490493576-7fde63acd811?w=800', 'Penthouse Suite - View', TRUE, 1),
(4, 'https://images.unsplash.com/photo-1502672260266-1c1ef2d93688?w=800', 'Treehouse Retreat', TRUE, 1);

-- Seed data: Sample coupons
INSERT INTO coupons (code, description, discount_type, discount_value, min_booking_amount, max_discount, usage_limit, valid_from, valid_until) VALUES
('WELCOME10', '10% off for new customers', 'PERCENTAGE', 10.00, 100.00, 50.00, 100, NOW(), NOW() + INTERVAL '30 days'),
('FLAT50', 'Flat $50 off on bookings over $300', 'FIXED', 50.00, 300.00, NULL, 50, NOW(), NOW() + INTERVAL '30 days'),
('SUMMER20', '20% off summer special', 'PERCENTAGE', 20.00, 200.00, 100.00, 200, NOW(), NOW() + INTERVAL '60 days');

-- Seed data: OTA configs
INSERT INTO ota_configs (platform, is_connected, sync_enabled) VALUES
('AIRBNB', FALSE, TRUE),
('BOOKING_COM', FALSE, TRUE),
('EXPEDIA', FALSE, TRUE),
('AGODA', FALSE, TRUE),
('VRBO', FALSE, TRUE);
