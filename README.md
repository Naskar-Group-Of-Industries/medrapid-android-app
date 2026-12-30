# RapidMed v10 — Native Android App

Minimalist monochrome black, white & grey emergency ambulance dispatch Android app.

## What's New in v10
- **iOS-Style Responsive Dynamic Island Notification Bubble**:
  - Floats cleanly at the top across all 4 tabs (`Map`, `Hospitals`, `Pass`, `Account`).
  - Smooth spring-animated compact pill <-> expanded Live Activity card with live ambulance progress bar, turn-by-turn street instruction, ETA, distance, 4-digit Start PIN, crew badges, audio waveform indicator, and 1-tap quick actions (`Radio Mute`, `Replay`, `Call Crew`, `Open Map`).
  - Also displays sleek auto-dismissing iOS pill alerts for PDF exports, plan activations, bill settlements, and radio tests.
  - Syncs with an Android system live-tracking progress notification when permitted.
- **GTA-Style Female Dispatch Voice (`DispatchVoiceEngine.kt`)**:
  - Authentic tactical female radio dispatcher voice using Android `TextToSpeech` tuned for crisp female cadence + synthesized `AudioTrack` radio squelch/PTT chirps before & after transmissions.
  - Live callouts for code-3 dispatch start, unit confirmation, halfway ETA update, on-scene Start PIN prompt, patient boarded / hospital pre-alert, turn guidance, and handover completion.
  - Includes 1-tap **Test Dispatch Radio** and persistent **Voice ON/OFF** toggle in both the Dynamic Island bubble and Account tab.
