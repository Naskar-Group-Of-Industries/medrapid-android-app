# RapidMed v4 — Native Android App

Minimalist monochrome black, white & grey emergency ambulance dispatch app.

## Key Upgrades in v4
- **Zero-API-Key Monochrome Street Map**: Switched from CARTO (which required an API key) to OpenStreetMap (`TileSourceFactory.MAPNIK`) with an Android `ColorMatrixColorFilter` for a crisp Uber-style black/white/grey street map and scoped-storage cache configuration for Android 14/15.
- **Redesigned 3-Step Onboarding, Login/Sign Up & Terms Flow**:
  1. Editorial minimalist Welcome landing screen (`Get Started` / `Sign In`).
  2. Clean Sign Up & Log In screen with segmented toggle and individual 4-box OTP input.
  3. Dedicated 24-Hour Post-Pay Legal Commitment step with visual timeline (`₹0 Now -> ER Care -> Pay in 24h`), expandable full Terms sheet, UPI AutoPay backup toggle, and digital signature card.
- **Landing Map UI Polish**: Dark readable status bar icons (`SystemBarStyle.light`), unclipped bottom sheet, all 3 ambulance tiers visible side-by-side without scrolling, and Uber/Rapido live navigation.
