package com.example.aviscito.reminders

import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.util.Log
import com.example.aviscito.PillTrackerApp
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

internal class ReminderAlarmService : Service() {
    private val controller get() = (application as PillTrackerApp).reminders
    private val handler = Handler(Looper.getMainLooper())
    private val audio by lazy { getSystemService(AudioManager::class.java) }
    private val vibrator by lazy { reminderVibrator(this) }
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    private val focusListener = AudioManager.OnAudioFocusChangeListener {
        if (it < 0) handler.post {
            synchronized(this) {
                if (hasFocus) {
                    releasePlayback()
                    stopSelf()
                }
            }
        }
    }
    private var focusRequest: AudioFocusRequest? = null
    private var hasFocus = false
    private var receiverRegistered = false
    private var vibrating = false
    private var player: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val watchdog = ScheduledThreadPoolExecutor(1).apply { removeOnCancelPolicy = true }
    private var timeout: ScheduledFuture<*>? = null
    private var playbackGeneration = 0

    private val interruptionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (!controller.alerts.interruptionsAllowAlarm()) stopSelf()
        }
    }

    override fun onCreate() {
        super.onCreate()
        val filter = IntentFilter(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(interruptionReceiver, filter, RECEIVER_NOT_EXPORTED)
        else registerReceiver(interruptionReceiver, filter)
        receiverRegistered = true
    }

    override fun onBind(intent: Intent?): IBinder? = null

    @Synchronized
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        releasePlayback()
        val count = intent?.getIntExtra(COUNT, 0) ?: 0
        val elapsed = SystemClock.elapsedRealtime()
        val remaining = remainingAlarmMillis(intent?.getLongExtra(DEADLINE, 0L) ?: 0L, elapsed)
        val deadline = elapsed + remaining
        try {
            val notification = controller.alerts.alarmNotification(count)
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(ALARM_NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(ALARM_NOTIFICATION_ID, notification)
            }
            val settings = controller.settings()
            if (count <= 0 || !settings.enabled || !controller.alerts.canNotify()) {
                stopSelf()
                return START_NOT_STICKY
            }
            val unavailable = when {
                !settings.alarmMode -> null
                !controller.exactAllowed() -> "Exact alarm unavailable"
                remaining == 0L -> "Alarm delivery was delayed"
                else -> controller.alerts.alarmUnavailable()
            }
            if (unavailable != null || !settings.alarmMode) {
                controller.alerts.postReminder(count, unavailable)
                stopSelf()
                return START_NOT_STICKY
            }
            val generation = playbackGeneration
            timeout = watchdog.schedule({
                synchronized(this) {
                    if (generation == playbackGeneration) {
                        releasePlayback()
                        stopSelf()
                    }
                }
            }, remainingAlarmMillis(deadline, SystemClock.elapsedRealtime()), TimeUnit.MILLISECONDS)
            wakeLock = getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Aviscito:ReminderAlarm").apply {
                    setReferenceCounted(false)
                    acquire(remaining + 1_000L)
                }
            if (requestFocus()) prepareTone(count, deadline)
            else fallback(count)
        } catch (error: Exception) {
            Log.w("PillReminders", "Alarm playback could not start", error)
            fallback(count)
        }
        return START_NOT_STICKY
    }

    private fun prepareTone(count: Int, deadline: Long) {
        val uri = RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM)
        if (uri == null) {
            fallback(count)
            return
        }
        val media = MediaPlayer()
        player = media
        media.setAudioAttributes(attributes)
        media.setDataSource(this, uri)
        media.isLooping = true
        media.setOnPreparedListener { prepared ->
            synchronized(this) {
                if (prepared !== player) return@setOnPreparedListener
                startPreparedTone(prepared, count, deadline)
            }
        }
        media.setOnErrorListener { failed, _, _ ->
            synchronized(this) { if (failed === player) fallback(count) }
            true
        }
        media.prepareAsync()
    }

    private fun startPreparedTone(media: MediaPlayer, count: Int, deadline: Long) {
        val remaining = remainingAlarmMillis(deadline, SystemClock.elapsedRealtime())
        if (remaining == 0L || !controller.alerts.interruptionsAllowAlarm()) {
            fallback(count)
            return
        }
        try {
            media.start()
            startVibration(remaining)
        } catch (error: RuntimeException) {
            Log.w("PillReminders", "Alarm playback failed", error)
            fallback(count)
        }
    }

    @Suppress("DEPRECATION")
    private fun startVibration(remaining: Long) {
        // A finite waveform ends independently of the service, even if the main thread stalls.
        val pattern = LongArray(((remaining + 499) / 500).toInt()) { index ->
            (remaining - index * 500L).coerceAtMost(500)
        }
        vibrating = true
        if (Build.VERSION.SDK_INT >= 33) {
            vibrator.vibrate(
                VibrationEffect.createWaveform(pattern, -1),
                VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM),
            )
        } else if (Build.VERSION.SDK_INT >= 26) {
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1), attributes)
        } else {
            vibrator.vibrate(pattern, -1, attributes)
        }
    }

    @Suppress("DEPRECATION")
    private fun requestFocus(): Boolean {
        val result = if (Build.VERSION.SDK_INT >= 26) {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attributes).setOnAudioFocusChangeListener(focusListener, handler).build()
            focusRequest = request
            audio.requestAudioFocus(request)
        } else {
            audio.requestAudioFocus(focusListener, AudioManager.STREAM_ALARM, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        }
        hasFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return hasFocus
    }

    private fun fallback(count: Int) {
        releasePlayback()
        if (controller.settings().enabled) controller.alerts.postReminder(count, "Alarm playback unavailable")
        stopSelf()
    }

    @Suppress("DEPRECATION")
    private fun releasePlayback() {
        playbackGeneration++
        timeout?.cancel(false)
        timeout = null
        player?.release()
        player = null
        if (vibrating) vibrator.cancel()
        vibrating = false
        if (hasFocus) {
            if (Build.VERSION.SDK_INT >= 26) focusRequest?.let(audio::abandonAudioFocusRequest)
            else audio.abandonAudioFocus(focusListener)
        }
        focusRequest = null
        hasFocus = false
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    @Synchronized
    override fun onDestroy() {
        releasePlayback()
        watchdog.shutdownNow()
        stopForeground(STOP_FOREGROUND_REMOVE)
        if (receiverRegistered) unregisterReceiver(interruptionReceiver)
        super.onDestroy()
    }

    companion object {
        private const val COUNT = "count"
        private const val DEADLINE = "elapsed_deadline"

        fun intent(context: Context, count: Int, deadline: Long) =
            Intent(context, ReminderAlarmService::class.java).putExtra(COUNT, count).putExtra(DEADLINE, deadline)
    }
}
