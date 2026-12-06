package com.microchallenge.app.games.batches

import androidx.compose.runtime.Composable
import com.microchallenge.app.games.BeamBounceScreen
import com.microchallenge.app.games.GameArt
import com.microchallenge.app.games.GridlockExitScreen
import com.microchallenge.app.games.IslandBridgesScreen
import com.microchallenge.app.games.PixelCluesScreen
import com.microchallenge.app.games.SumCagesScreen
import com.microchallenge.app.ui.design.GameGlyph
import com.microchallenge.core.challenges.ChallengeSession
import com.microchallenge.core.challenges.games.BeamBounceSession
import com.microchallenge.core.challenges.games.GridlockExitSession
import com.microchallenge.core.challenges.games.IslandBridgesSession
import com.microchallenge.core.challenges.games.PixelCluesSession
import com.microchallenge.core.challenges.games.SumCagesSession
import com.microchallenge.core.model.ChallengeType

/**
 * Menu tiles for the games added in batch 05 (one line per game, e.g.
 * `ChallengeType.X to GameGlyph.Art(GameArt.ICON_STAR)` or `GameGlyph.Label("AB")`).
 * Each batch owns its own file, so batches built in parallel never touch the same lines.
 */
internal val batch05Glyphs: Map<ChallengeType, GameGlyph> = mapOf(
    ChallengeType.PIXEL_CLUES to GameGlyph.Label("2 1"),
    ChallengeType.ISLAND_BRIDGES to GameGlyph.Label("3=2"),
    ChallengeType.BEAM_BOUNCE to GameGlyph.Art(GameArt.ICON_STAR),
    ChallengeType.SUM_CAGES to GameGlyph.Label("+7"),
    ChallengeType.GRIDLOCK_EXIT to GameGlyph.Label("[=]"),
)

/**
 * Draws [session] when it is one of batch 05's games and returns true; returns false otherwise.
 * Add one branch per game: `is XSession -> { XScreen(session, elapsedMs, onInput); true }`.
 */
@Composable
internal fun Batch05Screen(session: ChallengeSession, elapsedMs: Long, onInput: () -> Unit): Boolean = when (session) {
    is PixelCluesSession -> { PixelCluesScreen(session, elapsedMs, onInput); true }
    is IslandBridgesSession -> { IslandBridgesScreen(session, elapsedMs, onInput); true }
    is BeamBounceSession -> { BeamBounceScreen(session, elapsedMs, onInput); true }
    is SumCagesSession -> { SumCagesScreen(session, elapsedMs, onInput); true }
    is GridlockExitSession -> { GridlockExitScreen(session, elapsedMs, onInput); true }
    else -> false
}
