package com.microchallenge.app.games.batches

import androidx.compose.runtime.Composable
import com.microchallenge.app.games.GameArt
import com.microchallenge.app.games.GridFillScreen
import com.microchallenge.app.games.ZeroOneScreen
import com.microchallenge.app.games.CodeCrackScreen
import com.microchallenge.app.games.JugPourScreen
import com.microchallenge.app.games.KnightSwapScreen
import com.microchallenge.app.games.PaintSpillScreen
import com.microchallenge.app.games.NumberSnakeScreen
import com.microchallenge.app.games.SkylineScreen
import com.microchallenge.app.games.BoxSplitScreen
import com.microchallenge.app.games.CrownRowsScreen
import com.microchallenge.core.challenges.games.GridFillSession
import com.microchallenge.core.challenges.games.ZeroOneSession
import com.microchallenge.core.challenges.games.CodeCrackSession
import com.microchallenge.core.challenges.games.JugPourSession
import com.microchallenge.core.challenges.games.KnightSwapSession
import com.microchallenge.core.challenges.games.PaintSpillSession
import com.microchallenge.core.challenges.games.NumberSnakeSession
import com.microchallenge.core.challenges.games.SkylineSession
import com.microchallenge.core.challenges.games.BoxSplitSession
import com.microchallenge.core.challenges.games.CrownRowsSession
import com.microchallenge.app.ui.design.GameGlyph
import com.microchallenge.core.challenges.ChallengeSession
import com.microchallenge.core.model.ChallengeType

/**
 * Menu tiles for the games added in batch 01 (one line per game, e.g.
 * `ChallengeType.X to GameGlyph.Art(GameArt.ICON_STAR)` or `GameGlyph.Label("AB")`).
 * Each batch owns its own file, so batches built in parallel never touch the same lines.
 */
internal val batch01Glyphs: Map<ChallengeType, GameGlyph> = mapOf(
    ChallengeType.GRID_FILL to GameGlyph.Label("1234"),
    ChallengeType.ZERO_ONE to GameGlyph.Art(GameArt.ICON_MOON),
    ChallengeType.CODE_CRACK to GameGlyph.Art(GameArt.ICON_GEM),
    ChallengeType.JUG_POUR to GameGlyph.Art(GameArt.ICON_DROP),
    ChallengeType.KNIGHT_SWAP to GameGlyph.Label("L"),
    ChallengeType.PAINT_SPILL to GameGlyph.Label("Fill"),
    ChallengeType.NUMBER_SNAKE to GameGlyph.Label("1-9"),
    ChallengeType.SKYLINE to GameGlyph.Label("321"),
    ChallengeType.BOX_SPLIT to GameGlyph.Label("[ ]"),
    ChallengeType.CROWN_ROWS to GameGlyph.Art(GameArt.ICON_CROWN),
)

/**
 * Draws [session] when it is one of batch 01's games and returns true; returns false otherwise.
 * Add one branch per game: `is XSession -> { XScreen(session, elapsedMs, onInput); true }`.
 */
@Composable
internal fun Batch01Screen(session: ChallengeSession, elapsedMs: Long, onInput: () -> Unit): Boolean = when (session) {
    is GridFillSession -> { GridFillScreen(session, elapsedMs, onInput); true }
    is ZeroOneSession -> { ZeroOneScreen(session, elapsedMs, onInput); true }
    is CodeCrackSession -> { CodeCrackScreen(session, elapsedMs, onInput); true }
    is JugPourSession -> { JugPourScreen(session, elapsedMs, onInput); true }
    is KnightSwapSession -> { KnightSwapScreen(session, elapsedMs, onInput); true }
    is PaintSpillSession -> { PaintSpillScreen(session, elapsedMs, onInput); true }
    is NumberSnakeSession -> { NumberSnakeScreen(session, elapsedMs, onInput); true }
    is SkylineSession -> { SkylineScreen(session, elapsedMs, onInput); true }
    is BoxSplitSession -> { BoxSplitScreen(session, elapsedMs, onInput); true }
    is CrownRowsSession -> { CrownRowsScreen(session, elapsedMs, onInput); true }
    else -> false
}
