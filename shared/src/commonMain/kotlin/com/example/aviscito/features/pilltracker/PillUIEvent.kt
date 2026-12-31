package com.example.aviscito.features.pilltracker

import kotlinx.datetime.LocalDate

sealed interface PillUIEvent {
    data class AddPill(val name: String, val daysOfWeek: Int, val time: Int) : PillUIEvent
    data class MarkAsTaken(val id: Long, val date: LocalDate) : PillUIEvent
    data class MarkAsNotTaken(val id: Long, val date: LocalDate) : PillUIEvent
}
