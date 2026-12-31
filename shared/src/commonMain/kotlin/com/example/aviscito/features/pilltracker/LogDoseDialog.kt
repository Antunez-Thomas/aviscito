package com.example.aviscito.features.pilltracker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.aviscito.data.LogDoseResult
import com.example.aviscito.data.PillEntity
import com.example.aviscito.data.weekdayBit
import com.example.aviscito.theme.dayLabel
import com.example.aviscito.theme.focusOutline
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

private const val MILLIS_PER_DAY = 86_400_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LogDoseDialog(
    pill: PillEntity,
    today: LocalDate,
    viewModel: PillViewModel,
    onDismiss: () -> Unit,
) {
    var occurrence by remember { mutableStateOf<LocalDate?>(null) }
    var choosingDate by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<LogDoseResult?>(null) }
    val scope = rememberCoroutineScope()
    val loggedDays by remember(pill.id) { viewModel.observeLoggedOccurrences(pill.id) }
        .collectAsState(initial = null)

    if (choosingDate) {
        val selectableDates = remember(pill, today, loggedDays) {
            val completed = loggedDays.orEmpty().toSet()
            object : SelectableDates {
                override fun isSelectableYear(year: Int) = year <= today.year

                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val day = utcTimeMillis / MILLIS_PER_DAY
                    val date = LocalDate.fromEpochDays(day)
                    return date < today && pill.daysOfWeek and date.weekdayBit != 0 && day !in completed
                }
            }
        }
        val picker = rememberDatePickerState(
            initialSelectedDateMillis = occurrence?.toEpochDays()?.times(MILLIS_PER_DAY),
            initialDisplayedMonthMillis = today.toEpochDays() * MILLIS_PER_DAY,
            selectableDates = selectableDates,
        )
        val selected = picker.selectedDateMillis?.takeIf(selectableDates::isSelectableDate)
        DatePickerDialog(
            onDismissRequest = { choosingDate = false },
            confirmButton = {
                TextButton(
                    enabled = selected != null,
                    onClick = {
                        occurrence = selected?.let { LocalDate.fromEpochDays(it / MILLIS_PER_DAY) }
                        result = null
                        choosingDate = false
                    },
                ) { Text("Use date") }
            },
            dismissButton = { TextButton(onClick = { choosingDate = false }) { Text("Back") } },
        ) { DatePicker(state = picker, showModeToggle = false) }
        return
    }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text("Log dose") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Record a dose of ${pill.name} already taken today.")
                val date = occurrence
                if (date == null) {
                    Text("The app allows one unscheduled log per medication per day.")
                } else {
                    Text("Scheduled for ${date.dayLabel()}, ${date.year}")
                    TextButton(onClick = { occurrence = null; result = null }, enabled = !saving) {
                        Text("Leave unscheduled")
                    }
                }
                if (pill.daysOfWeek != 0 && pill.time in 0..1439) {
                    TextButton(
                        onClick = { choosingDate = true },
                        enabled = !saving && loggedDays != null && result != LogDoseResult.DateChanged,
                    ) { Text("Choose earlier scheduled date") }
                }
                val feedback = when (result) {
                    LogDoseResult.Unavailable -> if (date == null) "An unscheduled dose has already been logged today."
                        else "This scheduled date is no longer available."
                    LogDoseResult.DateChanged -> "The local date changed. Close and reopen Log dose."
                    else -> null
                }
                if (feedback != null) Text(feedback, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
        },
        confirmButton = {
            Button(
                enabled = !saving && result != LogDoseResult.DateChanged,
                modifier = Modifier.focusOutline(),
                onClick = {
                    if (!saving) {
                        saving = true
                        scope.launch {
                            result = viewModel.logDose(pill.id, today, occurrence)
                            saving = false
                            if (result == LogDoseResult.Saved) onDismiss()
                        }
                    }
                },
            ) { Text("Save log") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel") } },
    )
}
