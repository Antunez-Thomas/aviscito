package com.example.aviscito.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aviscito.data.PillEntity
import com.example.aviscito.data.PillRepository
import com.example.aviscito.data.observeLocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

data class HomeUiState(
    val date: LocalDate? = null,
    val pendingPills: List<PillEntity> = emptyList()
)

class HomeViewModel(
    private val repository: PillRepository,
    dates: Flow<LocalDate> = observeLocalDate()
) : ViewModel() {
    val state = observeToday(repository, dates)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(replayExpirationMillis = 0), HomeUiState())

    fun markAsTaken(id: Long, date: LocalDate) {
        viewModelScope.launch { repository.markAsTaken(id, date) }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
internal fun observeToday(repository: PillRepository, dates: Flow<LocalDate>): Flow<HomeUiState> =
    dates.flatMapLatest { date ->
        repository.observePillsForDay(date).map { pills ->
            HomeUiState(date, pills.filter { it.isScheduled && !it.isTaken }.map { it.pill })
        }.onStart { emit(HomeUiState()) }
    }
