# RapidMed 4-App Real-Time Ecosystem Protocol (v12)

This protocol defines how **RapidMed Patient App** connects to the 3 companion apps via one unified backend API + WebSocket broker.

## App Roles (`X-RapidMed-Role` Header on Every Request)
1. `PATIENT` — **RapidMed Patient App** (this Android app)
2. `DRIVER` — **RapidMed Driver & Ambulance Fleet App**
3. `HOSPITAL` — **RapidMed Hospital Command & Emergency Desk App**
4. `CLINICAL_CREW` — **RapidMed Nurse & Emergency Doctor App** (supports `NURSE` and `DOCTOR` sub-roles)

---

## Standard HTTP Headers Sent by Patient App
- `Content-Type: application/json; charset=UTF-8`
- `Authorization: Bearer <jwt_token>`
- `X-RapidMed-Role: PATIENT`
- `X-App-Version: 12.0.0`
- `X-Device-Id: <android_device_hash>`
- `Idempotency-Key: <unique_uuid_per_action>` (prevents duplicate ambulance dispatches on flaky mobile networks)

---

## Shared REST Endpoints

### 1. Health & Auth
- `GET  /v1/health` -> `{ "status": "ok", "services": ["dispatch", "ws", "billing"] }`
- `POST /v1/auth/send-otp` -> `{ "phone": "+91XXXXXXXXXX" }`
- `POST /v1/auth/verify-otp` -> `{ "phone", "otp", "fullName", "role": "PATIENT" }` -> returns `{ "token": "<jwt>" }`
- `POST /v1/auth/accept-terms` -> `{ "phone", "upiMandateLinked", "termsVersion": "2026-v12" }`

### 2. Patient App <-> Hospital App Sync
- `GET  /v1/cities/{city}/hospitals` -> Live ICU beds, wait times, and on-duty doctors published by the **Hospital Command App**.
- `POST /v1/patient/medical-id` -> Syncs blood group, allergies & SOS contact so Driver, Nurse, Doctor & Hospital see it immediately on dispatch.
- `POST /v1/patient/family` -> Syncs covered family roster.

### 3. Dispatch Creation & Mid-Trip Life-Critical Escalation
- `POST /v1/dispatch/create` -> Broadcasts simultaneously to:
  - Nearest online **Driver App** units matching `ambulanceTier`
  - Destination **Hospital Command App** (`HOSPITAL_PREALERT`)
  - Available **Nurse / Doctor Clinical App** crew if requested
- `GET  /v1/dispatch/{bookingId}/state` -> Polling fallback if WebSocket drops.
- `POST /v1/dispatch/{bookingId}/escalate-doctor` -> Mid-trip urgent escalation when patient becomes uncontrollable; dispatches nearest emergency MD and alerts Hospital Trauma Desk.
- `POST /v1/dispatch/{bookingId}/sos` -> High-priority life-safety panic alert with live GPS.

### 4. Billing & Memberships
- `POST /v1/memberships/checkout` -> Activates plan & resets quotas.
- `POST /v1/invoices/{invoiceId}/pay` -> Settles 24h post-pay bill.

---

## Real-Time WebSocket Channel (Multi-App Live Handshake)
**URL:** `wss://api.rapidmed.in/v1/ws/dispatch/{bookingId}?role=PATIENT&token={jwt}`

### Server -> Patient App JSON Events (Triggered by Driver, Hospital & Nurse/Doctor Apps)

```json
// 1. Sent when Driver App accepts the emergency
{
  "event": "DRIVER_ACCEPTED",
  "driverName": "R. Ahmed",
  "driverPhone": "+919876543210",
  "driverRating": "4.9",
  "vehiclePlate": "AS-11-ICU-4821",
  "lat": 24.8211,
  "lon": 92.7944
}

// 2. Sent every 3-5 seconds from Driver App GPS
{
  "event": "DRIVER_LOCATION_UPDATE",
  "lat": 24.8190,
  "lon": 92.7962,
  "speedKmh": 38,
  "remainingMeters": 920,
  "remainingMins": 2,
  "trafficLevel": "Light Traffic",
  "instruction": "Turn left onto Hospital Road",
  "direction": "left"
}

// 3. Sent when Hospital Command App acknowledges pre-alert & locks bed
{
  "event": "HOSPITAL_ACK",
  "status": "BED_LOCKED",
  "reservedBed": "Trauma Bed #4",
  "receivingDoctor": "Dr. A. Debnath"
}

// 4. Sent when Clinical Crew App Nurse accepts duty
{
  "event": "NURSE_UPDATE",
  "nurseName": "Sr. Nurse P. Devi",
  "status": "ASSIGNED"
}

// 5. Sent when Clinical Crew App Emergency Doctor accepts critical dispatch
{
  "event": "DOCTOR_UPDATE",
  "doctorName": "Dr. R. Choudhury (MD)",
  "status": "EN_ROUTE"
}

// 6. Sent when Driver App verifies the 4-digit Start PIN at pickup
{
  "event": "PHASE_CHANGE",
  "phase": "EN_ROUTE_TO_HOSPITAL"
}

// 7. Sent when Hospital Command App confirms patient handover
{
  "event": "PHASE_CHANGE",
  "phase": "ARRIVED_AT_HOSPITAL"
}
```
