# Architecture

[Documentation index](README.md)

Aviscito uses a hybrid layout in [`shared/src/commonMain`](../shared/src/commonMain/kotlin/com/example/aviscito). Feature folders own Compose UI and screen state. Shared packages own persistence, navigation, and dependency injection.

| Area | Responsibility |
| --- | --- |
| [`features/home`](../shared/src/commonMain/kotlin/com/example/aviscito/features/home) | Today UI and pending medication state |
| [`features/pilltracker`](../shared/src/commonMain/kotlin/com/example/aviscito/features/pilltracker) | Schedule form, list, and Take/Undo events |
| [`features/history`](../shared/src/commonMain/kotlin/com/example/aviscito/features/history) | Calendar UI and month/day state |
| [`features/profile`](../shared/src/commonMain/kotlin/com/example/aviscito/features/profile/ProfileScreen.kt) | Placeholder tab displaying “Profile — Coming Soon” |
| [`data`](../shared/src/commonMain/kotlin/com/example/aviscito/data) | Room entities, DAO, repository, date/time helpers, and database builder contract |
| [`navigation`](../shared/src/commonMain/kotlin/com/example/aviscito/navigation) | Navigation 3 destinations and bottom-tab back stacks |
| [`di/AppModule.kt`](../shared/src/commonMain/kotlin/com/example/aviscito/di/AppModule.kt) | Koin singletons for the database, DAO, repository, and feature ViewModels |

[App.kt](../shared/src/commonMain/kotlin/com/example/aviscito/App.kt) starts Koin and mounts the themed [AppShell](../shared/src/commonMain/kotlin/com/example/aviscito/navigation/AppShell.kt). The shell shows Home, Pills, History, and Profile. [NavigationRoot](../shared/src/commonMain/kotlin/com/example/aviscito/navigation/NavigationRoot.kt) starts on Home and also lets Home push the pill list onto its own stack.

Feature screens collect ViewModel state. ViewModels call [PillRepository](../shared/src/commonMain/kotlin/com/example/aviscito/data/PillRepository.kt), and [PillDao](../shared/src/commonMain/kotlin/com/example/aviscito/data/PillDao.kt) exposes reactive Room queries. [AppDatabase](../shared/src/commonMain/kotlin/com/example/aviscito/data/AppDatabase.kt) stores schedules and history locally at schema version 4, with schema export disabled. All three builders enable destructive migration fallback, so a missing migration can recreate the database and erase schedule and history data.

## Platform entry points

| Platform | Startup | Storage |
| --- | --- | --- |
| Android | [PillTrackerApp](../androidApp/src/main/kotlin/com/example/aviscito/PillTrackerApp.kt) supplies context and [MainActivity](../androidApp/src/main/kotlin/com/example/aviscito/MainActivity.kt) renders `App()`. | [Android builder](../shared/src/androidMain/kotlin/com/example/aviscito/data/DatabaseBuilder.android.kt) opens app-local `pills.db`. |
| Desktop | [main.kt](../desktopApp/src/main/kotlin/com/example/aviscito/main.kt) opens a Compose window. | [JVM builder](../shared/src/jvmMain/kotlin/com/example/aviscito/data/DatabaseBuilder.jvm.kt) opens `~/.aviscito/pills.db`. |
| iOS | [iOSApp.swift](../iosApp/iosApp/iOSApp.swift) mounts [ContentView.swift](../iosApp/iosApp/ContentView.swift), which hosts the shared [MainViewController](../shared/src/iosMain/kotlin/com/example/aviscito/MainViewController.kt). | [iOS builder](../shared/src/iosMain/kotlin/com/example/aviscito/data/DatabaseBuilder.ios.kt) passes `pills.db` to Room. |
