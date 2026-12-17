package com.example.aviscito.features.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.aviscito.theme.dayLabel
import com.example.aviscito.theme.focusOutline
import kotlinx.datetime.LocalDate

private val dayHeaders = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

@Composable
fun CalendarGrid(
    year: Int,
    month: Int,
    takenEpochDays: Set<Long>,
    selectedEpochDay: Long?,
    onDayClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val monthLength = daysInMonth(year, month)
    val offset = LocalDate(year, month, 1).dayOfWeek.ordinal

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val compactLabels = maxWidth < 340.dp || LocalDensity.current.fontScale > 1.25f
        Column(Modifier.selectableGroup()) {
            Row(Modifier.fillMaxWidth()) {
                dayHeaders.forEach { day ->
                    Text(
                        if (compactLabels) day.take(1) else day,
                        Modifier.weight(1f).clearAndSetSemantics {},
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            repeat((offset + monthLength + 6) / 7) { week ->
                Row(Modifier.fillMaxWidth()) {
                    repeat(7) { column ->
                        val day = week * 7 + column - offset + 1
                        if (day in 1..monthLength) {
                            val date = LocalDate(year, month, day)
                            val epochDay = date.toEpochDays()
                            CalendarDayCell(
                                date, epochDay in takenEpochDays, epochDay == selectedEpochDay,
                                Modifier.weight(1f),
                            ) { onDayClick(epochDay) }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    logged: Boolean,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    Column(
        modifier.padding(2.dp).clip(shape)
            .background(if (selected) colors.primaryContainer else Color.Transparent)
            .focusOutline(shape)
            .selectable(selected = selected, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = "${date.dayLabel()}, ${date.year}"
                stateDescription = if (logged) "Dose recorded" else "No dose recorded"
            }
            .heightIn(min = 48.dp)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            date.day.toString(),
            Modifier.clearAndSetSemantics {},
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        if (logged) LoggedDayMarker() else Spacer(Modifier.size(6.dp))
    }
}

@Composable
internal fun LoggedDayMarker() {
    Box(Modifier.size(6.dp).background(MaterialTheme.colorScheme.onSecondaryContainer, CircleShape))
}
