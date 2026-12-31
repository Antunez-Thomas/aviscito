# Android pill reminders plan

[User guide and verification status](../android-reminders.md) · [Documentation index](../README.md)

This page records the design and acceptance checks. See the user guide for the current implementation status.

## User experience

- Add an Android **Reminders** panel in the app. Existing and new pill schedules use the same scheduled weekdays and local time. Users enable reminders and choose **Notification** or **Alarm with vibration**. Notification is the default mode when enabling reminders.
- Both modes post an Aviscito notification. Alarm mode adds the device's standard alarm tone and a repeating vibration for up to two minutes. **Stop** cancels both immediately. Stopping or opening a reminder leaves dose logging to the user.
- Explain notification permissions in context. When exact alarm access is unavailable, standard reminders can arrive late. Alarm mode needs exact alarm access for its background alarm behavior. Keep the notification fallback explicit. Hide medication details on secure lock screens.

## Implementation

- Keep scheduling, permission prompts, notifications, and alarm playback Android-specific. Share only the UI hooks or date calculation needed by that implementation. Keep the existing dose history and weekly schedule semantics.
- Schedule one-shot Android alarms by local occurrence. Validate the current schedule and taken state at delivery, suppress duplicate or stale deliveries, and queue the next reminder. Restore future alarms after reboot, app update, date, time-zone and exact-access changes. Handle scheduled occurrences that share a time. Reconcile settings and new schedules without a background polling loop.
- Give alarm playback a lifecycle that supports a visible Stop action, a hard two-minute cap, and cleanup when disabled, stopped, or replaced. Respect Android notification, alarm volume, and interruption settings.

## Implementation notes from source review

- Android exposes the switch in **Profile → Reminders**. Enabling it uses existing and new schedules, with no per-pill reminder setting.
- Android schedules an approximate backup alongside an exact delivery when exact alarm access is available. Backup delivery can post a notification without starting sound and vibration. Aviscito suppresses reminder alerts when app notifications or the standard reminder category are blocked.
- Notification copy keeps medication names out of reminders, and the private lock-screen version exposes only the generic title. Device behavior is tracked in the acceptance checks below.

## Acceptance checks

- A schedule that already exists delivers a notification with the app in the background. A logged dose is skipped without affecting later occurrences.
- Alarm mode delivers a separate, opt-in alert, stops on demand, and stops automatically by two minutes. Neither action marks a dose taken.
- Verify denied notification permission, denied exact access, simultaneous occurrences, date rollovers, DST, and rescheduling after boot or time-zone changes. Run the Android debug build and focused tests. Verify notification delivery and Stop on an Android emulator. Record hardware-only or otherwise unverified behavior explicitly.

## References

- [MedTimer](https://github.com/Futsch1/medTimer) for separate medication notifications and optional alarm-style reminders.
- [Fossify Clock](https://github.com/FossifyOrg/Clock) for the Android alarm interaction pattern.
- [Android alarm scheduling](https://developer.android.com/develop/background-work/services/alarms), [notification permission](https://developer.android.com/develop/ui/compose/notifications/notification-permission), and [foreground service types](https://developer.android.com/develop/background-work/services/fgs/service-types) for platform behavior.
