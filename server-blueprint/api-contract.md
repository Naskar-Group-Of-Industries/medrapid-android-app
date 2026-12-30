# RapidMed Backend REST API Contract (v1)

Flip `BackendConfig.USE_LIVE_BACKEND = true` and set `BackendConfig.BASE_URL` in `app/src/main/java/com/rapidmed/app/data/BackendApiClient.kt`.

## Auth & Verification
- `POST /v1/auth/send-otp` — Body: `{ "phone": "+91XXXXXXXXXX" }`
- `POST /v1/auth/verify-otp` — Body: `{ "phone": "+91XXXXXXXXXX", "otp": "1234", "fullName": "..." }` -> Returns `{ "token": "jwt", "user": {...} }`
- `POST /v1/auth/accept-terms` — Body: `{ "upiMandateLinked": true, "termsVersion": "2026-v1" }`

## Dispatch & Live Navigation
- `GET /v1/cities/{city}/hospitals` — Returns live listed hospitals, ICU beds, and on-duty emergency doctors.
- `POST /v1/dispatch/create` — Body: `{ "city", "pickup", "pickupLat", "pickupLon", "hospitalId", "ambulanceTierId", "includeNurse", "includePriorityBed", "includeCriticalDoctor" }` -> Returns assigned vehicle, 4-digit PIN, and post-pay invoice ID.

## Memberships & Quotas
- `POST /v1/memberships/checkout` — Body: `{ "planId": "family_1499", "tenure": "QUARTERLY", "paymentMethod": "UPI" }` -> Returns Razorpay/Cashfree order or confirmed membership receipt.
- `GET /v1/memberships/quotas` — Returns remaining fair-use limits for the active tenure.

## Invoices & 24h Post-Pay Settlement
- `GET /v1/invoices` — Lists user dispatch bills and membership receipts.
- `POST /v1/invoices/{invoiceId}/pay` — Settles unpaid post-pay invoice and updates account clearance.
