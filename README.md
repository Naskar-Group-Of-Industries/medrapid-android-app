# RapidMed v12 — Production Patient App (4-App Multi-Service Ecosystem Ready)

Minimalist monochrome black, white & grey life-critical emergency ambulance dispatch app.

## Production Retouch (v12)
- **100% Backend-Ready Network Stack (`OkHttp 4.12` + `BackendApiClient.kt` + `SyncOutboxQueue.kt`)**:
  - Full REST integration for OTP auth, live hospital/ICU/doctor sync, emergency dispatch with complete patient Medical ID payload, mid-trip doctor escalation, SOS panic alerts, family sync, membership checkout, and 24-hour invoice settlement.
  - Idempotency keys (`Idempotency-Key`) + exponential backoff retries + persistent **Offline Sync Outbox** so zero life-critical requests are ever dropped on weak cellular networks.
  - Runtime Server Config & Health Checker accessible directly inside Account -> **Server Connection** (switch between Sandbox and your live staging/production server URL without rebuilding the APK).
- **Real-Time Multi-App WebSocket Bridge (`RealtimeDispatchSocket.kt` + `EcosystemContract.kt`)**:
  - Shared event protocol engineered to connect seamlessly with 3–4 companion apps:
    1. **RapidMed Patient App** (`PATIENT`) — this app
    2. **RapidMed Driver & Fleet App** (`DRIVER`) — live GPS stream, trip accept, 4-digit PIN boarding verification
    3. **RapidMed Hospital Command App** (`HOSPITAL`) — live ICU/doctor status, ER pre-alert acknowledgment, reserved bed assignment, handover & co-billing
    4. **RapidMed Clinical Crew App** (`NURSE` & `DOCTOR`) — on-board nurse assignment, critical uncontrollable-patient doctor escalation, live patient Medical ID viewer
  - Includes a **Live Multi-App Crew Sync Strip** on active trips showing real-time confirmation status across Driver, Hospital Desk, Nurse, and Doctor apps.
- **Life-Critical Safety Completeness**:
  - **Triage Urgency Selector (`Standard` | `Urgent` | `Critical`)** sent to Driver, Hospital, and Clinical Crew apps before arrival.
  - **Mid-Trip Critical Doctor Escalation** if a patient worsens while waiting or en route.
  - **Active Trip Crash/Kill Recovery**: Ongoing emergencies persist locally and resume automatically if the app restarts.
  - **112 / 108 National Emergency Fail-Safe** always 1 tap away if private network/fleet is unreachable.
