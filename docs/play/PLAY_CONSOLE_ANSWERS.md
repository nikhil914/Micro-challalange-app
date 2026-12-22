# Play Console declarations (draft answers)

Play Console > Monitor and improve > Policy and programs > App content. Answer each before the first release.

| Declaration | Answer | Notes |
|---|---|---|
| Privacy policy | https://nikhil914.github.io/Micro-challalange-app/privacy/ | Turn on GitHub Pages first (Settings > Pages > main, /docs). |
| App access | All functionality is available without special access | No login. |
| Ads | No, my app does not contain ads | |
| Content rating | Fill in the IARC questionnaire: category **Game**. No violence, no sexual content, no profanity, no controlled substances, no gambling, no user-generated content, no user-to-user communication, no sharing of location, no digital purchases. Share button sends text through the system share sheet only. | Expect Everyone / PEGI 3 or similar. |
| Target audience and content | Age groups **13-15, 16-17, 18+**. Not under 13. | The store listing does not appeal mainly to children. Do not join the Families programme. |
| News app | No | |
| COVID-19 contact tracing and status apps | No | |
| Data safety | No data collected or shared | See `PLAY_DATA_SAFETY.md`. |
| Government app | No | |
| Financial features | My app does not provide any financial features | |
| Health apps | My app does not have any health features | It is a game. No health or cognitive-improvement claims anywhere. |
| Advertising ID | No, my app does not use advertising ID | The merged manifest has no `AD_ID` permission. |
| Permissions declarations | None needed | `VIBRATE` and `RECEIVE_BOOT_COMPLETED` are normal permissions. `POST_NOTIFICATIONS` is a runtime permission asked only when the player turns on the daily reminder; it needs no Play declaration. No exact-alarm permission is used. |
| Foreground service, exact alarm, full-screen intent | Not used | |
| EU Digital Services Act (trader status) | Most likely **not a trader**: a free app with no ads, purchases or business activity. Read Google's guidance and decide. | Play Console > Settings > Developer account. |
| Developer verification and app registration | Check status in Play Console > Settings | Owner action. |
| App category and contact details | Game > Puzzle; public email redbrickdev914@gmail.com | See `PLAY_LISTING.md`. |

## Reviewer notes (App access > Instructions, optional)

```
No account or login is needed. Open the app and tap "Quick play" or "Play daily" to start a challenge. All 153 games are in the Games tab. Settings is on the Progress tab (gear icon). The app works fully offline and has no in-app purchases or ads.
```
