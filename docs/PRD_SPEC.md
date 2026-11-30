# Smaran — PRD & Technical Spec

## Core Flow

```mermaid
flowchart LR
    G[Realme Screen-Off Gesture] --> V[QuickCaptureActivity<br/>Auto-Start Offline STT]
    V -->|Speech -> Text| T[(Todo Stack<br/>createdAt DESC)]
    T -->|Tap Item + Pick Date/Time| P[(Planned Queue<br/>plannedAt ASC)]
    P -->|Mark Complete| D[(Done Stack<br/>completedAt DESC)]
```

## Data Model (Single Room Table: tasks)
```csv
Column,Type,Notes
id,Long (PK),Auto-generated
text,String,Transcribed voice note
status,TaskStatus,"Enum: TODO, PLANNED, DONE"
createdAt,Long,Epoch millis (Todo Stack sort)
plannedAt,Long?,Epoch millis (Planned Priority Queue sort)
completedAt,Long?,Epoch millis (Done Stack sort)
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
- Planned tab: Shows scheduled items (plannedAt ASC priority queue). Tapping the checkbox sets completedAt and moves item to Done.
- Done tab: Shows completed items (completedAt DESC) with option to delete permanently.
- Voice capture: Tapping the (MIC) FAB or launching QuickCaptureActivity via Realme gesture immediately starts offline SpeechRecognizer, saves the result to Todo, and shows a brief confirmation.