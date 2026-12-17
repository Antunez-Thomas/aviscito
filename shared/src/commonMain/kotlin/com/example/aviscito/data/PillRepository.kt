package com.example.aviscito.data

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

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

    suspend fun markAsNotTaken(pillId: Long, occurrenceDate: LocalDate) {
        dao.undo(pillId, occurrenceDate.toEpochDays())
    }

    fun getTakenDaysInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<Long>> =
        dao.getTakenDaysInRange(startEpochDay, endEpochDay)

    fun getHistoryForDay(epochDay: Long): Flow<List<PillHistoryEntry>> =
        dao.getHistoryForDay(epochDay)
}
