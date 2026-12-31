package com.example.aviscito.features.pilltracker

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.aviscito.data.PillForDay
import com.example.aviscito.data.daysOfWeekToText
import com.example.aviscito.data.toDisplayTime
import com.example.aviscito.theme.focusOutline
import kotlinx.datetime.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PillRow(dose: PillForDay, date: LocalDate, onEvent: (PillUIEvent) -> Unit, onLogDose: () -> Unit) {
    val pill = dose.pill
    val frequency = pill.legacyFrequency ?: daysOfWeekToText(pill.daysOfWeek)
    val time = pill.legacyTime ?: pill.time.toDisplayTime()
    val colors = MaterialTheme.colorScheme
    val status = when {
        dose.isTaken -> "Taken today"
        dose.isScheduled -> "Pending today"
        else -> "Not scheduled today"
    }
    val action = if (dose.isTaken) "Undo" else "Take"
    val statusColor by animateColorAsState(
        targetValue = if (dose.isTaken) colors.secondaryContainer else colors.surfaceContainer,
        animationSpec = tween(140),
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = colors.surfaceContainerLowest,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(pill.name, style = MaterialTheme.typography.titleLarge)
            Text(time, style = MaterialTheme.typography.titleMedium, color = colors.primary)
            Text(frequency, color = colors.onSurfaceVariant)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.padding(end = 12.dp),
                    shape = MaterialTheme.shapes.small,
                    color = statusColor,
                    contentColor = colors.onSurface,
                ) {
                    Text(
                        status,
                        Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                if (dose.isScheduled) {
                    val actionModifier = Modifier.focusOutline().semantics {
                        contentDescription = if (dose.isTaken) "Undo dose for ${pill.name}" else "Take ${pill.name} at $time"
                    }
                    Button(
                        onClick = {
                            val event = if (dose.isTaken) PillUIEvent.MarkAsNotTaken(pill.id, date)
                            else PillUIEvent.MarkAsTaken(pill.id, date)
                            onEvent(event)
                        },
                        modifier = actionModifier,
                        colors = if (dose.isTaken) ButtonDefaults.buttonColors(
                            containerColor = colors.surfaceContainer,
                            contentColor = colors.primary,
                        ) else ButtonDefaults.buttonColors(),
                        shape = MaterialTheme.shapes.small,
                    ) { Text(action) }
                }
                TextButton(
                    onClick = onLogDose,
                    modifier = Modifier.focusOutline().semantics { contentDescription = "Log dose for ${pill.name}" },
                    shape = MaterialTheme.shapes.small,
                ) { Text("Log dose") }
            }
        }
    }
}
