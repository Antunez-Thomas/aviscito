package com.example.aviscito.reminders

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun RemindersPanel(controller: ReminderController) {
    val status by controller.status.collectAsState()
    val context = LocalContext.current
    var settingsError by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        controller.onForeground()
    }
    fun openSettings(intent: Intent) {
        try {
            context.startActivity(intent)
            settingsError = false
        } catch (_: ActivityNotFoundException) {
            settingsError = true
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Reminders", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                Switch(
                    checked = status.settings.enabled,
                    onCheckedChange = { controller.updateSettings(status.settings.copy(enabled = it)) },
                    modifier = Modifier.semantics { contentDescription = "Enable pill reminders" },
                )
            }
            Text("Get an Aviscito notification at your scheduled pill times.")
            if (status.settings.enabled) {
                Column(Modifier.selectableGroup()) {
                    for (alarm in listOf(false, true)) {
                        Row(
                            Modifier.fillMaxWidth()
                                .selectable(
                                    selected = status.settings.alarmMode == alarm,
                                    onClick = { controller.updateSettings(status.settings.copy(alarmMode = alarm)) },
                                    role = Role.RadioButton,
                                ).padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            RadioButton(selected = status.settings.alarmMode == alarm, onClick = null)
                            Text(if (alarm) "Alarm with vibration" else "Notification")
                        }
                    }
                }
                if (status.settings.alarmMode) {
                    Text("The system alarm tone and vibration run for up to two minutes. Use Stop in the alarm notification to end them earlier.")
                }
                if (!status.notificationsAllowed) {
                    Text("Notifications are off. Allow Aviscito reminders so alerts and their Stop action can appear.")
                    if (Build.VERSION.SDK_INT >= 33 && !controller.alerts.runtimePermissionGranted()) {
                        Button(onClick = { permission.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                            Text("Allow notifications")
                        }
                    }
                    Button(onClick = {
                        openSettings(
                            if (Build.VERSION.SDK_INT >= 26) Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                        )
                    }) { Text("Notification settings") }
                }
                if (Build.VERSION.SDK_INT >= 31 && !status.exactAllowed) {
                    Text("Exact alarm access is off. Reminders use notifications only and may arrive late.")
                    Button(onClick = {
                        openSettings(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.fromParts("package", context.packageName, null)))
                    }) { Text("Open exact alarm settings") }
                } else if (status.settings.alarmMode && status.alarmUnavailable != null) {
                    Text("${status.alarmUnavailable} Reminders use notifications only.")
                }
                if (settingsError) Text("This device could not open the requested Android settings.")
            }
        }
    }
}
