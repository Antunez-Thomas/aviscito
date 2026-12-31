# Aviscito documentation

| Page | Scope |
| --- | --- |
| [Architecture](architecture.md) | Shared code, storage, navigation, DI, and platform entry points |
| [Android pill reminders](android-reminders.md) | Setup, notification and alarm modes, and Android permissions |
| [Today](features/today.md) | Home tab and its pending medication list |
| [Medication schedules and dose logging](features/medication-schedules-and-dose-logging.md) | Create a schedule, take a dose, and undo a log |
| [History and calendar](features/history-calendar.md) | Browse logged doses by month and day |
| [Late and unscheduled dose plan](features/late-and-unscheduled-dose-plan.md) | Proposed logging flow and acceptance checks |
| [Roadmap](roadmap.md) | Prioritized fixes and planned capabilities |

## Developer setup

- Run the [Gradle wrapper](../gradle/wrapper/gradle-wrapper.properties) from the repository root. It pins Gradle 9.1.0, and the [daemon configuration](../gradle/gradle-daemon-jvm.properties) requests Amazon Corretto 21.
- Configure the Android SDK (platform 36) using `ANDROID_HOME` or `sdk.dir` in a local `local.properties`. The [version catalog](../gradle/libs.versions.toml) sets the Android minimum SDK to 24 and compile/target SDK to 36.
- Release signing requires a keystore and matching properties in `androidApp/keystore.properties`. Debug and JVM checks run without that file. [Android build configuration](../androidApp/build.gradle.kts)

```sh
./gradlew :androidApp:assembleDebug :shared:jvmTest
```

The JVM tests cover recurring doses, undo, database upgrades, and calendar selection. [Dose logging tests](../shared/src/jvmTest/kotlin/com/example/aviscito/SharedLogicDesktopTest.kt) · [Calendar selection tests](../shared/src/jvmTest/kotlin/com/example/aviscito/HistorySelectionTest.kt)

The [Desktop build script](../desktopApp/build.gradle.kts) defines the launcher for `./gradlew :desktopApp:run`. The [iOS Xcode project](../iosApp/iosApp.xcodeproj/project.pbxproj) uses `:shared:embedAndSignAppleFrameworkForXcode` on macOS with Xcode, targets iOS 18.2, and consumes the [shared ARM64 framework](../shared/build.gradle.kts) for device and simulator.
