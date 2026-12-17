package com.example.aviscito.features.home

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.aviscito.data.toDisplayTime
import com.example.aviscito.theme.*
import org.koin.compose.koinInject

@Composable
fun HomeScreen(
    onNavigateToPills: () -> Unit,
    viewModel: HomeViewModel = koinInject(),
) {
    val state by viewModel.state.collectAsState()
    val date = state.date
    val next = state.pendingPills.firstOrNull()
    val groups = state.pendingPills.drop(1).groupBy { pill ->
        when (pill.time / 60) {
            in 5..11 -> "Morning"
            in 12..16 -> "Afternoon"
            else -> "Evening"
        }
    }
    ScreenList {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PageHeading("Today", date?.dayLabel() ?: "Loading schedule…")
                OutlinedButton(onNavigateToPills, modifier = Modifier.focusOutline()) {
                    Text("Manage pills")
                }
            }
        }
        when {
            date == null -> item { CircularProgressIndicator() }
            next == null -> item {
                EmptyPanel("No pending doses", "You have no doses left to record for today.")
            }
            else -> {
                item(key = next.id) {
                    MedicationCard(
                        next.name, next.time.toDisplayTime(), featured = true,
                        modifier = Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null, placementSpec = tween(170)),
                    ) {
                        viewModel.markAsTaken(next.id, date)
                    }
                }
                listOf("Morning", "Afternoon", "Evening").forEach { period ->
                    val pills = groups[period].orEmpty()
                    if (pills.isNotEmpty()) {
                        item(key = period) {
                            Text(period, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                        }
                        items(pills, key = { it.id }) { pill ->
                            MedicationCard(
                                pill.name, pill.time.toDisplayTime(),
                                modifier = Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null, placementSpec = tween(170)),
                            ) {
                                viewModel.markAsTaken(pill.id, date)
                            }
                        }
                    }
                }
            }
        }
    }
}
