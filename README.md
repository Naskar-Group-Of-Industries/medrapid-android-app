# RapidMed v7 — Native Android App (Production Architecture)

Minimalist black, white & grey emergency ambulance dispatch Android app built with Kotlin & Jetpack Compose.

## What's New in v7
- **Indian-Market Realistic Pricing & Tenures**: Rapid Free (₹0) + 6 Paid Plans starting at **₹79/month** up to **₹1,299/month** with **Monthly / 3 Months (-12%) / 6 Months (-20%) / Annual (-30%)** tenures.
- **Anti-Loss Quota Engine**: Per-cycle usage limits on Free Nurses, Priority Beds, Critical Doctors, and discounted ambulance trips (plus per-trip rupee caps) tracked automatically so the platform never runs at a loss.
- **Fixed-Size 3D Flip Membership Cards + Buy Now Checkout**: Tap any plan card to flip in 3D (`graphicsLayer` spring animation) and inspect extended features & fair-use limits without changing card size. Includes full **Buy Now** checkout modal.
- **Visible Ambulance Pricing Discounts**: Paid plans show strikethrough base fare, discounted fare, and exact `% OFF` badges directly on the ambulance selector cards.
- **Automatic Itemized Billing & Native PDF Downloads**: Generates an itemized bill after every dispatch and membership purchase with 1-tap **Download PDF** directly to `Downloads/RapidMed/` using Android `PdfDocument` + `MediaStore.Downloads`.
- **Backend-Ready Server Layer**: `BackendApiClient.kt` + `server-blueprint/` (PostgreSQL schema + REST API contract) ready to connect with a single config switch.
