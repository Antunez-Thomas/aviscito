package com.example.aviscito.features.pilltracker

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.aviscito.data.toDisplayTime
import com.example.aviscito.theme.focusOutline
import compose.icons.FeatherIcons
import compose.icons.feathericons.Clock

private val weekdays = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddPillDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, daysOfWeek: Int, time: Int) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var daysOfWeek by rememberSaveable { mutableIntStateOf(0) }
    var selectedMinutes by rememberSaveable { mutableIntStateOf(480) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val nameError = submitted && name.isBlank()
    val daysError = submitted && daysOfWeek == 0
    val nameFocus = remember { FocusRequester() }
    val daysFocus = remember { FocusRequester() }
    val timeFocus = remember { FocusRequester() }
    var restoreTimeFocus by remember { mutableStateOf(false) }
    LaunchedEffect(showTimePicker) {
        if (!showTimePicker && restoreTimeFocus) {
            timeFocus.requestFocus()
            restoreTimeFocus = false
        }
    }

    val scale = remember { Animatable(0.985f) }
    LaunchedEffect(scale) { scale.animateTo(1f, tween(160, easing = LinearOutSlowInEasing)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        },
        title = { Text("Add pill", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Pill name") },
                    singleLine = true,
                    isError = nameError,
                    supportingText = if (nameError) {
                        { Text("Enter a pill name.", Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
                    } else null,
                    modifier = Modifier.fillMaxWidth().focusRequester(nameFocus),
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Scheduled days", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        weekdays.forEachIndexed { index, day ->
                            FilterChip(
                                selected = (daysOfWeek and (1 shl index)) != 0,
                                onClick = { daysOfWeek = daysOfWeek xor (1 shl index) },
                                label = { Text(day.take(3)) },
                                modifier = Modifier
                                    .then(if (index == 0) Modifier.focusRequester(daysFocus) else Modifier)
                                    .focusOutline()
                                    .semantics { contentDescription = day },
                            )
                        }
                    }
                    if (daysError) {
                        Text(
                            "Choose at least one day.",
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Scheduled time", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(
                        onClick = {
                            restoreTimeFocus = true
                            showTimePicker = true
                        },
                        modifier = Modifier.fillMaxWidth().focusRequester(timeFocus).focusOutline().semantics {
                            contentDescription = "Change scheduled time, ${selectedMinutes.toDisplayTime()}"
                        },
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Icon(FeatherIcons.Clock, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(selectedMinutes.toDisplayTime())
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    submitted = true
                    when {
                        name.isBlank() -> nameFocus.requestFocus()
                        daysOfWeek == 0 -> daysFocus.requestFocus()
                        else -> onSave(name, daysOfWeek, selectedMinutes)
                    }
                },
                modifier = Modifier.focusOutline(),
                shape = MaterialTheme.shapes.small,
            ) { Text("Save pill") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.focusOutline()) { Text("Cancel") }
        },
    )

    if (showTimePicker) {
        MaterialTimePickerDialog(
            initialHour = selectedMinutes / 60,
            initialMinute = selectedMinutes % 60,
            onDismiss = { showTimePicker = false },
            onConfirm = { hour, minute ->
                selectedMinutes = hour * 60 + minute
                showTimePicker = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MaterialTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit,
) {
    val picker = rememberTimePickerState(initialHour, initialMinute, is24Hour = false)
    var useText by rememberSaveable { mutableStateOf(false) }
    var hourText by rememberSaveable { mutableStateOf(initialHour.toString()) }
    var minuteText by rememberSaveable { mutableStateOf(initialMinute.toString().padStart(2, '0')) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val hour = hourText.toIntOrNull()?.takeIf { it in 0..23 }
    val minute = minuteText.toIntOrNull()?.takeIf { it in 0..59 }
    val entryFocus = remember { FocusRequester() }

    LaunchedEffect(useText) {
        if (useText) entryFocus.requestFocus()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set scheduled time") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(
                    onClick = {
                        if (!useText) {
                            hourText = picker.hour.toString()
                            minuteText = picker.minute.toString().padStart(2, '0')
                            submitted = false
                        } else {
                            if (hour != null) picker.hour = hour
                            if (minute != null) picker.minute = minute
                        }
                        useText = !useText
                    },
                    modifier = Modifier.focusOutline(),
                ) { Text(if (useText) "Use clock" else "Type time") }
                if (useText) {
                    OutlinedTextField(
                        value = hourText,
                        onValueChange = { hourText = it },
                        label = { Text("Hour (0–23)") },
                        isError = submitted && hour == null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().focusRequester(entryFocus),
                    )
                    OutlinedTextField(
                        value = minuteText,
                        onValueChange = { minuteText = it },
                        label = { Text("Minute (0–59)") },
                        isError = submitted && minute == null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (submitted && (hour == null || minute == null)) {
                        Text(
                            "Enter an hour from 0 to 23 and a minute from 0 to 59.",
                            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                } else {
                    TimePicker(state = picker, layoutType = TimePickerLayoutType.Vertical)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    submitted = true
                    if (!useText) onConfirm(picker.hour, picker.minute)
                    else if (hour != null && minute != null) onConfirm(hour, minute)
                },
                modifier = Modifier.focusOutline(),
                shape = MaterialTheme.shapes.small,
            ) { Text("Set time") }
        },
        dismissButton = {
            TextButton(onDismiss, modifier = Modifier.focusOutline()) { Text("Cancel") }
        },
    )
}
