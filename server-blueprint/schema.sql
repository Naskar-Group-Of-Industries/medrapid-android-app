-- ============================================================================
-- RAPIDMED MULTI-APP ECOSYSTEM POSTGRESQL SCHEMA (v12 PRODUCTION)
-- Connects: 1. Patient App | 2. Driver Fleet App | 3. Hospital Command App | 4. Nurse & Doctor Clinical App
-- ============================================================================

-- 1. Core Verified Patient Accounts
CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    full_name VARCHAR(120) NOT NULL,
    phone_number VARCHAR(20) UNIQUE NOT NULL,
    device_fingerprint VARCHAR(128),
    terms_accepted_at TIMESTAMPTZ NOT NULL,
    terms_version VARCHAR(24) DEFAULT '2026-v12',
    upi_mandate_id VARCHAR(128),
    upi_mandate_active BOOLEAN DEFAULT FALSE,
    blood_group VARCHAR(12) DEFAULT 'Not Set',
    allergies TEXT DEFAULT 'None listed',
    sos_contact_name VARCHAR(120),
    sos_contact_phone VARCHAR(20),
    deletion_locked BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- 2. Covered Family Members (Enforced by Active Membership Plan Slots)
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

-- 3. Membership Subscriptions & Fair-Use Quotas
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
    status VARCHAR(20) DEFAULT 'ACTIVE'
);

-- 4. Partner Hospitals (Updated live by Hospital Command App)
CREATE TABLE hospitals (
    id VARCHAR(48) PRIMARY KEY,
    city VARCHAR(60) NOT NULL,
    name VARCHAR(160) NOT NULL,
    area VARCHAR(160) NOT NULL,
    lat DOUBLE PRECISION NOT NULL,
    lon DOUBLE PRECISION NOT NULL,
    icu_beds_free INT DEFAULT 0,
    emergency_wait_mins INT DEFAULT 5,
    accepting_emergencies BOOLEAN DEFAULT TRUE,
    desk_phone VARCHAR(20),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

-- 5. On-Duty Hospital Emergency Doctors (Managed by Hospital App)
CREATE TABLE hospital_doctors (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id VARCHAR(48) REFERENCES hospitals(id) ON DELETE CASCADE,
    full_name VARCHAR(120) NOT NULL,
    specialty VARCHAR(120) NOT NULL,
    on_duty BOOLEAN DEFAULT TRUE,
    shift_label VARCHAR(40) DEFAULT 'On Duty Now',
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

-- 6. Ambulance Drivers & Fleet Units (Managed by Driver App)
CREATE TABLE ambulance_drivers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    full_name VARCHAR(120) NOT NULL,
    phone_number VARCHAR(20) UNIQUE NOT NULL,
    city VARCHAR(60) NOT NULL,
    vehicle_plate VARCHAR(32) UNIQUE NOT NULL,
    ambulance_tier VARCHAR(20) NOT NULL, -- bls, icu, trauma
    rating NUMERIC(2,1) DEFAULT 4.9,
    is_online BOOLEAN DEFAULT FALSE,
    is_on_trip BOOLEAN DEFAULT FALSE,
    current_lat DOUBLE PRECISION,
    current_lon DOUBLE PRECISION,
    speed_kmh INT DEFAULT 0,
    last_ping_at TIMESTAMPTZ DEFAULT NOW()
);

-- 7. On-Board Nurses & Emergency Dispatch Doctors (Managed by Clinical Crew App)
CREATE TABLE clinical_crew (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    role VARCHAR(20) NOT NULL, -- NURSE or DOCTOR
    full_name VARCHAR(120) NOT NULL,
    license_number VARCHAR(64) NOT NULL,
    specialty VARCHAR(120),
    phone_number VARCHAR(20) UNIQUE NOT NULL,
    city VARCHAR(60) NOT NULL,
    is_available BOOLEAN DEFAULT FALSE,
    current_lat DOUBLE PRECISION,
    current_lon DOUBLE PRECISION,
    last_ping_at TIMESTAMPTZ DEFAULT NOW()
);

-- 8. Live Multi-App Emergency Dispatches (Single Source of Truth Across All 4 Apps)
CREATE TABLE dispatches (
    booking_id VARCHAR(32) PRIMARY KEY,
    invoice_id VARCHAR(32) UNIQUE NOT NULL,
    user_id UUID REFERENCES users(id) ON DELETE RESTRICT,
    patient_name VARCHAR(120) NOT NULL,
    patient_blood_group VARCHAR(16),
    patient_medical_notes TEXT,
    triage_severity VARCHAR(20) NOT NULL DEFAULT 'URGENT', -- STANDARD, URGENT, CRITICAL
    city VARCHAR(60) NOT NULL,
    pickup_address TEXT NOT NULL,
    pickup_lat DOUBLE PRECISION NOT NULL,
    pickup_lon DOUBLE PRECISION NOT NULL,
    hospital_id VARCHAR(48) REFERENCES hospitals(id),
    ambulance_tier VARCHAR(20) NOT NULL,
    boarding_pin VARCHAR(6) NOT NULL,
    phase VARCHAR(32) NOT NULL DEFAULT 'SEARCHING', -- SEARCHING, ARRIVING_TO_PICKUP, EN_ROUTE_TO_HOSPITAL, ARRIVED_AT_HOSPITAL, CANCELLED

    -- Cross-App Assignments & Handshakes
    driver_id UUID REFERENCES ambulance_drivers(id),
    driver_status VARCHAR(32) DEFAULT 'MATCHING',
    hospital_ack_status VARCHAR(32) DEFAULT 'ALERTING',
    reserved_bed_label VARCHAR(40),
    receiving_doctor_name VARCHAR(120),
    nurse_requested BOOLEAN DEFAULT FALSE,
    nurse_id UUID REFERENCES clinical_crew(id),
    nurse_status VARCHAR(32) DEFAULT 'NOT_REQUESTED',
    doctor_requested BOOLEAN DEFAULT FALSE,
    doctor_id UUID REFERENCES clinical_crew(id),
    doctor_status VARCHAR(32) DEFAULT 'NOT_REQUESTED',
    escalated_mid_trip BOOLEAN DEFAULT FALSE,

    created_at TIMESTAMPTZ DEFAULT NOW(),
    boarded_at TIMESTAMPTZ,
    handover_at TIMESTAMPTZ
);

-- 9. Immutable Life-Critical Audit Log (For Legal Compliance & Recovery)
CREATE TABLE dispatch_events_audit (
    id BIGSERIAL PRIMARY KEY,
    booking_id VARCHAR(32) REFERENCES dispatches(booking_id) ON DELETE CASCADE,
    actor_role VARCHAR(20) NOT NULL, -- PATIENT, DRIVER, HOSPITAL, NURSE, DOCTOR, SYSTEM
    event_type VARCHAR(48) NOT NULL,
    payload JSONB NOT NULL,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- 10. Post-Pay Invoices & Legal Overdue Tracking
CREATE TABLE invoices (
    invoice_id VARCHAR(32) PRIMARY KEY,
    booking_id VARCHAR(32),
    user_id UUID REFERENCES users(id) ON DELETE RESTRICT,
    invoice_type VARCHAR(20) NOT NULL, -- DISPATCH or MEMBERSHIP
    original_base_fare INT NOT NULL,
    ambulance_discount INT DEFAULT 0,
    nurse_charge INT DEFAULT 0,
    priority_bed_charge INT DEFAULT 0,
    doctor_charge INT DEFAULT 0,
    overdue_surcharge_inr INT DEFAULT 0, -- +350 INR per 15 mins past due_by
    total_payable INT NOT NULL,
    due_by TIMESTAMPTZ NOT NULL,
    is_paid BOOLEAN DEFAULT FALSE,
    paid_at TIMESTAMPTZ,
    legal_notice_status VARCHAR(32) DEFAULT 'NONE',
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- 11. SOS Panic Beacons
CREATE TABLE sos_alerts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_id VARCHAR(32),
    user_id UUID REFERENCES users(id),
    lat DOUBLE PRECISION,
    lon DOUBLE PRECISION,
    reason TEXT,
    resolved BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMPTZ DEFAULT NOW()
);
