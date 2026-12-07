package com.microchallenge.app.games.batches

import androidx.compose.runtime.Composable
import com.microchallenge.app.games.GameArt
import com.microchallenge.app.games.TwinFlashScreen
import com.microchallenge.core.challenges.games.TwinFlashSession
import com.microchallenge.app.games.SwipeSortScreen
import com.microchallenge.core.challenges.games.SwipeSortSession
import com.microchallenge.app.games.TargetSeekScreen
import com.microchallenge.core.challenges.games.TargetSeekSession
import com.microchallenge.app.games.EdgeWatchScreen
import com.microchallenge.core.challenges.games.EdgeWatchSession
import com.microchallenge.app.games.ShadowMatchScreen
import com.microchallenge.core.challenges.games.ShadowMatchSession
import com.microchallenge.app.games.BigOrBoldScreen
import com.microchallenge.core.challenges.games.BigOrBoldSession
import com.microchallenge.app.games.TrueLengthScreen
import com.microchallenge.core.challenges.games.TrueLengthSession
import com.microchallenge.app.games.MidpointScreen
import com.microchallenge.core.challenges.games.MidpointSession
import com.microchallenge.app.games.AngleEyeScreen
import com.microchallenge.core.challenges.games.AngleEyeSession
import com.microchallenge.app.games.BiggerSliceScreen
import com.microchallenge.core.challenges.games.BiggerSliceSession
import com.microchallenge.app.ui.design.GameGlyph
import com.microchallenge.core.challenges.ChallengeSession
import com.microchallenge.core.model.ChallengeType

/**
 * Menu tiles for the games added in batch 02 (one line per game, e.g.
 * `ChallengeType.X to GameGlyph.Art(GameArt.ICON_STAR)` or `GameGlyph.Label("AB")`).
 * Each batch owns its own file, so batches built in parallel never touch the same lines.
 */
internal val batch02Glyphs: Map<ChallengeType, GameGlyph> = mapOf(
    ChallengeType.TWIN_FLASH to GameGlyph.Label("A=A"),
    ChallengeType.SWIPE_SORT to GameGlyph.Label("< >"),
    ChallengeType.TARGET_SEEK to GameGlyph.Art(GameArt.ICON_GEM),
    ChallengeType.EDGE_WATCH to GameGlyph.Label("E."),
    ChallengeType.SHADOW_MATCH to GameGlyph.Art(GameArt.ICON_MOON),
    ChallengeType.BIG_OR_BOLD to GameGlyph.Label("8 3"),
    ChallengeType.TRUE_LENGTH to GameGlyph.Label("<->"),
    ChallengeType.MIDPOINT to GameGlyph.Label("-|-"),
    ChallengeType.ANGLE_EYE to GameGlyph.Label("<"),
    ChallengeType.BIGGER_SLICE to GameGlyph.Label("1/2"),
)

/**
 * Draws [session] when it is one of batch 02's games and returns true; returns false otherwise.
 * Add one branch per game: `is XSession -> { XScreen(session, elapsedMs, onInput); true }`.
 */
@Composable
internal fun Batch02Screen(session: ChallengeSession, elapsedMs: Long, onInput: () -> Unit): Boolean = when (session) {
    is TwinFlashSession -> { TwinFlashScreen(session, elapsedMs, onInput); true }
    is SwipeSortSession -> { SwipeSortScreen(session, elapsedMs, onInput); true }
    is TargetSeekSession -> { TargetSeekScreen(session, elapsedMs, onInput); true }
    is EdgeWatchSession -> { EdgeWatchScreen(session, elapsedMs, onInput); true }
    is ShadowMatchSession -> { ShadowMatchScreen(session, elapsedMs, onInput); true }
    is BigOrBoldSession -> { BigOrBoldScreen(session, elapsedMs, onInput); true }
    is TrueLengthSession -> { TrueLengthScreen(session, elapsedMs, onInput); true }
    is MidpointSession -> { MidpointScreen(session, elapsedMs, onInput); true }
    is AngleEyeSession -> { AngleEyeScreen(session, elapsedMs, onInput); true }
    is BiggerSliceSession -> { BiggerSliceScreen(session, elapsedMs, onInput); true }
    else -> false
}
