# Aviscito documentation

| Page | Scope |
| --- | --- |
| [Architecture](architecture.md) | Shared code, storage, navigation, DI, and platform entry points |
| [Today](features/today.md) | Home tab and its pending medication list |
| [Medication schedules and dose logging](features/medication-schedules-and-dose-logging.md) | Create a schedule, take a dose, and undo a log |
| [History and calendar](features/history-calendar.md) | Browse logged doses by month and day |
| [Roadmap](roadmap.md) | Prioritized fixes and planned capabilities |

## Developer setup

- Run the [Gradle wrapper](../gradle/wrapper/gradle-wrapper.properties) from the repository root. It pins Gradle 9.1.0, and the [daemon configuration](../gradle/gradle-daemon-jvm.properties) requests Amazon Corretto 21.
- Configure the Android SDK (platform 36) using `ANDROID_HOME` or `sdk.dir` in a local `local.properties`. The [version catalog](../gradle/libs.versions.toml) sets the Android minimum SDK to 24 and compile/target SDK to 36.
- If `androidApp/keystore.properties` is absent, create an empty file there for local debug and JVM checks. The [Android build script](../androidApp/build.gradle.kts) reads it during configuration, even for these tasks. The file is [ignored](../.gitignore). Release signing requires a real keystore and matching properties.

```sh
touch androidApp/keystore.properties
./gradlew :androidApp:assembleDebug :shared:jvmTest
```

Android debug assembly and the JVM tests passed in an isolated checkout with an empty signing properties file. Runtime checks and iOS checks remain unverified. The tests currently cover example arithmetic. [JVM test](../shared/src/jvmTest/kotlin/com/example/aviscito/SharedLogicDesktopTest.kt) · [Common test](../shared/src/commonTest/kotlin/com/example/aviscito/SharedCommonTest.kt)

The [Desktop build script](../desktopApp/build.gradle.kts) defines the launcher for `./gradlew :desktopApp:run`. The [iOS Xcode project](../iosApp/iosApp.xcodeproj/project.pbxproj) uses `:shared:embedAndSignAppleFrameworkForXcode` on macOS with Xcode, targets iOS 18.2, and consumes the [shared ARM64 framework](../shared/build.gradle.kts) for device and simulator.
