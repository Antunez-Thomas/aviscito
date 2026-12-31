package com.example.aviscito.data

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class PillForDay(
    @Embedded val pill: PillEntity,
    val isScheduled: Boolean,
    val isTaken: Boolean
)

@Dao
interface PillDao {
    @Query("SELECT * FROM pills ORDER BY id")
    fun observeSchedules(): Flow<List<PillEntity>>

    @Insert
    suspend fun insert(pill: PillEntity)

    @Query("""
        SELECT pills.*, (daysOfWeek & :weekdayBit != 0 AND time BETWEEN 0 AND 1439) AS isScheduled,
            EXISTS(SELECT 1 FROM pill_history WHERE pillId = pills.id
                AND occurrenceEpochDay = :epochDay) AS isTaken
        FROM pills ORDER BY time ASC
    """)
    fun observePillsForDay(epochDay: Long, weekdayBit: Int): Flow<List<PillForDay>>

    // SQLite serializes writers. The existence check and insert share one statement.
    @Query("""
        INSERT INTO pill_history
            (pillId, pillName, takenAtMillis, takenAtEpochDay, scheduledTime, occurrenceEpochDay)
        SELECT id, name, :takenAtMillis, :takenAtEpochDay, time, :occurrenceEpochDay
        FROM pills
        WHERE id = :pillId AND daysOfWeek & :weekdayBit != 0 AND time BETWEEN 0 AND 1439
            AND NOT EXISTS(SELECT 1 FROM pill_history
                WHERE pillId = :pillId AND occurrenceEpochDay = :occurrenceEpochDay)
    """)
    suspend fun take(
        pillId: Long,
        occurrenceEpochDay: Long,
        weekdayBit: Int,
        takenAtMillis: Long,
        takenAtEpochDay: Long
    ): Long

    @Query("""
        INSERT INTO pill_history
            (pillId, pillName, takenAtMillis, takenAtEpochDay, scheduledTime, occurrenceEpochDay)
        SELECT id, name, :takenAtMillis, :takenAtEpochDay, $UNSCHEDULED_LOG_TIME, NULL
        FROM pills
        WHERE id = :pillId AND NOT EXISTS (
            SELECT 1 FROM pill_history WHERE pillId = :pillId
                AND occurrenceEpochDay IS NULL AND scheduledTime = $UNSCHEDULED_LOG_TIME
                AND takenAtEpochDay = :takenAtEpochDay
        )
    """)
    suspend fun logUnscheduled(pillId: Long, takenAtMillis: Long, takenAtEpochDay: Long): Long

    @Query("SELECT DISTINCT occurrenceEpochDay FROM pill_history WHERE pillId = :pillId AND occurrenceEpochDay IS NOT NULL")
    fun observeLoggedOccurrences(pillId: Long): Flow<List<Long>>

    @Query("DELETE FROM pill_history WHERE id = :entryId")
    suspend fun removeLog(entryId: Long)

    @Query("DELETE FROM pill_history WHERE pillId = :pillId AND occurrenceEpochDay = :occurrenceEpochDay")
    suspend fun undo(pillId: Long, occurrenceEpochDay: Long)

    @Query("SELECT DISTINCT takenAtEpochDay FROM pill_history WHERE takenAtEpochDay BETWEEN :startEpochDay AND :endEpochDay ORDER BY takenAtEpochDay ASC")
    fun getTakenDaysInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<Long>>

    @Query("SELECT * FROM pill_history WHERE takenAtEpochDay = :epochDay ORDER BY scheduledTime ASC")
    fun getHistoryForDay(epochDay: Long): Flow<List<PillHistoryEntry>>
}
