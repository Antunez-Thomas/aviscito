package com.example.aviscito.features.pilltracker

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.aviscito.data.PillEntity
import com.example.aviscito.theme.*
import kotlinx.datetime.LocalDate
import compose.icons.FeatherIcons
import compose.icons.feathericons.ArrowLeft
import compose.icons.feathericons.Plus
import org.koin.compose.koinInject

@Composable
fun PillListScreen(
    viewModel: PillViewModel = koinInject(),
    onNavigateBack: (() -> Unit)? = null,
) {
    val state by viewModel.state.collectAsState()
    var showDialog by rememberSaveable { mutableStateOf(false) }
    var logging by remember { mutableStateOf<Pair<PillEntity, LocalDate>?>(null) }
    PillListScreenContent(
        state, viewModel::handleEvent, showDialog, { showDialog = it },
        onLogDose = { pill, date -> logging = pill to date },
        onNavigateBack = onNavigateBack,
    )
    logging?.let { (pill, date) ->
        LogDoseDialog(
            pill = pill,
            today = date,
            viewModel = viewModel,
            onDismiss = { logging = null },
        )
    }
}

@Composable
fun PillListScreenContent(
    state: PillUiState,
    onEvent: (PillUIEvent) -> Unit,
    showDialog: Boolean,
    onShowDialogChange: (Boolean) -> Unit,
    onLogDose: (PillEntity, LocalDate) -> Unit,
    onNavigateBack: (() -> Unit)? = null,
) {
    val date = state.date
    ScreenList {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onNavigateBack != null) {
                    TextButton(onNavigateBack, modifier = Modifier.focusOutline()) {
                        Icon(FeatherIcons.ArrowLeft, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Back to Today")
                    }
                }
                PageHeading("Pills", "Manage your medication schedules.")
                Button(
                    onClick = { onShowDialogChange(true) },
                    modifier = Modifier.focusOutline(),
                    shape = MaterialTheme.shapes.small,
                ) {
                    Icon(FeatherIcons.Plus, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Add pill")
                }
            }
        }
        when {
            date == null -> item { CircularProgressIndicator() }
            state.pills.isEmpty() -> item {
                EmptyPanel("No pills scheduled", "Add a pill to choose its days and time.")
            }
            else -> items(state.pills, key = { it.pill.id }) { dose ->
                PillRow(dose, date, onEvent) { onLogDose(dose.pill, date) }
            }
        }
    }

    if (showDialog) {
        AddPillDialog(
            onDismiss = { onShowDialogChange(false) },
            onSave = { name, days, time ->
                onEvent(PillUIEvent.AddPill(name, days, time))
                onShowDialogChange(false)
            },
        )
    }
}
