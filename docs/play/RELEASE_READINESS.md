# MicroMind: Google Play release readiness (Phase 1 audit)

Audited: main at `dbc7a3b` (PR #24 merged), 4 December 2026. Read only: no code changed.
Policy pages re-checked 4 December 2026: Target API level requirements, Support 16 KB page sizes, App testing requirements for new personal developer accounts. No change from the 2 December research.

## Verdict

**Not ready yet, but close.** The build, signing, SDK levels, permissions and 16 KB packaging already pass. Five things block a Play submission:

1. The launcher label is **"MicroMind KMP"** (`androidApp/src/main/res/values/strings.xml:2`).
2. **No privacy policy** exists, and Settings has no link to one.
3. **Large screens:** the portrait lock (`AndroidManifest.xml:19`) is ignored on API 36 screens of 600dp or wider. The UI has no landscape or wide layouts, and no game state uses `rememberSaveable`, so rotating or resizing a tablet mid-game restarts the game.
4. **Store and Console material is missing:** listing text, screenshots, feature graphic, Data safety and Console answers.
5. **Owner steps in Play Console**, with the closed test as the long pole: 12 testers for 14 days in a row, then about 7 days of review.

Note: PR #25 (iOS compile fixes) is still **open**, not merged. It does not affect Android.

## Audit table

| Area | Requirement | Current state (evidence) | Status | Fix |
|---|---|---|---|---|
| A. SDK | targetSdk 36 or newer | targetSdk 36, compileSdk 37, minSdk 26 (`gradle/libs.versions.toml`) | PASS | None. minSdk 26 reaches about 97% of devices. |
| A. Edge-to-edge | Draw behind system bars and apply insets | `enableEdgeToEdge()` in `MainActivity.kt` | PASS | Spot-check insets in the pre-launch report. |
| A. Predictive back | On by default from API 36 | `enableOnBackInvokedCallback="true"` (`AndroidManifest.xml:13`), BackHandler in shared UI | PASS | None |
| A. Large screens | API 36 ignores orientation locks at 600dp or wider | Portrait lock at `AndroidManifest.xml:19`. No width-aware layouts in `ui/`. 0 uses of `rememberSaveable`, so game state lives in `remember` and is lost on recreation. | **FIX** | Remove the lock, add a max-width centred layout for the shell and games, and keep game state across recreation. Test on a tablet and in split-screen. |
| A. 16 KB pages | Needed for API 35+ targets | One native library comes with Compose: `libandroidx.graphics.path.so`. In the v0.5.0 APK its ELF LOAD alignment is 0x4000, and it is stored uncompressed at 16 KB-aligned offsets. | PASS (re-verify) | Re-check the first Play AAB with APK Analyzer. The sandbox proxy blocks CI artifact downloads. |
| A. App Bundle and signing | AAB, Play App Signing, separate upload key | `release.yml` builds an AAB. The keystore comes from secrets, `*.jks` is git-ignored, and a tag build fails without the secret. | PASS / OWNER ACTION | Enrol in Play App Signing and use the current key as the upload key. Back up the keystore and passwords outside GitHub. |
| A. R8 | Minify and shrink on | `isMinifyEnabled` and `isShrinkResources` true (`androidApp/build.gradle.kts:37-38`). No reflection or serialization, so no keep rules are needed. | PASS | None |
| A. mapping.txt | Archive it for every release | `release.yml` uploads only the APK and AAB | **FIX** | Add `mapping.txt` to `dist/` and the GitHub release. |
| A. Versioning | versionCode always goes up; CI is the source | versionCode = run number (about 24 now). The fallback versionName is "0.7.0" (`build.gradle.kts:17`), and CI always passes a value. | PASS | Leave as is. If release.yml is ever renamed or recreated, add an offset. |
| A. Release CI trigger | Build on purpose | `release.yml` also runs on every push to main (`release.yml:4-5`). That uses Actions storage, which is tight. | Recommend | Limit it to tags and workflow_dispatch. |
| A. Debug leftovers | No logging, StrictMode or cleartext | No `Log.`, `println`, StrictMode, URLs or cleartext settings in `core/`, `composeApp/` or `androidApp/` | PASS | None |
| A. Exported components | Explicit `exported` | Only MainActivity is exported, explicitly (`AndroidManifest.xml:17`). Shortcuts target it. | PASS | None |
| A. Backups | dataExtractionRules plus fullBackupContent | `allowBackup="true"` with neither (`AndroidManifest.xml:8`) | **FIX** | Add rules that back up `tinydb` on purpose. The data is non-sensitive progress. |
| B. Permissions | Justify each one; no AD_ID or INTERNET unless needed | Only `VIBRATE` (normal). The v0.5.0 merged manifest also shows the profileinstaller receiver's `DUMP` guard and the androidx dynamic-receiver permission. There is no INTERNET and no AD_ID. | PASS (re-verify) | Re-check the merged manifest of the first Play build. |
| C. Privacy policy | Public URL, linked in Console and in the app | None | **FIX** | Draft `docs/PRIVACY_POLICY.md`, host it on GitHub Pages (the repo is public, so this is free), and link it from Settings. |
| C. Data safety | Answers match the code and SDKs | No network, no SDKs, prefs only (`SharedPrefsStore.kt`). Sharing goes through the system share sheet, started by the user. | FIX (doc) | Draft `docs/PLAY_DATA_SAFETY.md`: "No data collected or shared". |
| C. Deletion | Users can delete their data | "Reset all progress" with a confirmation step (`SettingsScreen.kt:70`) | PASS | Mention it in the policy. |
| D. Audience | 13+, not Families | Matches `docs/ROADMAP.md:6-9`. The art is adult-styled. | OWNER ACTION | Console: age groups 13-15, 16-17, 18+. Do not opt into Families. |
| D. Content rating | IARC questionnaire | Not done | OWNER ACTION | Expect Everyone or Teen. |
| D. Health claims | No improvement claims | In-app disclaimer (`StatsScreen.kt:119`), README:50. The code makes no claims. | PASS | Keep the listing copy free of claims. |
| E. Monetisation | Billing and ads rules | None | N/A | Console: "No ads". |
| F. Stability | Vitals, ANR risks | Prefs use `apply()`. Services are created lazily in Application. Nothing heavy runs at startup. | PASS (needs device data) | Run the pre-launch report and watch vitals during the closed test. |
| F. Baseline Profile | Recommended | None. profileinstaller is present through androidx. | Recommend | Add one later. It is not a blocker. |
| F. Lint in CI | Release lint | CI does not run lint | **FIX** | Add `:androidApp:lintRelease` to CI. |
| G. Accessibility | TalkBack, targets, timers | 135 `contentDescription` and semantics uses, in 42 of 43 game screens. The timer bar announces the seconds left. Every game lasts 10 seconds and there is no relaxed mode. | Recommend | Add a "relaxed timer" setting and run Accessibility Scanner on a device. |
| G. Icon and splash | Adaptive icon with monochrome; splash | Adaptive icon with a monochrome layer (PR #24). Splash background is set (`values-v31/themes.xml`). | PASS | None |
| I. Play icon | 512x512, 32-bit PNG, 1 MB or less | `docs/brand/play-icon-512.png` is 512x512 and 177 KB, but it is **24-bit RGB** | **FIX** | Re-save it as 32-bit RGBA. |
| I. Listing | Title, descriptions, screenshots, feature graphic | None yet | FIX (doc) / OWNER ACTION | Draft `docs/PLAY_LISTING.md`. Screenshots need a device. |
| I. Console answers | All declarations | None yet | FIX (doc) | Draft `docs/PLAY_CONSOLE_ANSWERS.md`. |
| J. Rollout | Internal, closed, staged production | No `docs/RELEASING.md` | FIX (doc) | Write a rollout plan with a halt rule, a tester plan and a feedback form. |
| J. Closed test | 12 testers for 14 days (personal accounts made after 13 Nov 2023) | Not started | OWNER ACTION | Start recruiting testers now. This is the longest step. |

## Merged release manifest (from the v0.5.0 APK; re-check on the first androidApp AAB)

- `android.permission.VIBRATE`: haptic feedback.
- `com.microchallenge.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`: signature permission that androidx.core adds.
- `android.permission.DUMP`: guards the androidx.profileinstaller receiver. It is not requested by the app.

## Dependencies (release)

All are JetBrains Compose Multiplatform, androidx (activity-compose 1.10.1 and its transitive dependencies) or kotlinx (coroutines, datetime). There are no analytics, ads, crash-reporting or network SDKs, so the Play SDK Index has nothing to flag.

## Network endpoints

None. The app has no INTERNET permission and no URLs in its code.

## Data the app reads, stores or sends

- Stored on the device in SharedPreferences `tinydb`: scores, bests, streaks, XP and levels, and settings (haptics, sound, reduce motion, auto-start).
- Sent: nothing. The share sheet hands result text to an app the user picks.

## Owner actions, in order

1. Confirm the account type and creation date (Play Console > Settings > Developer account), and check developer verification status.
2. Recruit 12 or more testers now (Google Group or email list).
3. Create the app in Play Console (All apps > Create app). Choose free, game, and no ads.
4. Upload the first AAB to **Internal testing** and accept Play App Signing (Test and release > App integrity).
5. App content: privacy policy URL, Ads (no), App access (all functionality available), Content rating (IARC), Target audience (13-15, 16-17, 18+), Data safety, Health apps (not a health app), Government (no), Financial features (none), Advertising ID (not used), EU trader status.
6. Store listing: title, descriptions, icon, feature graphic and screenshots.
7. Start the **Closed test** and keep 12 or more testers opted in for 14 days in a row. Then apply for production access (Dashboard).
8. Production: staged rollout 5% → 20% → 50% → 100%. Halt if the crash rate goes above 1%.

## Phase 2 pull requests

- #26: app name, backup rules, release lint and mapping.txt in CI, release workflow triggers, 32-bit Play icon.
- #27: privacy policy page and Settings link.
- #28: tablets and foldables (phone-width column, no restart on rotation).
- This PR: Play listing, Data safety, Console answers and release guide in `docs/play/`.

Original plan:

1. `app_name` "MicroMind", backup rules, mapping.txt and lint in CI, release.yml trigger limited to tags and workflow_dispatch, 32-bit Play icon.
2. Privacy policy page (GitHub Pages) plus a Settings link.
3. Large-screen support: drop the portrait lock, add width-capped and landscape layouts, keep game state across recreation.
4. Docs: PLAY_LISTING.md, PLAY_DATA_SAFETY.md, PLAY_CONSOLE_ANSWERS.md, RELEASING.md.
5. Optional: relaxed-timer setting and a Baseline Profile.

## Sources (checked 4 December 2026)

- https://developer.android.com/google/play/requirements/target-sdk
- https://support.google.com/googleplay/android-developer/answer/11926878
- https://developer.android.com/guide/practices/page-sizes
- https://support.google.com/googleplay/android-developer/answer/14151465
