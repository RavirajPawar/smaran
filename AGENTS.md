# Project Rules: Smaran

@./docs/PRD_SPEC.md

## Hard Constraints
- App Name: **Smaran** | Package: `com.smaran.app`
- 100% offline. NEVER add `INTERNET` permission, analytics, or cloud SDKs.
- Language & UI: Kotlin + Jetpack Compose + Material 3 only. No XML layouts.
- Database: Room (SQLite) with KSP. Single table (`tasks`).
- Architecture: Unidirectional Data Flow (Repository -> ViewModel -> StateFlow -> Compose UI).
- Target device: Realme GT 6T (Android 14+).

## Coding Style
- Keep files small and modular (`data/`, `ui/`, `voice/`).
- Prefer standard Android APIs (`SpeechRecognizer`, `Material3 DatePicker/TimePicker`) over third-party libraries.
- Only implement the specific task requested from `docs/TASKS.md`. Do not add unrequested features.
- After completing a task, check off its box in `docs/TASKS.md`.