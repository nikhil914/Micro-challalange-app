# Challenge contract (read before adding a game)

Core (Kotlin Multiplatform, common code only, `core/src/commonMain/kotlin/com/microchallenge/core/`):
- `model/ChallengeType.kt`: enum of all games. Each game has a `Timing` tier that sets its round length: `QUICK` 10 s (speed and reflex), `THINK` 30 s (puzzle, memory, multi-step thinking), `LONG` 60 s, `EXTENDED` 90 s, or `UNTIMED` (no countdown, see below). New games pass the tier as the 4th constructor argument; older games fall back to the list in `timing`.
- `challenges/ChallengeSession.kt`: `ChallengeSession` interface, `Scoring` helpers, difficulty 1..10.
- `challenges/ChallengeRegistry.kt`: maps type to constructor `XSession(difficulty: Int, random: Random, clock: Clock)`.
- `challenges/PuzzleSession.kt`: `UntimedPuzzle` interface and `PuzzleSession` base class for `UNTIMED` games (moves, par, hints, give up, shared scoring).

Adding games in batches (several batches can be built in parallel without merge conflicts):
- Batch NN owns these files and only these shared lines:
  - `ChallengeType.kt`: add entries between `// region batch NN` and `// endregion batch NN`, with the tier, e.g. `ORBIT_HOP("Orbit Hop", Skill.SPEED, "Tap to leap...", Timing.LONG),`.
  - `core/.../challenges/batches/GameBatchNN.kt`: one factory line per game.
  - `composeApp/.../games/batches/GameBatchNN.kt`: one glyph line per game (optional) and one `is XSession -> { XScreen(session, elapsedMs, onInput); true }` branch.
- Never edit `ChallengeRegistry.kt`, `ChallengeHost.kt` or `GameVisuals.kt` for a batch game.
- Game-local private classes need unique names across the games package (same JVM class otherwise).
- Tests that count games must not hard-code the number of games.
- `engine/Clock.kt`: `Clock` (monotonicMs, wallMs), `FakeClock` for tests.
- `model/ChallengeResult.kt`: score 0..1000, performance 0..1, `CHALLENGE_DURATION_MS = 10_000` (quick round), `LONG_CHALLENGE_DURATION_MS = 30_000` (long round).

Each game session:
- Lives in package `com.microchallenge.core.challenges.games`, file `XSession.kt`.
- Is a deterministic state machine given the `Random` seed. No Android, no threads, no coroutines.
- Reads time only via `clock.monotonicMs()`. Captures its start time in the constructor (host builds it the moment the round starts). The host's clock pauses while app is backgrounded.
- Exposes input methods the UI calls (e.g. `tap(index)`), plus read-only state the UI renders. Methods that depend on time compute phase from `clock.monotonicMs() - startMs`.
- Uses `type.durationMs` for the end of the round, never a hard-coded 10 s.
- `UNTIMED` games extend `PuzzleSession`: one generated puzzle with exactly one answer, `countMove()` per move, `markSolved()` when done, `par` = moves an expert needs, `hint()` applies one helpful step (`countHint()`). The host shows a count-up clock plus Hint and Give up buttons, and ends the round when solved or given up. Quick Play and the daily pick never choose untimed games.
- `isComplete` true when the run ended before time ran out (e.g. memory answer submitted, false start).
- `finish()` returns `ChallengeResult` with score 0..1000 (use `Scoring`), performance 0..1 (~0.7 = "good, appropriately hard"), `durationMs` = elapsed, short human `detail` (e.g. "Avg 312 ms").
- Scores for "as many as you can" games are points per 10 s: multiply totals (and counts fed into performance) by `type.paceFactor` (1.0 for 10 s games, 1/3 for 30 s, 1/6 for 60 s, 1/9 for 90 s). Single-attempt games (one sequence, one number) need no pacing.
- Must be safe if `finish()` is called at the end of the round without any input (score 0, performance 0).
- Difficulty knob scales across 1..10 meaningfully.

Tests: `core/src/commonTest/kotlin/com/microchallenge/core/games/XSessionTest.kt`, kotlin.test only (`kotlin.test.Test`), use `FakeClock`. Run with `./gradlew :core:jvmTest` (`:core:allTests` on a Mac adds the iOS simulator).

No JVM-only APIs in core: no `java.*`, `Math.*`, `System.*` or `String.format`. Use `kotlin.math`, and `roundHalfUp` / `formatFixed` from `core/text/Numbers.kt`.

UI (Compose Multiplatform, common code for Android and iOS, `composeApp/src/commonMain/kotlin/com/microchallenge/app/games/XScreen.kt`):
```kotlin
@Composable
fun XScreen(session: XSession, elapsedMs: Long, onInput: () -> Unit)
```
- `elapsedMs` updates every frame; read it so the screen recomposes. Call `onInput()` after every mutation of the session.
- Fill available space (`Modifier.fillMaxSize()`); host draws the title + timer bar above.
- Large touch targets (>=64dp), never rely on color alone (add shape/label), content descriptions for TalkBack.
- Colors: use `MaterialTheme.colorScheme` plus `com.microchallenge.app.ui.GameColors` (red, green, blue, yellow, purple, orange; each has `.color` and `.label`).
- Use `Modifier.pointerInput { detectTapGestures(onPress = ...) }` for reaction-critical taps (fires on touch down, not release).
- Background: the host draws a dark indigo glow behind the game, so a game does not need to paint its own background.
- Common code only: no `java.*`, `android.*`, `Math.*`, `System.*` or `String.format`. Use `kotlin.math`, `formatFixed` and `toRadians` (`ui/design/GameVisuals.kt`). Haptics go through `LocalHapticFeedback` (routed to native haptics and the vibration setting); sounds through `LocalSound`.

Menu art and shared feedback (`composeApp/src/commonMain/kotlin/com/microchallenge/app/ui/design/`):
- A new game appears on the Play and Games tabs automatically, using its skill's gradient and a default glyph.
  To give it its own tile, add one line to `GameVisuals.glyphs` (a `GameArt` icon or a short text label).
- Optional: call `LocalGameFeedback.current.correct()`, `.wrong()` or `.combo(n)` from the game screen to get the
  shared edge flash, combo badge, haptic and sound. Games that already do their own feedback can skip it.
- Reuse the tokens in `Tokens.kt` (`Palette`, `Skill.style()`, `Shapes`) instead of hard-coding new menu colors.
