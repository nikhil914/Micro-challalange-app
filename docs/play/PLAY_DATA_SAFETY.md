# Google Play Data safety form (draft answers)

Play Console > Monitor and improve > Policy and programs > App content > Data safety.

Checked against main on 4 December 2026. Re-check before each release if a dependency or permission changes.

## Evidence

- Permissions in the merged release manifest: `VIBRATE`, plus `POST_NOTIFICATIONS` and `RECEIVE_BOOT_COMPLETED` for the opt-in daily reminder (a local notification built on the device). No `INTERNET`, so the app cannot send data anywhere.
- No third-party SDKs: only Compose Multiplatform, androidx and kotlinx libraries, plus Google's Play In-App Review library. No analytics, ads, crash reporting or sign-in.
- Play In-App Review: the rating card is drawn and sent by the Play Store app, not by MicroMind. The app never receives the rating or review text, so it does not collect it. The review is public on Play under the player's Google account, as with any review written in the Play Store.
- Storage: SharedPreferences file `tinydb` (scores, streaks, XP, settings), on the device only.
- Sharing results uses the Android share sheet. Google treats data that the user sends to another app of their choice, through the system share sheet, as not collected by the app.
- Android backup of `tinydb.xml` is handled by Google under the user's account. Google treats OS backup as not collected by the developer.

## Answers

| Question | Answer |
|---|---|
| Does your app collect or share any of the required user data types? | **No** |
| Is all of the user data collected by your app encrypted in transit? | Not shown (no data collected) |
| Do you provide a way for users to request that their data is deleted? | Not shown (no data collected). Users can still delete progress in Progress > Settings > Reset all progress. |

Resulting store label: **No data collected. No data shared with third parties.**

## Keep it true

Change these answers before release if you add any of the following: an analytics or crash SDK, ads, sign-in, cloud sync, leaderboards, or the `INTERNET` permission.
