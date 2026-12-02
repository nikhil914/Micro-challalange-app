# iOS: first build, test checklist, App Store

The iOS app shares all game and UI code with Android (`composeApp`). Only the files below are iOS-specific, and none of them has been compiled yet, because the project was migrated without a Mac. Expect a few small fixes on the first build.

| File | What it does |
|---|---|
| `composeApp/src/iosMain/.../MainViewController.kt` | Compose entry point, Quick Action handler |
| `composeApp/src/iosMain/.../platform/IosPlatform.kt` | Monotonic clock (`clock_gettime`), services, `IosSystemChrome` |
| `composeApp/src/iosMain/.../platform/UserDefaultsStore.kt` | Scores and settings in `NSUserDefaults` |
| `composeApp/src/iosMain/.../platform/IosHaptics.kt` | UIKit feedback generators |
| `composeApp/src/iosMain/.../platform/IosSound.kt` | `AVAudioPlayer`, ambient audio session |
| `composeApp/src/iosMain/.../platform/IosShareSheet.kt` | `UIActivityViewController` |
| `iosApp/iosApp/AppDelegate.swift` | App entry, scene setup, Quick Actions |
| `iosApp/iosApp/GameHostViewController.swift` | Hosts Compose; hides the home indicator during play |

## 1. First build

Needs macOS with Xcode 16 or newer and JDK 17+.

```bash
# Shared code for the simulator (fastest first check)
./gradlew :composeApp:compileKotlinIosSimulatorArm64

# Core logic tests on the iOS simulator
./gradlew :core:allTests

# Whole app, command line
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug \
  -sdk iphonesimulator -destination 'generic/platform=iOS Simulator' build
```

Or open `iosApp/iosApp.xcodeproj`, pick an iPhone simulator and press Run. The "Compile Kotlin Framework" build phase runs `./gradlew :composeApp:embedAndSignAppleFrameworkForXcode`; the first run downloads Kotlin/Native and takes several minutes.

**User Script Sandboxing** is already off for the iosApp target, since the Gradle script needs the repository. If it can't find `java`, set `JAVA_HOME` in the scheme or install a JDK with Homebrew.

For a real iPhone, put your team id in `iosApp/Configuration/Config.xcconfig` (`TEAM_ID=...`). The bundle id is `com.microchallenge.app`.

## 2. Test checklist (real iPhone)

Simulator first, then at least one real device, ideally one with ProMotion (120 Hz).

**Launch and layout**
- [ ] Dark launch screen, no white flash, app icon shows the timer ring and bolt.
- [ ] Nothing sits under the notch, Dynamic Island or home indicator; the bottom bar clears the home indicator.
- [ ] Portrait only; rotating the phone does nothing.

**Games**
- [ ] Play 5 or more different games from the Games tab, including a swipe game (Arrow Swipe, Neon Dash, Slide Shift) and a fast tap game (Reaction Tap, Go/No-Go).
- [ ] The 10-second timer matches a stopwatch on a 120 Hz phone and a 60 Hz one.
- [ ] During a game the home indicator hides; a swipe up from the bottom edge first shows the indicator and only a second swipe leaves the app.
- [ ] Swiping from the left edge during a game does not leave the game.

**Back navigation**
- [ ] Every screen except Home and the game has a visible back button that works.
- [ ] Swiping from the left edge on Intro, Result, Games, Progress and Settings goes back.

**Feedback**
- [ ] Vibration on taps, right/wrong answers and results; turning "Vibration feedback" off in Settings stops it.
- [ ] With "Sound effects" on: sounds on the 3-2-1 countdown, answers and results. The ring/silent switch mutes them. Music from another app keeps playing underneath.
- [ ] Take a call or trigger Siri mid-session, come back: sounds still play.

**Lifecycle and data**
- [ ] Mid-game, go to the Home Screen for 5 s and come back: the timer did not run while away.
- [ ] Away for more than 30 s: the app reopens on the Play tab (or a new challenge if "Start a challenge on open" is on).
- [ ] Scores, streak and settings survive force-quitting the app.

**System hooks**
- [ ] Long-press the app icon: "Daily challenge" opens today's daily, "My stats" opens Progress, both from a cold start and while running.
- [ ] Share from the Result screen opens the iOS share sheet.

## 3. App Store submission

1. Bump `MARKETING_VERSION` (and `CURRENT_PROJECT_VERSION` for every upload) in `iosApp/Configuration/Config.xcconfig`.
2. In App Store Connect create the app with bundle id `com.microchallenge.app`.
3. Xcode: select "Any iOS Device", **Product > Archive**, then **Distribute App > App Store Connect**.
4. App Privacy: **Data Not Collected**. The app has no account, ads, analytics or network calls. `iosApp/iosApp/PrivacyInfo.xcprivacy` declares the required-reason APIs (UserDefaults, system boot time, file timestamps).
5. Export compliance is answered in `Info.plist` (`ITSAppUsesNonExemptEncryption = NO`).
6. Age rating: no objectionable content; 4+ is accurate (the game targets 13+ by design, not by content).
7. Screenshots: 6.9" iPhone (1320 x 2868) is required; capture from the iPhone 16 Pro Max simulator with **File > Save Screen**.
8. App icon: `Assets.xcassets/AppIcon` (1024 px, no transparency). Source: `docs/brand/icon.svg`.
