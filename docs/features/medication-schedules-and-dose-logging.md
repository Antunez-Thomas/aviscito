# Medication schedules and dose logging

[Documentation index](../README.md) · [Roadmap](../roadmap.md)

## Current behavior

- Open **Pills** and tap **+**. Save requires a nonblank name and at least one weekday. Each schedule has one time, defaulting to 8:00 AM.
- Pills shows all schedules in time order. **Take** logs immediately from Pills or Home. After logging, the Pills row shows **Taken** and offers **Undo**.

## State and data

A schedule stores weekdays as a Monday-first bitmask and the time as minutes since midnight. Take saves the current timestamp on the schedule and inserts a history row with the medication name, scheduled time, actual timestamp, and local calendar day. Undo clears `takenAt` and deletes the latest history row for that schedule by insertion ID.

## Known gaps

- Completion belongs to the schedule row, so one log suppresses future occurrences until Undo. Take from Pills is available even on unscheduled weekdays.
- Take and Undo each make separate database writes with no enclosing transaction or per-occurrence uniqueness guard. A partial failure or repeated Take can leave the schedule and its history out of sync.
- The form uses the label **Reminder Time**. It stores the schedule time only. Notification delivery, schedule editing, and schedule deletion are absent.

## Source

- [PillListScreen.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/features/pilltracker/PillListScreen.kt), [AddPillDialog.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/features/pilltracker/AddPillDialog.kt), and [PillRow.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/features/pilltracker/PillRow.kt) define the UI.
- [PillViewModel.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/features/pilltracker/PillViewModel.kt) handles actions. [PillEntity.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/data/PillEntity.kt) stores schedules, and [PillRepository.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/data/PillRepository.kt) writes schedules and logs.
