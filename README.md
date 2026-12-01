# MicroMind: 10-second brain challenges

Android app (Kotlin, Jetpack Compose), moving to Kotlin Multiplatform for iOS. Every time you open it, you get one 10-second micro-challenge:
a memory test, reaction game or tiny puzzle. Built as a game for teens and adults (13+): XP, ranks, hot-run combos, streaks. Scores, streaks and levels are stored on the device in a TinyDB-style key/value store.

## Modules
The project is moving to Kotlin Multiplatform + Compose Multiplatform (Android + iOS 15+), one phase at a time.

- `core/`: game logic in Kotlin Multiplatform common code (JVM + iOS targets). No platform APIs. Tests in `commonTest`.
- `composeApp/`: shared Compose Multiplatform UI (Android library, iOS static framework `ComposeApp`, desktop JVM). Currently a launcher shell.
- `androidApp/`: Android launcher for `composeApp` (`com.microchallenge.app.kmp` until it replaces `app/`).
- `iosApp/`: Xcode project (SwiftUI) that hosts `composeApp` through `MainViewController()`.
- `app/`: the current Android app (Jetpack Compose). Still the shipping app until its UI moves into `composeApp`.

Toolchain: Kotlin 2.4.21, Compose Multiplatform 1.12.2, AGP 9.5.3, Gradle 9.6.1, JDK 17+. iOS needs Xcode 16 or newer.

## Build
Open the folder in Android Studio (with the Kotlin Multiplatform plugin) and let it sync.

```bash
# Core logic tests (JVM)
./gradlew :core:jvmTest

# Current Android app
./gradlew :app:assembleDebug

# KMP shell: Android APK, desktop window, iOS framework
./gradlew :androidApp:assembleDebug
./gradlew :composeApp:run
./gradlew :composeApp:compileKotlinIosSimulatorArm64

# On a Mac: core tests on the iOS simulator too
./gradlew :core:allTests
```

iOS app: open `iosApp/iosApp.xcodeproj` in Xcode and run the `iosApp` scheme on a simulator.
The build phase "Compile Kotlin Framework" calls `./gradlew :composeApp:embedAndSignAppleFrameworkForXcode`.
For a device, set `TEAM_ID` in `iosApp/Configuration/Config.xcconfig`. Command line:
```bash
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug \
  -sdk iphonesimulator -destination 'generic/platform=iOS Simulator' build
```

## Docs
- `docs/ROADMAP.md`: phases and milestones.
- `docs/CHALLENGE_CONTRACT.md`: how to add a new game.
- `docs/CREDITS.md`: sources and licences behind the game mechanics and art.
- `docs/RESEARCH.md`: research notes (cognitive tasks, competitors, Android timing, App Inventor path).

## Disclaimer
MicroMind is a game. It is not a medical device and makes no claim to improve memory, intelligence or everyday abilities.
