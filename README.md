# RapidMed v6 — Native Android App

Minimalist monochrome black, white & grey emergency ambulance dispatch app.

## What's Fixed & Added in v6
- **Landing Page Architecture Rebuilt (Zero Overlap & Alignment Bugs)**:
  - Split-pane responsive map viewport (`Column` with `Modifier.weight(1f)` map container + crisp bottom sheet) so the user's GPS pin, Pick-on-Map crosshair, and route are **always centered in the visible map area**—never hidden behind the bottom sheet.
  - Sleek Uber-style connected 2-stop Route Card (Pickup -> Hospital) with zero wasted height.
  - Non-janky map updates (overlays only rebuild when coordinates or route change, preserving smooth pan/zoom/tap gestures).
  - Live GPS tracking automatically activates the instant permission is granted (`DisposableEffect(hasLocationPermission)`).
  - Scroll-safe Welcome screen (`WelcomeHeroStep`) that adapts cleanly to any screen size or font scale.
- **New `Rapid Free` (₹0/month) Plan + Working Emergency Medical ID**:
  - Added **Rapid Free (₹0/mo)** as a full tier in the Pass tab with zero platform fees, live hospital/doctor status, 24h post-pay, SOS family trip sharing, and an editable **Emergency Medical ID** (Blood Group, Allergies, Emergency Contact) saved in Account.
