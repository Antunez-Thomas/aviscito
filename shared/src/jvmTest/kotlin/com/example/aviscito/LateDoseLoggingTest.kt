package com.example.aviscito

import androidx.sqlite.execSQL
import com.example.aviscito.data.LogDoseResult
import com.example.aviscito.data.PillHistoryEntry
import com.example.aviscito.data.PillRepository
import com.example.aviscito.data.isExplicitUnscheduled
import com.example.aviscito.features.history.recordedTimeLabel
import com.example.aviscito.features.history.scheduleLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

private val monday = LocalDate(2026, 12, 14)
private val tuesday = LocalDate(2026, 12, 15)
private val saturday = LocalDate(2026, 12, 19)
private val sunday = LocalDate(2026, 12, 20)
private val followingMonday = LocalDate(2026, 12, 21)
private val saturdayNight = Instant.parse("2026-12-20T02:30:00Z")
private val localZone = TimeZone.of("America/Argentina/Cordoba")

class LateDoseLoggingTest {
    @Test
    fun lateLogUsesActualLocalDayAndOnlyCompletesTheExplicitOccurrence() = withDatabase { database ->
        val clock = object : Clock {
            override fun now() = saturdayNight
        }
        val repository = PillRepository(database.pillDao(), clock) { localZone }
        repository.addPill("Example", 1 or 32, 540)
        val pillId = repository.observePillsForDay(monday).first().single().pill.id

        val results = List(8) { async(Dispatchers.Default) { repository.logDose(pillId, saturday, monday) } }.awaitAll()
        assertEquals(1, results.count { it == LogDoseResult.Saved })
        assertEquals(7, results.count { it == LogDoseResult.Unavailable })
        val lateLog = repository.getHistoryForDay(saturday.toEpochDays()).first().single()
        assertEquals(monday.toEpochDays(), lateLog.occurrenceEpochDay)
        assertEquals(saturdayNight.toEpochMilliseconds(), lateLog.takenAtMillis)
        assertTrue(repository.getHistoryForDay(monday.toEpochDays()).first().isEmpty())
        assertTrue(repository.getHistoryForDay(sunday.toEpochDays()).first().isEmpty())
        assertTrue(repository.observePillsForDay(monday).first().single().isTaken)
        assertEquals(listOf(monday.toEpochDays()), repository.observeLoggedOccurrences(pillId).first())
        assertFalse(repository.observePillsForDay(saturday).first().single().isTaken)
        assertFalse(repository.observePillsForDay(followingMonday).first().single().isTaken)

        repository.markAsTaken(pillId, saturday)
        assertEquals(2, repository.getHistoryForDay(saturday.toEpochDays()).first().size)
        repository.markAsNotTaken(pillId, saturday)
        assertEquals(lateLog, repository.getHistoryForDay(saturday.toEpochDays()).first().single())
        repository.markAsTaken(pillId, saturday)
        repeat(2) { repository.removeLog(lateLog.id) }

        assertEquals(saturday.toEpochDays(),
            repository.getHistoryForDay(saturday.toEpochDays()).first().single().occurrenceEpochDay)
        assertFalse(repository.observePillsForDay(monday).first().single().isTaken)
        assertTrue(repository.observePillsForDay(saturday).first().single().isTaken)
    }

    @Test
    fun unscheduledLimitIsPerPillAndLocalDayAndIndependentOfScheduledLogs() = withDatabase { database ->
        var now = saturdayNight
        val clock = object : Clock {
            override fun now() = now
        }
        val repository = PillRepository(database.pillDao(), clock) { localZone }
        repository.addPill("Monday only", 1, 540)
        repository.addPill("Saturday too", 1 or 32, 600)
        val (mondayOnly, saturdayToo) = repository.observePillsForDay(saturday).first().map { it.pill.id }

        val results = List(8) {
            async(Dispatchers.Default) { repository.logDose(mondayOnly, saturday, null) }
        }.awaitAll()
        assertEquals(1, results.count { it == LogDoseResult.Saved })
        assertEquals(7, results.count { it == LogDoseResult.Unavailable })
        val unlinked = repository.getHistoryForDay(saturday.toEpochDays()).first().single()
        assertNull(unlinked.occurrenceEpochDay)
        assertTrue(repository.observeLoggedOccurrences(mondayOnly).first().isEmpty())
        assertTrue(repository.observePillsForDay(followingMonday).first().none { it.isTaken })

        repository.markAsTaken(saturdayToo, saturday)
        assertEquals(LogDoseResult.Saved, repository.logDose(saturdayToo, saturday, null))
        assertEquals(LogDoseResult.Unavailable, repository.logDose(saturdayToo, saturday, null))
        repository.removeLog(unlinked.id)
        assertEquals(2, repository.getHistoryForDay(saturday.toEpochDays()).first().size)
        assertEquals(LogDoseResult.Saved, repository.logDose(mondayOnly, saturday, null))

        now = Instant.parse("2026-12-20T03:00:00Z")
        assertEquals(LogDoseResult.DateChanged, repository.logDose(mondayOnly, saturday, null))
        assertEquals(LogDoseResult.Saved, repository.logDose(mondayOnly, sunday, null))
        assertEquals(3, repository.getHistoryForDay(saturday.toEpochDays()).first().size)
        assertEquals(mondayOnly, repository.getHistoryForDay(sunday.toEpochDays()).first().single().pillId)
    }

    @Test
    fun migratedUnlinkedLogsDoNotConsumeTheExplicitUnscheduledSlot() = withDatabase(
        seed = {
            execSQL("CREATE TABLE pills (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, daysOfWeek INTEGER NOT NULL, time INTEGER NOT NULL, takenAt INTEGER)")
            execSQL("CREATE TABLE pill_history (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, pillId INTEGER NOT NULL, pillName TEXT NOT NULL, takenAtMillis INTEGER NOT NULL, takenAtEpochDay INTEGER NOT NULL, scheduledTime INTEGER NOT NULL)")
            execSQL("INSERT INTO pills VALUES (1, 'Example', 1, 540, NULL)")
            val day = saturday.toEpochDays()
            val now = saturdayNight.toEpochMilliseconds()
            execSQL("INSERT INTO pill_history VALUES (1, 1, 'Example', ${now - 1}, $day, 540), (2, 1, 'Example', $now, $day, 540), (3, 1, 'Example', $now, $day, -1)")
            execSQL("PRAGMA user_version = 4")
        }
    ) { database ->
        val clock = object : Clock {
            override fun now() = saturdayNight
        }
        val repository = PillRepository(database.pillDao(), clock) { localZone }
        val history = repository.getHistoryForDay(saturday.toEpochDays())
        val legacy = history.first().associateBy { it.id }
        assertEquals(3, legacy.size)
        assertTrue(legacy.values.all { it.occurrenceEpochDay == null && !it.isExplicitUnscheduled })
        assertEquals("No linked date · Scheduled time 9:00 AM", legacy.getValue(1).scheduleLabel())
        assertEquals("No linked date · Scheduled time unavailable", legacy.getValue(3).scheduleLabel())

        assertEquals(LogDoseResult.Saved, repository.logDose(1, saturday, null))
        assertEquals(LogDoseResult.Unavailable, repository.logDose(1, saturday, null))
        val logs = history.first()
        val explicit = logs.single { it.isExplicitUnscheduled }
        assertEquals("Unscheduled log", explicit.scheduleLabel())
        assertEquals(legacy, logs.filter { !it.isExplicitUnscheduled }.associateBy { it.id })

        assertEquals("Recorded at 23:29:59.999 (device time zone)", legacy.getValue(1).recordedTimeLabel(localZone, logs))
        assertEquals("Recorded at 23:30 (device time zone) · Record 2", legacy.getValue(2).recordedTimeLabel(localZone, logs))
        assertEquals("Recorded at 23:30 (device time zone) · Record 3", legacy.getValue(3).recordedTimeLabel(localZone, logs))
        assertTrue(legacy.getValue(2).recordedTimeLabel(TimeZone.UTC, logs).contains("December 20, 2026 at 02:30"))

        repository.removeLog(2)
        assertEquals(mapOf(1L to legacy.getValue(1), 3L to legacy.getValue(3), explicit.id to explicit),
            history.first().associateBy { it.id })
    }

    @Test
    fun historyDisambiguatesRepeatedLocalTimeDuringDaylightSavingOverlap() {
        val timeZone = TimeZone.of("America/New_York")
        val first = PillHistoryEntry(
            id = 1,
            pillId = 1,
            pillName = "Example",
            takenAtMillis = Instant.parse("2026-11-01T05:30:00Z").toEpochMilliseconds(),
            takenAtEpochDay = LocalDate(2026, 11, 1).toEpochDays(),
            scheduledTime = 90,
            occurrenceEpochDay = null,
        )
        val second = first.copy(id = 2, takenAtMillis = Instant.parse("2026-11-01T06:30:00Z").toEpochMilliseconds())
        val differentPill = second.copy(id = 3, pillId = 2, pillName = "Other")
        val logs = listOf(first, second, differentPill)

        assertEquals("Recorded at 01:30 (device time zone) · Record 1", first.recordedTimeLabel(timeZone, logs))
        assertEquals("Recorded at 01:30 (device time zone) · Record 2", second.recordedTimeLabel(timeZone, logs))
        assertEquals("Recorded at 01:30 (device time zone)", differentPill.recordedTimeLabel(timeZone, logs))
    }

    @Test
    fun lateLogRejectsWrongWeekdayTodayAndFuture() = withDatabase { database ->
        val clock = object : Clock {
            override fun now() = saturdayNight
        }
        val repository = PillRepository(database.pillDao(), clock) { localZone }
        repository.addPill("Example", 1 or 32, 540)
        val pillId = repository.observePillsForDay(saturday).first().single().pill.id
        for (date in listOf(tuesday, saturday, followingMonday)) {
            assertEquals(LogDoseResult.Unavailable, repository.logDose(pillId, saturday, date))
        }
        assertTrue(repository.getHistoryForDay(saturday.toEpochDays()).first().isEmpty())
    }
}
