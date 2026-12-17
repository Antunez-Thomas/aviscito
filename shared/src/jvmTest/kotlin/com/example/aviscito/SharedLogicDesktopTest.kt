package com.example.aviscito

import androidx.room.Room
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.example.aviscito.data.AppDatabase
import com.example.aviscito.data.PillRepository
import com.example.aviscito.data.observeLocalDate
import com.example.aviscito.data.occurrenceMigrations
import com.example.aviscito.features.home.HomeUiState
import com.example.aviscito.features.home.observeToday
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

private val monday = LocalDate(2026, 12, 14)
private val tuesday = LocalDate(2026, 12, 15)
private val nextMonday = LocalDate(2026, 12, 21)

private class TestClock(var instant: Instant) : Clock {
    override fun now(): Instant = instant
}

@OptIn(ExperimentalCoroutinesApi::class)
class SharedLogicDesktopTest {
    @Test
    fun concurrentTakeIsIdempotentAndUndoTargetsTheSelectedOccurrence() = withDatabase { database ->
        val clock = TestClock(Instant.parse("2026-12-14T08:30:00Z"))
        val repository = PillRepository(database.pillDao(), clock) { TimeZone.UTC }
        repository.addPill("Mondays", 1, 480)
        repository.addPill("Other", 1, 481)
        val (pill, other) = repository.observePillsForDay(monday).first().map { it.pill.id }

        List(12) { async(Dispatchers.Default) { repository.markAsTaken(pill, monday) } }.awaitAll()
        clock.instant = Instant.parse("2026-12-14T09:00:00Z")
        repository.markAsTaken(pill, monday)
        assertEquals(Instant.parse("2026-12-14T08:30:00Z").toEpochMilliseconds(),
            repository.getHistoryForDay(monday.toEpochDays()).first().single().takenAtMillis)
        repository.markAsTaken(other, monday)
        repository.markAsTaken(pill, tuesday)
        assertFalse(repository.observePillsForDay(tuesday).first().first().isScheduled)
        assertTrue(repository.getHistoryForDay(tuesday.toEpochDays()).first().isEmpty())

        assertTrue(repository.observePillsForDay(monday).first().all { it.isTaken })
        assertTrue(repository.observePillsForDay(nextMonday).first().all { it.isScheduled && !it.isTaken })
        clock.instant = Instant.parse("2026-12-21T08:00:00Z")
        repository.markAsTaken(pill, nextMonday)
        repeat(2) { repository.markAsNotTaken(pill, monday) }
        assertEquals(other, repository.getHistoryForDay(monday.toEpochDays()).first().single().pillId)
        assertEquals(pill, repository.getHistoryForDay(nextMonday.toEpochDays()).first().single().pillId)
        assertFalse(repository.observePillsForDay(monday).first().first().isTaken)

        // An action queued from the old screen still targets its displayed date.
        repository.markAsTaken(pill, monday)
        assertTrue(repository.observePillsForDay(monday).first().first().isTaken)
        assertEquals(setOf(monday.toEpochDays(), nextMonday.toEpochDays()),
            repository.getHistoryForDay(nextMonday.toEpochDays()).first().map { it.occurrenceEpochDay }.toSet())
    }

    @Test
    fun todayReloadsAcrossDatesAndIncludesOnlyPendingScheduledPills() = withDatabase { database ->
        val today = MutableStateFlow(monday)
        val repository = PillRepository(database.pillDao(), TestClock(Instant.parse("2026-12-14T09:00:00Z"))) { TimeZone.UTC }
        val updates = Channel<HomeUiState>(Channel.UNLIMITED)
        val collector = launch { observeToday(repository, today).collect { if (it.date != null) updates.send(it) } }
        try {
            repository.addPill("Monday only", 1, 480)
            withTimeout(5_000) {
                while (updates.receive().pendingPills.isEmpty()) {
                    // Room can initially emit before the schedule insert.
                }
            }
            today.value = tuesday
            assertTrue(withTimeout(5_000) { updates.receive() }.pendingPills.isEmpty())
            today.value = nextMonday
            val next = withTimeout(5_000) { updates.receive() }
            assertEquals(nextMonday, next.date)
            assertEquals("Monday only", next.pendingPills.single().name)
            repository.markAsTaken(next.pendingPills.single().id, nextMonday)
            assertTrue(withTimeout(5_000) { updates.receive() }.pendingPills.isEmpty())
        } finally {
            collector.cancel()
        }
    }

    @Test
    fun localDateUpdatesAtMidnightAndOnTimeZoneChange() = runTest {
        val clock = TestClock(Instant.parse("2026-12-14T23:59:59Z"))
        var zone: TimeZone = TimeZone.UTC
        val dates = mutableListOf<LocalDate>()
        val collect = launch { observeLocalDate(clock) { zone }.take(3).toList(dates) }
        runCurrent()
        clock.instant = Instant.parse("2026-12-15T00:00:00Z")
        advanceTimeBy(1_000)
        runCurrent()
        zone = TimeZone.of("America/Argentina/Cordoba")
        advanceTimeBy(1_000)
        collect.join()
        assertEquals(listOf(monday, tuesday, monday), dates)
    }

    @Test
    fun migrateV4PreservesHistoryAndRecoversAnInterruptedTake() = withDatabase(
        seed = {
            execSQL("CREATE TABLE pills (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, daysOfWeek INTEGER NOT NULL, time INTEGER NOT NULL, takenAt INTEGER)")
            execSQL("CREATE TABLE pill_history (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, pillId INTEGER NOT NULL, pillName TEXT NOT NULL, takenAtMillis INTEGER NOT NULL, takenAtEpochDay INTEGER NOT NULL, scheduledTime INTEGER NOT NULL)")
            val timestamp = Instant.parse("2026-12-14T08:00:00Z").toEpochMilliseconds()
            execSQL("INSERT INTO pills VALUES (11, 'Example', 1, 480, $timestamp), (12, 'Interrupted', 127, 660, $timestamp)")
            execSQL("INSERT INTO pill_history VALUES (32, 11, 'Old name', $timestamp, ${monday.toEpochDays()}, 480), (33, 11, 'Example', ${timestamp - 1}, ${monday.toEpochDays()}, 480), (34, 11, 'Example', $timestamp, ${tuesday.toEpochDays()}, 480)")
            execSQL("PRAGMA user_version = 4")
        }
    ) { database ->
        val repository = PillRepository(database.pillDao())
        val doses = repository.observePillsForDay(monday).first()
        assertEquals(listOf(11L, 12L), doses.map { it.pill.id })
        assertEquals(listOf(1, 127), doses.map { it.pill.daysOfWeek })
        assertEquals(listOf(480, 660), doses.map { it.pill.time })
        assertTrue(doses.first().isTaken)
        assertTrue(repository.observePillsForDay(nextMonday).first().none { it.isTaken })

        val recoveredDate = Instant.parse("2026-12-14T08:00:00Z")
            .toLocalDateTime(TimeZone.currentSystemDefault()).date
        val legacyLogs = repository.getHistoryForDay(monday.toEpochDays()).first().filter { it.pillId == 11L }
        assertEquals(listOf(32L, 33L), legacyLogs.map { it.id }.sorted())
        assertEquals("Old name", legacyLogs.single { it.id == 32L }.pillName)
        val recovered = repository.getHistoryForDay(recoveredDate.toEpochDays()).first().single { it.pillId == 12L }
        assertEquals(recoveredDate.toEpochDays(), recovered.occurrenceEpochDay)
        val offSchedule = repository.getHistoryForDay(tuesday.toEpochDays()).first().single()
        assertEquals(34L, offSchedule.id)
        assertNull(offSchedule.occurrenceEpochDay)

        repository.markAsNotTaken(11, monday)
        assertTrue(repository.getHistoryForDay(monday.toEpochDays()).first().none { it.pillId == 11L })
        assertEquals(offSchedule, repository.getHistoryForDay(tuesday.toEpochDays()).first().single())
    }

    @Test
    fun migratesV1V2AndV3SchedulesAndRecordedTake() {
        for (version in 1..3) {
            val timeType = if (version == 1) "TEXT" else "INTEGER"
            val frequencyColumn = if (version == 3) "daysOfWeek INTEGER" else "frequency TEXT"
            val daily = if (version == 3) "127" else "'Daily'"
            val time = if (version == 1) "'8:15 PM'" else "1215"
            val timestamp = Instant.parse("2026-12-14T12:00:00Z")
            withDatabase(seed = {
                execSQL("CREATE TABLE pills (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, $frequencyColumn NOT NULL, time $timeType NOT NULL, takenAt INTEGER)")
                execSQL("INSERT INTO pills VALUES (7, 'Legacy', $daily, $time, ${timestamp.toEpochMilliseconds()})")
                if (version <= 2) {
                    val originalTime = if (version == 1) "'bedtime'" else "600"
                    execSQL("INSERT INTO pills VALUES (8, 'Free text', 'Twice Daily', $originalTime, NULL)")
                }
                execSQL("PRAGMA user_version = $version")
            }) { database ->
                val repository = PillRepository(database.pillDao())
                val date = timestamp.toLocalDateTime(TimeZone.currentSystemDefault()).date
                val doses = repository.observePillsForDay(date).first()
                val dose = doses.single { it.pill.id == 7L }
                assertEquals("Legacy", dose.pill.name)
                assertEquals(1215, dose.pill.time)
                assertTrue(dose.isScheduled && dose.isTaken)
                assertEquals(timestamp.toEpochMilliseconds(),
                    repository.getHistoryForDay(date.toEpochDays()).first().single().takenAtMillis)
                if (version <= 2) {
                    val unmapped = doses.single { it.pill.id == 8L }
                    assertFalse(unmapped.isScheduled)
                    assertEquals("Twice Daily", unmapped.pill.legacyFrequency)
                    if (version == 1) assertEquals("bedtime", unmapped.pill.legacyTime)
                }
            }
        }
    }
}

internal fun withDatabase(
    seed: SQLiteConnection.() -> Unit = {},
    block: suspend kotlinx.coroutines.CoroutineScope.(AppDatabase) -> Unit
) {
    val folder = Files.createTempDirectory("aviscito-room-test").toFile()
    val path = folder.resolve("pills.db").absolutePath
    val driver = BundledSQLiteDriver()
    try {
        driver.open(path).use { it.seed() }
        val database = Room.databaseBuilder<AppDatabase>(path)
            .setDriver(driver).addMigrations(*occurrenceMigrations).build()
        try {
            runBlocking { withTimeout(20_000) { block(database) } }
        } finally {
            database.close()
        }
    } finally {
        folder.deleteRecursively()
    }
}
