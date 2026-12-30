# Naskar MedRapid — Native Android App (Kotlin + Jetpack Compose)
**A Venture by Naskar Group Of Industries**

Native Android application for instant cab-style ambulance dispatch, live listed hospitals with Emergency Bay doctor availability, MedPass Premium membership benefits, on-board nurse service, special emergency appointments, and critical doctor-with-ambulance escalation.

## How to Build the APK on GitHub (No PC Required)
1. Push this unzipped folder to a GitHub repository under your **Naskar Group Of Industries** organization.
2. Open your repository on GitHub -> tap the **Actions** tab.
3. Click **Build Naskar MedRapid Android APK** -> tap **Run workflow** (or it starts automatically on push).
4. Wait ~2–3 minutes for the green checkmark.
5. Open the completed run -> scroll to **Artifacts** -> download **NaskarMedRapid-Debug-APK** and install the `.apk` on your Android phone.

## Future Server Integration
All mock data and pricing rules live inside `app/src/main/java/com/naskar/medrapid/data/MockRepository.kt` with a dedicated `ApiConfig` block ready for Retrofit / Firebase / REST integration in your final phase.
