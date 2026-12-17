# History and calendar

[Documentation index](../README.md) · [Roadmap](../roadmap.md)

## Current behavior

- Open **History**. The Monday-first calendar starts at the local month when its ViewModel is created. Use the arrows to move between months.
- Days with a recorded Take are highlighted. Tap a day to show medication names and scheduled times or an empty message. Tap it again to clear the selection.

## State and data

The ViewModel observes distinct logged days for the visible month and history entries for the selected day. Day queries use the stored local epoch day at logging time and sort entries by scheduled time.

## Known gaps

- Changing month or selecting a day starts a new Room Flow collector without canceling the previous one. The Koin singleton ViewModel can keep those collectors active after leaving the tab, and older queries can overwrite the visible month or day results.
- The calendar shows recorded Takes only. It does not show missed doses or distinguish partial from complete adherence. Day details display the scheduled time only, even though the log stores the actual timestamp.

## Source

- [HistoryScreen.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/features/history/HistoryScreen.kt) and [CalendarGrid.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/features/history/CalendarGrid.kt) render the calendar and day details.
- [HistoryViewModel.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/features/history/HistoryViewModel.kt), [PillDao.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/data/PillDao.kt), and [PillHistoryEntry.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/data/PillHistoryEntry.kt) define the state, queries, and records.
