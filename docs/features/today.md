# Today

[Documentation index](../README.md) · [Roadmap](../roadmap.md)

## Current behavior

- Open the **Home** tab. It lists pending medications scheduled for the local weekday, sorted by schedule time and grouped into Morning (05:00–11:59), Afternoon (12:00–16:59), and Evening (all other times).
- **Take** logs the dose and removes the card from Home. **Add pill** opens the Pills list, where **+** opens the schedule form.

## State and data

Home observes pending Room rows, defined as schedules with a null `takenAt`. The ViewModel computes a local weekday bit on initialization, and the screen filters schedules by that bit.

## Known gaps

- The weekday can go stale across midnight or a time-zone change. A persistent `takenAt` hides future scheduled occurrences until Undo clears it.
- The empty message checks all pending schedules, so Home can show no cards and no empty message when every pending schedule falls on another day.
- Cards always receive the upcoming status. Settings and More options have no action.

## Source

- [HomeScreen.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/features/home/HomeScreen.kt) and [MedicationCard.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/features/home/MedicationCard.kt) render groups and actions.
- [HomeViewModel.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/features/home/HomeViewModel.kt) loads pending rows and computes the weekday. [PillDao.kt](../../shared/src/commonMain/kotlin/com/example/aviscito/data/PillDao.kt) defines the pending query.
