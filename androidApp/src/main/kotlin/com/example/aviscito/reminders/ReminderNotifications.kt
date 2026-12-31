package com.example.aviscito.reminders

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.RingtoneManager
import android.os.Build
import android.os.Vibrator
import android.os.VibratorManager
import com.example.aviscito.MainActivity
import com.example.aviscito.R

internal const val ALARM_NOTIFICATION_ID = 102
private const val REMINDER_NOTIFICATION_ID = 101
private const val REMINDER_CHANNEL = "pill_reminders"
private const val ALARM_CHANNEL = "pill_reminder_alarm"

internal class ReminderNotifications(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    init {
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(REMINDER_CHANNEL, "Pill reminders", NotificationManager.IMPORTANCE_DEFAULT))
            manager.createNotificationChannel(
                NotificationChannel(ALARM_CHANNEL, "Pill reminder alarms", NotificationManager.IMPORTANCE_HIGH).apply {
                    setSound(null, null)
                    enableVibration(false)
                },
            )
        }
    }

    fun runtimePermissionGranted() = Build.VERSION.SDK_INT < 33 ||
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun canNotify() = runtimePermissionGranted() && manager.areNotificationsEnabled() && isChannelEnabled(REMINDER_CHANNEL)

    fun alarmUnavailable(): String? = when {
        !isChannelEnabled(ALARM_CHANNEL) -> "Alarm notifications are off in Android settings."
        !interruptionsAllowAlarm() -> "The device’s interruption settings are limiting alarms."
        context.getSystemService(AudioManager::class.java).getStreamVolume(AudioManager.STREAM_ALARM) == 0 ->
            "The device’s alarm volume is off."
        RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM) == null ->
            "No system alarm tone is selected."
        !reminderVibrator(context).hasVibrator() -> "Vibration is unavailable on this device."
        else -> null
    }

    fun interruptionsAllowAlarm(): Boolean = when (manager.currentInterruptionFilter) {
        NotificationManager.INTERRUPTION_FILTER_ALL, NotificationManager.INTERRUPTION_FILTER_ALARMS -> true
        else -> false
    }

    private fun isChannelEnabled(id: String) = Build.VERSION.SDK_INT < 26 ||
        manager.getNotificationChannel(id)?.importance?.let { it != NotificationManager.IMPORTANCE_NONE } == true

    fun postReminder(count: Int, fallback: String? = null) {
        if (!canNotify()) return
        val summary = if (fallback == null) message(count) else "${message(count)} ${fallback.trimEnd('.')}."
        val reminder = base(REMINDER_CHANNEL).setAutoCancel(true).setContentText(summary)
        if (fallback != null) reminder.setStyle(Notification.BigTextStyle().bigText(summary))
        if (Build.VERSION.SDK_INT < 26) reminder.setDefaults(Notification.DEFAULT_ALL)
        manager.notify(REMINDER_NOTIFICATION_ID, reminder.build())
    }

    fun cancelReminder() = manager.cancel(REMINDER_NOTIFICATION_ID)

    fun alarmNotification(count: Int): Notification {
        val stop = PendingIntent.getBroadcast(
            context, 0, Intent(context, ReminderReceiver::class.java).setAction(STOP_REMINDER),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val stopAction = Notification.Action.Builder(null, "Stop", stop).build()
        return base(ALARM_CHANNEL).setContentText(message(count))
            .setOngoing(true).setCategory(Notification.CATEGORY_ALARM)
            .setPublicVersion(builder(ALARM_CHANNEL).setSmallIcon(R.drawable.ic_pill_reminder)
                .setContentTitle("Aviscito alarm").addAction(stopAction).build())
            .addAction(stopAction)
            .build()
    }

    private fun message(count: Int) = if (count == 1) "A scheduled dose is due." else "$count scheduled doses are due."

    private fun base(channel: String): Notification.Builder {
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return builder(channel)
            .setSmallIcon(R.drawable.ic_pill_reminder)
            .setContentTitle("Aviscito reminder")
            .setContentIntent(open)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setPublicVersion(
                builder(channel).setSmallIcon(R.drawable.ic_pill_reminder)
                    .setContentTitle("Aviscito reminder").build(),
            )
    }

    @Suppress("DEPRECATION")
    private fun builder(channel: String) =
        if (Build.VERSION.SDK_INT >= 26) Notification.Builder(context, channel) else Notification.Builder(context)
}

@Suppress("DEPRECATION")
internal fun reminderVibrator(context: Context): Vibrator =
    if (Build.VERSION.SDK_INT >= 31) context.getSystemService(VibratorManager::class.java).defaultVibrator
    else context.getSystemService(Vibrator::class.java)
