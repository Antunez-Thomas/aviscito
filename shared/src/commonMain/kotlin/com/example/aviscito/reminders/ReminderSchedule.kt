package com.example.aviscito.reminders

import com.example.aviscito.data.PillEntity
import com.example.aviscito.data.PillForDay
import com.example.aviscito.data.weekdayBit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

data class ReminderSlot(val date: LocalDate, val instant: Instant)

private fun PillEntity.instantOn(date: LocalDate, zone: TimeZone): Instant? {
    if (time !in 0..1439 || daysOfWeek and date.weekdayBit == 0) return null
    // The zone resolves skipped times forward and repeated times to their first instant.
    return date.atTime(LocalTime(time / 60, time % 60)).toInstant(zone)
}

fun nextReminder(
    pills: List<PillEntity>,
    now: Instant,
    zone: TimeZone,
    deliveredIds: (LocalDate) -> Set<Long> = { emptySet() },
): ReminderSlot? {
    val today = now.toLocalDateTime(zone).date.toEpochDays()
    // Include another week in case the only occurrence in the first week was already delivered.
    return (today..today + 14).asSequence().mapNotNull { day ->
        val date = LocalDate.fromEpochDays(day)
        val delivered = deliveredIds(date)
        pills.asSequence().filterNot { it.id in delivered }
            .mapNotNull { it.instantOn(date, zone) }
            .filter { it > now }.minOrNull()?.let { ReminderSlot(date, it) }
    }.minByOrNull { it.instant }
}

data class DueReminder(val slot: ReminderSlot, val pillId: Long)

fun dueReminders(
    date: LocalDate,
    pills: List<PillForDay>,
    zone: TimeZone,
    delivered: Set<Long>,
    from: Instant,
    through: Instant,
): List<DueReminder> = pills.mapNotNull { dose ->
    if (!dose.isScheduled || dose.isTaken || dose.pill.id in delivered) return@mapNotNull null
    val instant = dose.pill.instantOn(date, zone) ?: return@mapNotNull null
    if (instant in from..through) DueReminder(ReminderSlot(date, instant), dose.pill.id) else null
}

const val REMINDER_DELIVERY_WINDOW_MILLIS = 2 * 60 * 60 * 1000L
private const val ALARM_START_WINDOW_MILLIS = 5 * 60 * 1000L
const val REMINDER_ALARM_CAP_MILLIS = 2 * 60 * 1000L

fun reminderIsDue(dueMillis: Long, nowMillis: Long): Boolean =
    nowMillis - dueMillis in 0..REMINDER_DELIVERY_WINDOW_MILLIS

fun reminderWindowStart(dueMillis: Long, nowMillis: Long): Long =
    maxOf(dueMillis, nowMillis - REMINDER_DELIVERY_WINDOW_MILLIS)

fun exactReminderCanRing(dueMillis: Long, nowMillis: Long): Boolean =
    nowMillis - dueMillis in 0..ALARM_START_WINDOW_MILLIS

fun remainingAlarmMillis(deadline: Long, elapsedNow: Long): Long =
    (deadline - elapsedNow).coerceIn(0, REMINDER_ALARM_CAP_MILLIS)
