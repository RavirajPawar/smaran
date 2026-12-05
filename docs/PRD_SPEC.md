# Smaran — PRD & Technical Spec

## Core Flow

```mermaid
flowchart LR
    G[Realme Screen-Off Gesture] --> V[QuickCaptureActivity<br/>Auto-Start Offline STT]
    V -->|Speech -> Text| T[(Todo Stack<br/>createdAt DESC)]
    T -->|Tap Item + Pick Date/Time| P[(Planned Queue<br/>plannedAt ASC)]
    P -->|Tap Item: Edit Date/Time| P
    P -->|At plannedAt| A[Ringing Alarm<br/>Dismiss / Snooze / Done]
    P -->|Mark Complete| D[(Done Stack<br/>completedAt DESC)]
    T & P & D <-->|Offline-First Sync| FB[(Firebase Firestore<br/>smaran)]
```

## Data Model (Single Room Table: tasks — Mirrored to Firestore `users/{userId}/tasks/{id}`)
```csv
Column,Type,Notes
id,Long (PK),Auto-generated (used as Firestore document ID)
text,String,Transcribed voice note
status,TaskStatus,"Enum: TODO, PLANNED, DONE"
createdAt,Long,Epoch millis (Todo Stack sort)
plannedAt,Long?,Epoch millis (Planned Priority Queue sort)
completedAt,Long?,Epoch millis (Done Stack sort)
postponeCount,Int,Count of times a Planned task was rescheduled or snoozed (default 0)
```

## UI Wireframes (3-Tab Minimalist Layout)
```text
+---------------------------+  +---------------------------+  +---------------------------+
| Smaran — Todo             |  | Smaran — Planned          |  | Smaran — Done             |
+---------------------------+  +---------------------------+  +---------------------------+
| [ ] Visit Aunt Rani at    |  | [ ] Pay electricity bill  |  | [x] Call plumber          |
|     Wakad home            |  |     Today, 6:00 PM        |  |     Done: Yesterday       |
|     2 mins ago            |  |                           |  |                           |
|---------------------------|  |---------------------------|  |---------------------------|
| [ ] Buy bike chain lube   |  | [ ] Visit Aunt Rani       |  | [x] Renew car insurance   |
|     1 hour ago            |  |     Tomorrow, 11:00 AM    |  |     Done: Nov 28          |
|                           |  |                           |  |                           |
|                    (MIC)  |  |                    (MIC)  |  |                    (MIC)  |
+---------------------------+  +---------------------------+  +---------------------------+
| [Todo]  Planned   Done    |  |  Todo  [Planned]  Done    |  |  Todo   Planned  [Done]   |
+---------------------------+  +---------------------------+  +---------------------------+

```

## Interaction Rules
- Todo tab: Shows unorganized items (createdAt DESC). Tapping an item opens Material 3 DatePicker -> TimePicker -> sets plannedAt and moves item to Planned.
- Planned tab: Shows scheduled items (plannedAt ASC priority queue). Tapping the card reopens Material 3 DatePicker -> TimePicker (pre-filled with current plannedAt) to reschedule and update the alarm, incrementing `postponeCount` (showing a subtle badge when > 0). Tapping the checkbox sets completedAt, cancels the alarm, and moves item to Done. All Planned items are also displayed on a scrollable Home Screen widget.
- Alarm ring: When a Planned item's plannedAt arrives, Smaran rings an alarm sound with vibration and shows a full-screen/high-priority alarm screen with Dismiss, Snooze (10 min), and Mark Done actions.
- Done tab: Shows completed items (completedAt DESC) with option to delete permanently.
- Voice capture: Tapping the (MIC) FAB or launching QuickCaptureActivity via Realme gesture immediately starts offline SpeechRecognizer, saves the result to Todo, and shows a brief confirmation.
- Cloud sync: Room stays the fast local source of truth; uses invite-only Firebase Email/Password login (persistent session) with always-on two-way sync between Room and `users/{userId}/tasks/{id}` (automatically uploading existing local tasks on sign-in and listening for real-time remote updates) with offline persistence enabled.