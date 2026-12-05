# Smaran — Task Tracker

## Phase 1: Skeleton & Database
- [x] **T1.1** Configure Gradle dependencies: Room, KSP, Material 3, Compose Navigation, Lifecycle ViewModel.
- [x] **T1.2** Create `TaskEntity`, `TaskStatus` enum, `TaskDao` (3 Flow queries: Todo, Planned, Done), and `AppDatabase`.
- [x] **T1.3** Create `TaskRepository` and `TaskViewModel` exposing `StateFlow` for all 3 tabs + add/plan/complete/delete actions.

## Phase 2: 3-Tab Minimalist UI
- [x] **T2.1** Build main `Scaffold` with bottom navigation bar (`Todo`, `Planned`, `Done`) and a floating Mic button.
- [x] **T2.2** Build `TodoScreen` (list of cards + tap-to-open Date & Time picker dialog that moves item to `Planned`).
- [x] **T2.3** Build `PlannedScreen` (sorted by `plannedAt ASC` with formatted date/time + checkbox to move to `Done`).
- [x] **T2.4** Build `DoneScreen` (read-only completed stack + icon/swipe to delete permanently).

## Phase 3: Offline Voice Capture
- [x] **T3.1** Add `RECORD_AUDIO` permission handling with a clean runtime permission prompt.
- [x] **T3.2** Build `OfflineSpeechManager` wrapping Android `SpeechRecognizer` with `EXTRA_PREFER_OFFLINE = true` (graceful error/no-match handling).
- [x] **T3.3** Wire Mic FAB to start listening, show live "Listening..." state, and auto-insert result into `Todo`.

## Phase 4: Realme Gesture Trigger
- [x] **T4.1** Create `QuickCaptureActivity` (transparent/minimal UI, `showWhenLocked = true`) that starts `OfflineSpeechManager` immediately on launch, saves to `Todo`, vibrates briefly, and finishes itself.
- [x] **T4.2** Expose `QuickCaptureActivity` as a selectable launcher activity (label `"Smaran Quick Voice"`) so Realme Screen-Off Gesture (`M` or `W`) can map directly to it.

## Phase 5: Polish (v1.1)
- [x] **T5.1** Add local `AlarmManager` / notification reminder when a `Planned` item's time arrives.
- [x] **T5.2** Add swipe-to-delete and quick text edit on `Todo` items (in case offline STT mishears local names).

## Phase 6: Branding & Speech Polish
- [x] **T6.1** Design minimalist adaptive vector app icons for Smaran (main app) and Smaran Quick Voice (gesture shortcut).
- [x] **T6.2** Harden offline speech locked strictly to Indian English (`en-IN`) with lifecycle reuse (fixing Code 11) and automatic on-device model-download handling (fixing Code 13).
- [x] **T6.3** Add `android:showWhenLocked="true"` and `android:turnScreenOn="true"` manifest attributes to `QuickCaptureActivity` for lock-screen gesture testing.

## Phase 7: Cloud Sync, Planned Rescheduling & Ringing Alarm
- [x] **T7.1** Configure Firebase Cloud Firestore (Firebase BoM, `google-services` plugin, `INTERNET` permission) and build `FirestoreSyncManager` so all Room writes (add, edit, plan/reschedule, complete, delete) mirror to Firestore (`tasks/{id}`) and pull remote updates on launch with offline persistence enabled.
- [x] **T7.2** Update `PlannedScreen` so tapping a scheduled card opens Material 3 DatePicker -> TimePicker pre-filled with its existing `plannedAt`, updating Room, Firestore, and rescheduling `ReminderScheduler`.
- [x] **T7.3** Upgrade `ReminderReceiver` into a ringing alarm: add `AlarmSoundService` (loops device `TYPE_ALARM` ringtone on `USAGE_ALARM` + vibration) and `AlarmRingingActivity` (`showWhenLocked`, `turnScreenOn`, `USE_FULL_SCREEN_INTENT`) with **Dismiss**, **Snooze (10 min)**, and **Mark Done** actions.
- [x] **T7.4** Switch to invite-only Firebase Email/Password Auth (`LoginScreen` + Sign Out), scope Firestore to `users/{userId}/tasks/{id}` with always-on 2-way sync (auto-uploading existing local Room tasks + real-time snapshot listener), and create `docs/FIRESTORE_RULES.md`.
- [x] **T7.5** Track `postponeCount` on Planned tasks: add Room `Migration(1, 2)`, sync to Firestore, increment on reschedule/snooze, and show a subtle postpone badge on Planned/Done cards.
- [x] **T7.6** Build a scrollable Home Screen Widget (`Jetpack Glance`) displaying all Planned tasks sorted by `plannedAt ASC` (with scheduled time and postpone badge), auto-refreshing on every local write and remote sync.