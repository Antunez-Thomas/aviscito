package com.example.aviscito.features.pilltracker

import com.example.aviscito.data.PillForDay
import kotlinx.datetime.LocalDate

data class PillUiState(
    val date: LocalDate? = null,
    val pills: List<PillForDay> = emptyList()
)
