# MicroMind: 10-second brain challenges

Android and iOS app (Kotlin Multiplatform, Compose Multiplatform). Every time you open it, you get one 10-second micro-challenge:
a memory test, reaction game or tiny puzzle. Built as a game for teens and adults (13+): XP, ranks, hot-run combos, streaks. Scores, streaks and levels are stored on the device in a TinyDB-style key/value store.

## Modules
Kotlin Multiplatform + Compose Multiplatform: one codebase for Android 8.0+ and iOS 15+, plus a desktop window for quick UI checks.

- `core/`: game logic in Kotlin Multiplatform common code (JVM + iOS targets). No platform APIs. Tests in `commonTest`.
- `composeApp/`: the whole UI in common code: every game screen, the shell (Play, Games, Progress, Settings), design system, fonts and sounds (`composeResources/`). Platform bridges (storage, clock, haptics, sound, share) live in `androidMain`, `iosMain` and `desktopMain`.
- `androidApp/`: Android app (`com.microchallenge.app`), a thin `MainActivity` that hosts `App()`.
- `iosApp/`: Xcode project (UIKit app delegate and `GameHostViewController`) that hosts `composeApp` through `MainViewController()`. See `docs/IOS_RELEASE.md` for the first Mac build, the test checklist and App Store steps.

Toolchain: Kotlin 2.5.0, Compose Multiplatform 1.13.0, AGP 9.5.3, Gradle 9.9.4, compileSdk 37.1, targetSdk 37, JDK 17+. iOS needs Xcode 16 or newer.

## Build
Open the folder in Android Studio (with the Kotlin Multiplatform plugin) and let it sync.

```bash
# Core logic tests (JVM)
./gradlew :core:jvmTest

# Android APK, shared UI tests, desktop window, iOS framework
./gradlew :androidApp:assembleDebug
./gradlew :composeApp:desktopTest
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
- `docs/IOS_RELEASE.md`: first iOS build on a Mac, device test checklist, App Store submission.
- `docs/play/`: Google Play release: readiness audit, store listing, Data safety, Console answers, release and rollout guide.
- `docs/brand/`: app icon artwork (`icon-1024.png`) and the 512 px Play Store icon.
- `docs/RESEARCH.md`: research notes (cognitive tasks, competitors, Android timing, App Inventor path).

## Disclaimer
MicroMind is a game. It is not a medical device and makes no claim to improve memory, intelligence or everyday abilities.
