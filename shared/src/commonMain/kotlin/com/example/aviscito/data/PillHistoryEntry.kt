package com.example.aviscito.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// Reserve a value outside scheduled minutes (0–1439) and legacy unavailable time (-1).
internal const val UNSCHEDULED_LOG_TIME = -2

@Entity(tableName = "pill_history", indices = [Index("pillId", "occurrenceEpochDay")])
data class PillHistoryEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val pillId: Long,
    val pillName: String,
    val takenAtMillis: Long,
    val takenAtEpochDay: Long,
    val scheduledTime: Int,
    val occurrenceEpochDay: Long?
)

internal val PillHistoryEntry.isExplicitUnscheduled: Boolean
    get() = occurrenceEpochDay == null && scheduledTime == UNSCHEDULED_LOG_TIME
