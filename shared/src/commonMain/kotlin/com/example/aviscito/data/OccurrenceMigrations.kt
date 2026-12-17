package com.example.aviscito.data

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

internal val occurrenceMigrations = (1..4).map { version ->
    object : Migration(version, 5) {
        override fun migrate(connection: SQLiteConnection) {
            migrateSchedules(connection, version)
        }
    }
}.toTypedArray<Migration>()

private fun migrateSchedules(connection: SQLiteConnection, version: Int) {
    connection.execSQL("ALTER TABLE pills RENAME TO old_pills")
    connection.execSQL("""
        CREATE TABLE pills (
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL,
            daysOfWeek INTEGER NOT NULL, time INTEGER NOT NULL, legacyFrequency TEXT, legacyTime TEXT
        )
    """)
    if (version < 4) {
        connection.execSQL("""
            CREATE TABLE pill_history (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, pillId INTEGER NOT NULL,
                pillName TEXT NOT NULL, takenAtMillis INTEGER NOT NULL,
                takenAtEpochDay INTEGER NOT NULL, scheduledTime INTEGER NOT NULL
            )
        """)
    }

    val frequencyColumn = if (version < 3) "frequency" else "daysOfWeek"
    val timeZone = TimeZone.currentSystemDefault()
    connection.prepare("SELECT id, name, $frequencyColumn, time, takenAt FROM old_pills").use { rows ->
        connection.prepare("""
            INSERT INTO pills (id, name, daysOfWeek, time, legacyFrequency, legacyTime)
            VALUES (?, ?, ?, ?, ?, ?)
        """).use { insert ->
            while (rows.step()) {
                val id = rows.getLong(0)
                val name = rows.getText(1)
                val frequency = if (version < 3) rows.getText(2) else null
                val daysOfWeek = if (frequency == null) rows.getLong(2) else legacyWeekdays(frequency)
                val originalTime = if (version == 1) rows.getText(3) else null
                val time = if (originalTime == null) rows.getLong(3) else legacyMinutes(originalTime)

                insert.bindLong(1, id)
                insert.bindText(2, name)
                insert.bindLong(3, daysOfWeek)
                insert.bindLong(4, time)
                if (frequency != null && daysOfWeek == 0L) insert.bindText(5, frequency) else insert.bindNull(5)
                if (originalTime != null && time < 0) insert.bindText(6, originalTime) else insert.bindNull(6)
                insert.step()
                insert.reset()

                if (!rows.isNull(4)) {
                    val timestamp = rows.getLong(4)
                    // The old schedule timestamp was the only record before v4. In v4
                    // it can also survive a Take whose history insert did not finish.
                    val epochDay = Instant.fromEpochMilliseconds(timestamp)
                        .toLocalDateTime(timeZone).date.toEpochDays()
                    connection.prepare("""
                        INSERT INTO pill_history (pillId, pillName, takenAtMillis, takenAtEpochDay, scheduledTime)
                        SELECT ?, ?, ?, ?, ? WHERE NOT EXISTS (
                            SELECT 1 FROM pill_history WHERE pillId = ? AND takenAtMillis = ?
                        )
                    """).use { log ->
                        log.bindLong(1, id)
                        log.bindText(2, name)
                        log.bindLong(3, timestamp)
                        log.bindLong(4, epochDay)
                        log.bindLong(5, time)
                        log.bindLong(6, id)
                        log.bindLong(7, timestamp)
                        log.step()
                    }
                }
            }
        }
    }

    // Keep IDs monotonic even if older schedules were deleted.
    connection.execSQL("INSERT INTO sqlite_sequence (name, seq) SELECT 'pills', 0 WHERE NOT EXISTS (SELECT 1 FROM sqlite_sequence WHERE name = 'pills')")
    connection.execSQL("UPDATE sqlite_sequence SET seq = max(seq, coalesce((SELECT seq FROM sqlite_sequence WHERE name = 'old_pills'), 0)) WHERE name = 'pills'")
    connection.execSQL("DROP TABLE old_pills")

    // Keep all original log rows, including duplicates and off-schedule Takes.
    // 1970-01-01 was Thursday (Monday-first index 3).
    connection.execSQL("ALTER TABLE pill_history ADD COLUMN occurrenceEpochDay INTEGER")
    connection.execSQL("""
        UPDATE pill_history SET occurrenceEpochDay = takenAtEpochDay
        WHERE EXISTS (
            SELECT 1 FROM pills WHERE id = pill_history.pillId AND time BETWEEN 0 AND 1439
                AND daysOfWeek & (1 << (((takenAtEpochDay + 3) % 7 + 7) % 7)) != 0
        )
    """)
    connection.execSQL("CREATE INDEX index_pill_history_pillId_occurrenceEpochDay ON pill_history (pillId, occurrenceEpochDay)")
}

private fun legacyWeekdays(frequency: String): Long = when (frequency.trim().lowercase()) {
    "daily", "every day" -> 127
    "weekdays" -> 31
    "weekends" -> 96
    else -> 0
}

private val legacyTimePattern = Regex("""(\d{1,2}):(\d{2})\s*(am|pm)?""", RegexOption.IGNORE_CASE)

private fun legacyMinutes(time: String): Long {
    val (hours, minutes, period) = legacyTimePattern.matchEntire(time.trim())?.destructured ?: return -1
    val hour = hours.toLong()
    val minute = minutes.toLong()
    if (minute !in 0..59) return -1
    val hour24 = when {
        period.isEmpty() && hour in 0..23 -> hour
        period.isNotEmpty() && hour in 1..12 -> hour % 12 + if (period.equals("pm", true)) 12 else 0
        else -> return -1
    }
    return hour24 * 60 + minute
}
