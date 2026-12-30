# RapidMed v11 — Native Android App (120Hz • Realistic Radio • Family Members • Slideable Nav)

Minimalist monochrome black, white & grey emergency ambulance dispatch Android app.

## What's New in v11
- **Realistic GTA-Style Female Radio Voice (Real-Time DSP Bandpass Audio Pipeline)**:
  - Synthesizes high-quality female speech via `TextToSpeech.synthesizeToFile(...)` and processes the raw PCM through a 320–3300 Hz VHF radio bandpass filter, soft-clipping radio compressor, subtle carrier bed noise, and dual-tone tactical PTT squelch via `AudioTrack`.
- **Every-30-Seconds Live Location & Traffic Telemetry**:
  - Dedicated `TrafficAnalyzer` evaluates vehicle speed (km/h), free-flow road speed, time-of-day congestion, and remaining distance every 30 seconds, updating both the UI and speaking live radio updates on distance, speed, traffic, and ETA.
  - Refreshes user GPS location cleanly every 30 seconds.
- **Fixed Blank Map Callout Bubble**:
  - Disabled OSMDroid's default `Polyline` `BasicInfoWindow`, routed polyline taps directly to map enlarge/minimize, and suppressed all marker info windows.
- **Plan-Based Covered Family Members (Replaced Radio Card in Account)**:
  - Removed the cluttering Radio card from Account.
  - Added full plan-enforced **Covered Family Members** management (Name, Relation, Age, Phone, Blood Group, Allergies/Conditions) up to each plan's exact slot limit (0 extra on Free/Lite, +1 on Plus, +3 on Family/Senior Care, +5 on Prime, +7 on Black) + Patient picker on the dispatch sheet.
- **Slideable Smooth Bottom Navigation Bar + HorizontalPager**:
  - Drag your thumb directly across the bottom nav bar to slide the indicator pill smoothly across tabs with spring physics and haptic feedback, or swipe pages directly on Hospitals/Pass/Account.
- **Native 120Hz High-Refresh-Rate Support**:
  - Requests the display's maximum supported refresh rate mode (`preferredDisplayModeId` & `preferredRefreshRate`) with hardware acceleration and `@Immutable` Compose state.
