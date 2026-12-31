# Android pill reminders

[Documentation index](README.md) · [Implementation plan](features/android-reminders-plan.md)

## Enable reminders for existing schedules

1. Open **Profile** and turn on the switch in **Reminders**. The switch applies to all your pill schedules. Aviscito uses their saved weekdays and local times, so you can keep your existing schedules as they are.
2. If you see **Allow notifications** on Android 13 or later, tap it and allow Aviscito to send notifications. If alerts are still off, open **Notification settings** and enable Aviscito notifications and the **Pill reminders** category.
3. Choose **Notification** (the default the first time) or **Alarm with vibration**. For the alarm, allow exact alarm access if prompted by the panel.

Upcoming reminders use the time configured in **Pills**. Aviscito checks whether a scheduled dose is already logged before sending its reminder and groups doses due at the same time.

## Choose a mode and stop an alarm

- **Notification** posts an **Aviscito reminder**. Its sound and vibration follow your Android notification settings.
- **Alarm with vibration** adds your device’s default alarm tone and vibration for up to two minutes. Open the alarm notification and tap **Stop** to end both early. Stopping the alarm or opening Aviscito leaves dose logging to you.

## Permissions and approximate delivery

- On Android 12 or later, if exact alarm access is off, use **Open exact alarm settings**, allow access for Aviscito, and return to the app. Without access, either mode falls back to an approximate notification that may arrive late. A delayed notification may group several pending doses. [Android alarm scheduling](https://developer.android.com/develop/background-work/services/alarms)
- If Aviscito notifications or the **Pill reminders** category are blocked, reminder alerts are suppressed. [Android notification permission](https://developer.android.com/develop/ui/compose/notifications/notification-permission)
- If Android blocks alarm playback, the **Pill reminder alarms** category is off, or the device can’t play the chosen alarm tone and vibration, Aviscito can fall back to a regular notification. Alarm volume and interruption settings apply.

## Availability and verification

The reminders controls are Android-only. Desktop and iOS still support schedules and dose logging.

The Android debug build and 16 JVM tests passed. On a Pixel 9 Pro emulator, a background notification grouped two pending doses and skipped a third that was already logged. Tapping it opened Aviscito. **Stop** ended the foreground alarm and released audio and vibration. A separate alarm ended automatically after about two minutes. Denied notification permission suppressed alerts, and denied exact alarm access produced a standard notification. A time-zone change preserved the next reminder's local time.

Reboot recovery, secure lock-screen rendering, and physical sound and vibration remain unverified.

[Profile integration](../androidApp/src/main/kotlin/com/example/aviscito/MainActivity.kt) · [Reminders controls](../androidApp/src/main/kotlin/com/example/aviscito/reminders/RemindersPanel.kt) · [Scheduling and fallback](../androidApp/src/main/kotlin/com/example/aviscito/reminders/ReminderController.kt) · [Notifications](../androidApp/src/main/kotlin/com/example/aviscito/reminders/ReminderNotifications.kt) · [Alarm playback](../androidApp/src/main/kotlin/com/example/aviscito/reminders/ReminderAlarmService.kt)
