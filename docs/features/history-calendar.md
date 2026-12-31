# History and calendar

[Documentation index](../README.md) · [Roadmap](../roadmap.md)

## Current behavior

- Open **History**. The Monday-first calendar starts at the local month when its ViewModel is created. Use the arrows to move between months.
- Days with dose logs are highlighted. Tap a day to see what was recorded and when. Late entries show the original scheduled date, and unscheduled entries have their own label.
- Select **Remove log** and confirm to remove that entry. Removing a late entry reopens its linked occurrence.

## State and data

The ViewModel observes logged days for the visible month and entries for the selected day. Day queries use the local date stored when the dose was recorded. A dose scheduled for Monday and taken on Saturday appears in Saturday's history.

## Known gaps

- The calendar highlights recorded doses. It does not show missed doses or distinguish partial from complete adherence.

## Source

- [HistoryScreen.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/features/history/HistoryScreen.kt) and [CalendarGrid.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/features/history/CalendarGrid.kt) render the calendar and day details.
- [HistoryViewModel.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/features/history/HistoryViewModel.kt), [PillDao.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/data/PillDao.kt), and [PillHistoryEntry.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/data/PillHistoryEntry.kt) define the state, queries, and records.
