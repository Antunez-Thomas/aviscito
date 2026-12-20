# Log a late or unscheduled dose

## Goal

Let users record what they actually took, even when it happened outside their schedule. For example, a dose scheduled for Monday and taken on Saturday should be recorded on Saturday and linked to Monday only if the user explicitly chooses that occurrence.

## Plan

1. **Add a separate Log dose action in Pills.** Keep Take as the quick action for today's scheduled dose. The new action records a dose already taken today and lets the user explicitly select an eligible earlier scheduled date or leave the dose unscheduled. The app never picks a missed occurrence automatically.
2. **Keep the actual date and scheduled date separate.** Reuse the history record's actual timestamp and nullable occurrence date. A late dose completes the selected occurrence. An unscheduled dose leaves the schedule and pending occurrences intact. Validate the selected date against the schedule, disallow future or already logged occurrences, and guard against duplicate submissions. The first version allows one unscheduled entry per medication per local day, independent of scheduled entries.
3. **Show the distinction in History.** The entry appears on the day the dose was taken. Show the original scheduled date for late doses and identify unscheduled entries. Undo or removal must target the exact log, so removing a late log releases only the occurrence it completed.
4. **Verify on Android first.** Add targeted regression tests of the date and persistence rules. Check the logging and correction flow on a phone-sized Android runtime when available. Use copy that records past actions without suggesting a catch-up dose.

## Acceptance checks

- Saturday's log can be linked to Monday explicitly. Saturday shows the entry and Monday is completed exactly once.
- An unscheduled Saturday log leaves Monday and the next scheduled dose unaffected.
- A scheduled Saturday dose can still be logged after recording Monday late on Saturday.
- Cancel, repeated confirmation, and undo do not create extra records or change unrelated doses.
- Existing schedules, history records, and the standard Take/Undo flow remain usable.
