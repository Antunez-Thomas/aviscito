package com.example.aviscito.features.pilltracker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aviscito.data.PillRepository
import com.example.aviscito.data.observeLocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

class PillViewModel(private val repository: PillRepository) : ViewModel() {
    @OptIn(ExperimentalCoroutinesApi::class)
    val state = observeLocalDate().flatMapLatest { date ->
        repository.observePillsForDay(date)
            .map { pills -> PillUiState(date, pills) }
            .onStart { emit(PillUiState()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(replayExpirationMillis = 0), PillUiState())

    fun observeLoggedOccurrences(pillId: Long) = repository.observeLoggedOccurrences(pillId)

    suspend fun logDose(pillId: Long, today: LocalDate, occurrence: LocalDate?) =
        repository.logDose(pillId, today, occurrence)

    fun handleEvent(event: PillUIEvent) {
        viewModelScope.launch {
            when (event) {
                is PillUIEvent.AddPill -> repository.addPill(event.name, event.daysOfWeek, event.time)
                is PillUIEvent.MarkAsTaken -> repository.markAsTaken(event.id, event.date)
                is PillUIEvent.MarkAsNotTaken -> repository.markAsNotTaken(event.id, event.date)
            }
        }
    }
}
