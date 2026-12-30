-- RapidMed Production PostgreSQL Schema (Ready for Node.js / Go / FastAPI)

CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    full_name VARCHAR(120) NOT NULL,
    phone_number VARCHAR(20) UNIQUE NOT NULL,
    device_fingerprint VARCHAR(128),
    terms_accepted_at TIMESTAMPTZ NOT NULL,
    upi_mandate_id VARCHAR(128),
    upi_mandate_active BOOLEAN DEFAULT FALSE,
    blood_group VARCHAR(12) DEFAULT 'Not Set',
    allergies TEXT DEFAULT 'None listed',
    sos_contact_name VARCHAR(120),
    sos_contact_phone VARCHAR(20),
    deletion_locked BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE user_memberships (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id) ON DELETE RESTRICT,
    plan_id VARCHAR(40) NOT NULL,
    tenure_code VARCHAR(20) NOT NULL, -- MONTHLY, QUARTERLY, HALF_YEARLY, YEARLY
    amount_paid_inr INT NOT NULL,
    payment_ref VARCHAR(120),
    started_at TIMESTAMPTZ DEFAULT NOW(),
    expires_at TIMESTAMPTZ NOT NULL,
    rides_used INT DEFAULT 0,
    free_nurses_used INT DEFAULT 0,
    free_beds_used INT DEFAULT 0,
    free_doctors_used INT DEFAULT 0,
    status VARCHAR(20) DEFAULT 'ACTIVE'
);

CREATE TABLE dispatches_and_invoices (
    invoice_id VARCHAR(32) PRIMARY KEY,
    booking_id VARCHAR(32) UNIQUE NOT NULL,
    user_id UUID REFERENCES users(id) ON DELETE RESTRICT,
    invoice_type VARCHAR(20) NOT NULL, -- DISPATCH or MEMBERSHIP
    city VARCHAR(60) NOT NULL,
    pickup_address TEXT NOT NULL,
    pickup_lat DOUBLE PRECISION,
    pickup_lon DOUBLE PRECISION,
    hospital_name VARCHAR(160) NOT NULL,
    ambulance_tier VARCHAR(60) NOT NULL,
    vehicle_plate VARCHAR(32),
    original_base_fare INT NOT NULL,
    discount_amount INT DEFAULT 0,
    nurse_charge INT DEFAULT 0,
    priority_bed_charge INT DEFAULT 0,
    doctor_charge INT DEFAULT 0,
    total_payable INT NOT NULL,
    due_by TIMESTAMPTZ NOT NULL,
    is_paid BOOLEAN DEFAULT FALSE,
    paid_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE covered_family_members (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    primary_user_id UUID REFERENCES users(id) ON DELETE CASCADE,
    full_name VARCHAR(120) NOT NULL,
    relation VARCHAR(40) NOT NULL,
    age INT,
    phone_number VARCHAR(20),
    blood_group VARCHAR(12),
    medical_conditions TEXT,
    created_at TIMESTAMPTZ DEFAULT NOW()
);
