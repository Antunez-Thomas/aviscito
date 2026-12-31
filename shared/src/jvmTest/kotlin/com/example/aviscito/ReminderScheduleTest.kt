package com.example.aviscito

import com.example.aviscito.data.PillEntity
import com.example.aviscito.data.PillForDay
import com.example.aviscito.reminders.*
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class ReminderScheduleTest {
    private val monday = LocalDate(2026, 12, 14)
    private val zone = TimeZone.UTC

    private fun pill(id: Long, minutes: Int, days: Int = 1) =
        PillEntity(id, "Pill $id", days, minutes)

    @Test
    fun recurrenceFollowsLocalWeekdayAndSkipsInvalidAndDeliveredSchedules() {
        val pills = listOf(pill(1, 0), pill(2, -1), pill(3, 0, days = 0))
        val now = Instant.parse("2026-12-14T02:59:00Z")
        val localZone = TimeZone.of("America/Argentina/Cordoba")
        assertEquals(ReminderSlot(monday, Instant.parse("2026-12-14T03:00:00Z")), nextReminder(pills, now, localZone))
        assertEquals(LocalDate(2026, 12, 21), nextReminder(pills, now, localZone) {
            if (it == monday) setOf(1) else emptySet()
        }?.date)
        assertNull(nextReminder(pills.drop(1), now, localZone))
    }

    @Test
    fun delayedDeliveryIncludesInterveningDosesAndSkipsTakenAndPreviouslyDelivered() {
        val rows = listOf(
            PillForDay(pill(1, 8 * 60), true, false),
            PillForDay(pill(2, 8 * 60 + 15), true, false),
            PillForDay(pill(3, 8 * 60 + 15), true, false),
            PillForDay(pill(4, 8 * 60 + 15), true, true),
            PillForDay(pill(5, 8 * 60 + 15), true, false),
            PillForDay(pill(6, 8 * 60 + 31), true, false),
            PillForDay(pill(7, 7 * 60 + 59), true, false),
        )
        val queued = Instant.parse("2026-12-14T08:00:00Z")
        val now = Instant.parse("2026-12-14T08:30:00Z")
        val due = dueReminders(monday, rows, zone, setOf(5), queued, now)
        assertEquals(listOf(1L, 2L, 3L), due.map { it.pillId })
        assertEquals(listOf(1L), due.filter { it.slot.instant == queued }.map { it.pillId })
        assertFalse(exactReminderCanRing(queued.toEpochMilliseconds(), now.toEpochMilliseconds()))
        assertTrue(exactReminderCanRing(queued.toEpochMilliseconds(), queued.toEpochMilliseconds()))
        assertEquals(setOf(2L, 3L), due.filter { it.slot.instant != queued }.map { it.pillId }.toSet())
        assertTrue(dueReminders(monday, rows, zone, setOf(1, 2, 3, 5), queued, now).isEmpty())
    }

    @Test
    fun springGapShiftsForwardAndFallOverlapUsesFirstInstantOnly() {
        val newYork = TimeZone.of("America/New_York")
        val spring = listOf(pill(1, 2 * 60 + 30, days = 64), pill(2, 3 * 60 + 30, days = 64))
        val springSlot = nextReminder(spring, Instant.parse("2026-03-08T05:00:00Z"), newYork)!!
        assertEquals(Instant.parse("2026-03-08T07:30:00Z"), springSlot.instant)
        assertEquals(setOf(1L, 2L), dueReminders(
            springSlot.date, spring.map { PillForDay(it, true, false) }, newYork, emptySet(),
            springSlot.instant, springSlot.instant,
        ).map { it.pillId }.toSet())

        val fall = listOf(pill(1, 90, days = 64))
        val fallSlot = nextReminder(fall, Instant.parse("2026-11-01T04:00:00Z"), newYork)!!
        assertEquals(Instant.parse("2026-11-01T05:30:00Z"), fallSlot.instant)
        assertEquals(LocalDate(2026, 11, 8), nextReminder(fall, fallSlot.instant, newYork)?.date)
    }

    @Test
    fun freshnessAndPlaybackUseBoundedWindows() {
        val due = 10_000L
        assertFalse(reminderIsDue(due, due - 1))
        assertTrue(reminderIsDue(due, due + REMINDER_DELIVERY_WINDOW_MILLIS))
        assertFalse(reminderIsDue(due, due + REMINDER_DELIVERY_WINDOW_MILLIS + 1))
        assertEquals(due + 1, reminderWindowStart(due, due + REMINDER_DELIVERY_WINDOW_MILLIS + 1))
        assertEquals(120_000L, remainingAlarmMillis(due + 180_000, due))
        assertEquals(1L, remainingAlarmMillis(due + 120_000, due + 119_999))
        assertEquals(0L, remainingAlarmMillis(due + 120_000, due + 120_001))
    }
}
