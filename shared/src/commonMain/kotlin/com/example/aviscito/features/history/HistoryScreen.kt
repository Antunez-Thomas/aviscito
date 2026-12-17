package com.example.aviscito.features.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.example.aviscito.data.toDisplayTime
import com.example.aviscito.theme.*
import compose.icons.FeatherIcons
import compose.icons.feathericons.ChevronLeft
import compose.icons.feathericons.ChevronRight
import kotlinx.datetime.LocalDate
import org.koin.compose.koinInject

@Composable
fun HistoryScreen(viewModel: HistoryViewModel = koinInject()) {
    val state by viewModel.state.collectAsState()
    ScreenList {
        item { PageHeading("History", "Review your recorded doses by day.") }
        item {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val calendar: @Composable () -> Unit = {
                    MonthPanel(state, viewModel::prevMonth, viewModel::nextMonth) { day ->
                        viewModel.selectDay(day.takeUnless { it == state.selectedEpochDay })
                    }
                }
                if (maxWidth >= 700.dp) {
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        Box(Modifier.weight(1.15f)) { calendar() }
                        Box(Modifier.weight(1f)) { DayLog(state) }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        calendar()
                        DayLog(state)
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthPanel(
    state: HistoryUiState,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onDayClick: (Long) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onPrevious, modifier = Modifier.focusOutline()) {
                    Icon(FeatherIcons.ChevronLeft, "Previous month")
                }
                Text(
                    monthLabel(state.currentYear, state.currentMonth),
                    Modifier.weight(1f).semantics { heading(); liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.titleLarge,
                )
                IconButton(onNext, modifier = Modifier.focusOutline()) {
                    Icon(FeatherIcons.ChevronRight, "Next month")
                }
            }
            if (state.isLoading) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            CalendarGrid(
                year = state.currentYear,
                month = state.currentMonth,
                takenEpochDays = state.takenEpochDays,
                selectedEpochDay = state.selectedEpochDay,
                onDayClick = onDayClick,
            )
            Row(
                Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LoggedDayMarker()
                Text("Dose recorded", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun DayLog(state: HistoryUiState) {
    val selected = state.selectedEpochDay
    if (selected == null) {
        EmptyPanel("Daily log", "Select a date to see its recorded doses.")
        return
    }
    val date = LocalDate.fromEpochDays(selected)
    Surface(
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(date.dayLabel(), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            if (state.historyForSelectedDay.isEmpty()) {
                Text("No doses recorded.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            state.historyForSelectedDay.forEach { entry ->
                HorizontalDivider()
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(entry.pillName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (entry.scheduledTime in 0..1439) "Scheduled for ${entry.scheduledTime.toDisplayTime()}"
                        else "Scheduled time unavailable",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
