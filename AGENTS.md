# Project Rules: Smaran

@./docs/PRD_SPEC.md

## Hard Constraints
- App Name: **Smaran** | Package: `com.smaran.app`
- Offline-first with **Firebase Cloud Firestore** (Spark Free Tier) sync at `users/{userId}/tasks/{id}` and **Firebase Authentication (Email/Password, invite-only — NEVER build a public Sign-Up screen)** (`INTERNET` permission allowed strictly for Firebase sync). NEVER add analytics or ad SDKs. Voice capture must remain 100% on-device.
- Language & UI: Kotlin + Jetpack Compose + Material 3 only. No XML layouts.
- Database: Room (SQLite) with KSP as local source of truth (`tasks` table), mirrored to Firestore `users/{userId}/tasks/{id}`.
- Architecture: Unidirectional Data Flow (Repository -> ViewModel -> StateFlow -> Compose UI).
- Target device: Realme GT 6T (Android 14+).

## Coding Style
- Keep files small and modular (`data/`, `ui/`, `voice/`, `reminder/`, `widget/`).
- Prefer standard Android APIs (`SpeechRecognizer`, `Material3 DatePicker/TimePicker`) over third-party libraries.
- Only implement the specific task requested from `docs/TASKS.md`. Do not add unrequested features.
- After completing a task, check off its box in `docs/TASKS.md`.