# Prioritized roadmap

[Documentation index](README.md)

All items below are planned.

| Priority | Work | Completion check |
| --- | --- | --- |
| P0 | Make [dose logging](features/medication-schedules-and-dose-logging.md) occurrence-based. Make Take idempotent and apply Take/Undo atomically to the selected occurrence. | Taking a dose leaves the next scheduled occurrence available. Repeated Take yields one log and Undo changes only the intended occurrence. |
| P0 | Preserve local data across [Room schema upgrades](architecture.md#architecture). Add explicit migrations and migration coverage for existing schedules and logs. | An upgrade from a version 4 database preserves its schedules and history. |
| P1 | Fix [Today](features/today.md) date rollover and empty-state logic. Cancel obsolete [History](features/history-calendar.md) collectors when the month or day changes. | Today follows a local date change. Navigating quickly between months and days leaves only the latest results visible. |
| P1 | Decouple debug and JVM configuration from release signing. Replace placeholder coverage with recurrence, Take/Undo, and calendar regression tests, then verify runtime behavior on Android, Desktop, and iOS. | Debug assembly and JVM tests run from a fresh checkout without signing properties. Runtime results are recorded per platform. |
| P2 | Add schedule editing and deletion. | Schedule edits and deletions update pending Android reminders, and existing logs remain readable. |
| P2 | Verify [Android reminders](android-reminders.md) on device. The controls and delivery paths are present in source. | Exercise existing schedules, denied permissions, approximate delivery, alarm playback, Stop, and rescheduling on Android. |
| P3 | Define any additional Profile features beyond Android reminders. | Profile has a documented scope and working controls for that scope. |
