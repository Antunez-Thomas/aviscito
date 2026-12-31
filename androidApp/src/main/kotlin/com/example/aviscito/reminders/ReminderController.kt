package com.example.aviscito.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.util.Log
import com.example.aviscito.PillTrackerApp
import com.example.aviscito.data.PillDao
import com.example.aviscito.data.PillEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import java.util.UUID
import kotlin.time.Clock
import kotlin.time.Instant

internal const val EXACT_REMINDER = "com.example.aviscito.reminders.EXACT"
internal const val BACKUP_REMINDER = "com.example.aviscito.reminders.BACKUP"
internal const val STOP_REMINDER = "com.example.aviscito.reminders.STOP"
private const val TICKET = "ticket"
private const val DELIVERED = "delivered"
private const val ENABLED = "enabled"
private const val ALARM_MODE = "alarm_mode"

internal data class ReminderSettings(val enabled: Boolean, val alarmMode: Boolean)
internal data class ReminderStatus(
    val settings: ReminderSettings,
    val notificationsAllowed: Boolean,
    val exactAllowed: Boolean,
    val alarmUnavailable: String?,
)

internal class ReminderController(private val context: Context, private val dao: PillDao) {
    private val prefs = context.getSharedPreferences("pill_reminders", Context.MODE_PRIVATE)
    private val alarms = context.getSystemService(AlarmManager::class.java)
    internal val alerts = ReminderNotifications(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private var watching = false
    private val mutableStatus = MutableStateFlow(readStatus())
    val status = mutableStatus.asStateFlow()

    fun settings() = ReminderSettings(prefs.getBoolean(ENABLED, false), prefs.getBoolean(ALARM_MODE, false))
    fun exactAllowed() = Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()

    private fun readStatus() = ReminderStatus(
        settings(), alerts.canNotify(), exactAllowed(), alerts.alarmUnavailable(),
    )

    fun onForeground() {
        mutableStatus.value = readStatus()
        launch { reconcile() }
    }

    fun watchSchedules() {
        if (watching) return
        watching = true
        scope.launch {
            dao.observeSchedules().collect {
                try {
                    mutex.withLock { schedule(it, reset = false) }
                } catch (e: RuntimeException) {
                    if (e is CancellationException) throw e
                    Log.e("PillReminders", "Schedule update failed", e)
                }
            }
        }
    }

    fun updateSettings(settings: ReminderSettings) {
        prefs.edit().putBoolean(ENABLED, settings.enabled).putBoolean(ALARM_MODE, settings.alarmMode).apply()
        if (!settings.enabled || !settings.alarmMode) stopAlarm()
        if (!settings.enabled) alerts.cancelReminder()
        onForeground()
    }

    fun stopAlarm() {
        context.stopService(Intent(context, ReminderAlarmService::class.java))
    }

    fun handleBroadcast(intent: Intent, result: BroadcastReceiver.PendingResult) {
        launch(onFinished = result::finish) {
            when (intent.action) {
                EXACT_REMINDER, BACKUP_REMINDER -> deliver(intent)
                AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> reconcile()
                else -> reconcile(reset = true)
            }
        }
    }

    private fun launch(onFinished: () -> Unit = {}, block: suspend () -> Unit) {
        scope.launch {
            try {
                block()
            } catch (e: RuntimeException) {
                if (e is CancellationException) throw e
                Log.e("PillReminders", "Reminder operation failed", e)
            } finally {
                onFinished()
            }
        }
    }

    private suspend fun reconcile(reset: Boolean = false) = mutex.withLock {
        schedule(dao.observeSchedules().first(), reset)
    }

    private fun schedule(pills: List<PillEntity>, reset: Boolean) {
        val now = Clock.System.now()
        val zone = TimeZone.currentSystemDefault()
        val previous = readTicket()
        if (settings().enabled && !reset && previous?.zone == zone.id &&
            reminderIsDue(previous.millis, now.toEpochMilliseconds())
        ) return // Let the already-queued delivery validate the current schedules.

        cancelAlarms()
        val delivered = prefs.getStringSet(DELIVERED, emptySet()).orEmpty()
        val next = if (settings().enabled) {
            nextReminder(pills, now, zone) { delivered.idsOn(it) }
        } else null
        if (next == null) {
            prefs.edit().remove(TICKET).apply()
            return
        }
        val ticket = Ticket(UUID.randomUUID().toString(), next.date.toEpochDays(), next.instant.toEpochMilliseconds(), zone.id)
        // Persist the ticket before registering PendingIntents so a restarted process can validate them.
        if (!prefs.edit().putString(TICKET, ticket.encode()).commit()) return
        val exact = exactAllowed()
        val backup = pending(BACKUP_REMINDER, ticket.token, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ticket.millis + if (exact) 60_000L else 0L, backup)
        if (exact) {
            val operation = pending(EXACT_REMINDER, ticket.token, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
            try {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ticket.millis, operation)
            } catch (_: SecurityException) {
                // Access can be revoked between the check and scheduling. Keep the inexact backup.
            }
        }
    }

    private suspend fun deliver(intent: Intent) = mutex.withLock {
        val ticket = readTicket() ?: return@withLock
        if (ticket.token != intent.getStringExtra(TICKET)) return@withLock
        val now = Clock.System.now().toEpochMilliseconds()
        val arrival = SystemClock.elapsedRealtime()
        val zone = TimeZone.currentSystemDefault()
        val delivered = prefs.getStringSet(DELIVERED, emptySet()).orEmpty()
        val settings = settings()
        val due = if (settings.enabled && ticket.zone == zone.id && now >= ticket.millis) {
            val from = Instant.fromEpochMilliseconds(reminderWindowStart(ticket.millis, now))
            val through = Instant.fromEpochMilliseconds(now)
            val startDay = from.toLocalDateTime(zone).date.toEpochDays()
            val endDay = through.toLocalDateTime(zone).date.toEpochDays()
            // Look back one local date as a skipped date can resolve into the following day.
            ((startDay - 1)..endDay).flatMap { day ->
                val date = LocalDate.fromEpochDays(day)
                val weekday = 1 shl date.dayOfWeek.ordinal
                dueReminders(date, dao.observePillsForDay(day, weekday).first(), zone, delivered.idsOn(date), from, through)
            }
        } else emptyList()
        val today = Instant.fromEpochMilliseconds(now).toLocalDateTime(zone).date.toEpochDays()
        val updated = delivered.filterTo(mutableSetOf()) {
            val day = it.substringBefore(':').toLongOrNull()
            day != null && day in today - 14..today + 14
        }
        updated.addAll(due.map { "${it.slot.date.toEpochDays()}:${it.pillId}" })
        val consumed = prefs.edit().remove(TICKET).putStringSet(DELIVERED, updated).commit()
        val currentSettings = settings()
        if (consumed && due.isNotEmpty() && currentSettings.enabled && alerts.canNotify()) {
            val exactCount = due.count { it.slot.instant.toEpochMilliseconds() == ticket.millis }
            val unavailable = when {
                !currentSettings.alarmMode -> null
                intent.action != EXACT_REMINDER || !exactAllowed() -> "Exact alarm unavailable"
                exactCount == 0 || !exactReminderCanRing(ticket.millis, now) -> "Alarm delivery was delayed"
                else -> alerts.alarmUnavailable()
            }
            if (currentSettings.alarmMode && unavailable == null) {
                if (due.size > exactCount) alerts.postReminder(due.size - exactCount)
                val alarm = ReminderAlarmService.intent(context, exactCount, arrival + REMINDER_ALARM_CAP_MILLIS)
                try {
                    if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(alarm)
                    else context.startService(alarm)
                } catch (_: IllegalStateException) {
                    alerts.postReminder(due.size, "Android could not start the alarm")
                } catch (_: SecurityException) {
                    alerts.postReminder(due.size, "Android could not start the alarm")
                }
            } else {
                alerts.postReminder(due.size, unavailable)
            }
        }
        schedule(dao.observeSchedules().first(), reset = true)
    }

    private fun cancelAlarms() {
        for (action in listOf(EXACT_REMINDER, BACKUP_REMINDER)) {
            pending(action, null, PendingIntent.FLAG_NO_CREATE)?.let {
                alarms.cancel(it)
                it.cancel()
            }
        }
    }

    private fun pending(action: String, token: String?, flags: Int): PendingIntent? =
        PendingIntent.getBroadcast(
            context, 0, Intent(context, ReminderReceiver::class.java).setAction(action).putExtra(TICKET, token),
            flags or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun readTicket(): Ticket? {
        val parts = prefs.getString(TICKET, null)?.split('|') ?: return null
        if (parts.size != 4) return null
        return Ticket(parts[0], parts[1].toLongOrNull() ?: return null, parts[2].toLongOrNull() ?: return null, parts[3])
    }

    private data class Ticket(val token: String, val day: Long, val millis: Long, val zone: String) {
        fun encode() = "$token|$day|$millis|$zone"
    }

    private fun Set<String>.idsOn(date: LocalDate): Set<Long> {
        val prefix = "${date.toEpochDays()}:"
        return asSequence().filter { it.startsWith(prefix) }
            .mapNotNull { it.substringAfter(':').toLongOrNull() }.toSet()
    }
}

internal class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val controller = (context.applicationContext as PillTrackerApp).reminders
        if (intent.action == STOP_REMINDER) controller.stopAlarm()
        else controller.handleBroadcast(intent, goAsync())
    }
}
