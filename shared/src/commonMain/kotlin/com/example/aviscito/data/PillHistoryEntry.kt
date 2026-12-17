package com.example.aviscito.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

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
