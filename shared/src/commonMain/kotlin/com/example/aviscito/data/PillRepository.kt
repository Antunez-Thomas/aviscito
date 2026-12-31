package com.example.aviscito.data

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

enum class LogDoseResult { Saved, Unavailable, DateChanged }

class PillRepository(
    private val dao: PillDao,
    private val clock: Clock = Clock.System,
    private val timeZone: () -> TimeZone = TimeZone::currentSystemDefault
) {
    fun observePillsForDay(date: LocalDate): Flow<List<PillForDay>> =
        dao.observePillsForDay(date.toEpochDays(), date.weekdayBit)

    suspend fun addPill(name: String, daysOfWeek: Int, time: Int) {
        dao.insert(PillEntity(name = name, daysOfWeek = daysOfWeek, time = time))
    }

    suspend fun markAsTaken(pillId: Long, occurrenceDate: LocalDate) {
        val now = clock.now()
        dao.take(
            pillId = pillId,
            occurrenceEpochDay = occurrenceDate.toEpochDays(),
            weekdayBit = occurrenceDate.weekdayBit,
            takenAtMillis = now.toEpochMilliseconds(),
            takenAtEpochDay = now.toLocalDateTime(timeZone()).date.toEpochDays()
        )
    }

    fun observeLoggedOccurrences(pillId: Long): Flow<List<Long>> = dao.observeLoggedOccurrences(pillId)

    suspend fun logDose(
        pillId: Long,
        expectedDate: LocalDate,
        occurrenceDate: LocalDate?
    ): LogDoseResult {
        val now = clock.now()
        val actualDate = now.toLocalDateTime(timeZone()).date
        if (actualDate != expectedDate) return LogDoseResult.DateChanged
        if (occurrenceDate != null && occurrenceDate >= actualDate) return LogDoseResult.Unavailable

        val timestamp = now.toEpochMilliseconds()
        val actualDay = actualDate.toEpochDays()
        val rowId = if (occurrenceDate == null) {
            dao.logUnscheduled(pillId, timestamp, actualDay)
        } else {
            dao.take(pillId, occurrenceDate.toEpochDays(), occurrenceDate.weekdayBit, timestamp, actualDay)
        }
        return if (rowId == -1L) LogDoseResult.Unavailable else LogDoseResult.Saved
    }

    suspend fun removeLog(entryId: Long) = dao.removeLog(entryId)

    suspend fun markAsNotTaken(pillId: Long, occurrenceDate: LocalDate) {
        dao.undo(pillId, occurrenceDate.toEpochDays())
    }

    fun getTakenDaysInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<Long>> =
        dao.getTakenDaysInRange(startEpochDay, endEpochDay)

    fun getHistoryForDay(epochDay: Long): Flow<List<PillHistoryEntry>> =
        dao.getHistoryForDay(epochDay)
}
