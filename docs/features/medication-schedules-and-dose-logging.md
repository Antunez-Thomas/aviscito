# Medication schedules and dose logging

[Documentation index](../README.md) · [Roadmap](../roadmap.md)

## Current behavior

- Open **Pills** and tap **Add pill**. Save requires a nonblank name and at least one weekday. Each schedule has one time, defaulting to 8:00 AM.
- Use **Take** in Today or Pills to record today's scheduled dose. The Pills row then shows **Taken today** and offers **Undo**.
- Use **Log dose** in Pills to record a dose already taken today. You can link it to an earlier scheduled date or leave it unscheduled. Aviscito allows one unscheduled log per medication per local day, alongside scheduled logs.

[Watch the Android showcase](../media/aviscito-late-dose-showcase.gif)

## State and data

A schedule stores weekdays as a Monday-first bitmask and the time as minutes since midnight. A history entry records the actual timestamp and local day. A scheduled or late log also identifies the scheduled occurrence it completes. An unscheduled log leaves the schedule intact. Use [History](history-calendar.md) to remove an individual entry.

## Known gaps

- **Scheduled time** sets the time shown in the schedule. Notification delivery, schedule editing, and schedule deletion are absent.

## Source

- [PillListScreen.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/features/pilltracker/PillListScreen.kt), [AddPillDialog.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/features/pilltracker/AddPillDialog.kt), and [PillRow.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/features/pilltracker/PillRow.kt) define the UI.
- [LogDoseDialog.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/features/pilltracker/LogDoseDialog.kt) handles late and unscheduled logging.
- [PillViewModel.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/features/pilltracker/PillViewModel.kt) handles actions. [PillEntity.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/data/PillEntity.kt) stores schedules, and [PillRepository.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/data/PillRepository.kt) writes schedules and logs.
