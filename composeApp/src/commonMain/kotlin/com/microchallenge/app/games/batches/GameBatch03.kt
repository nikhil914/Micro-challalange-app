package com.microchallenge.app.games.batches

import androidx.compose.runtime.Composable
import com.microchallenge.app.games.GameArt
import com.microchallenge.app.games.CubeFoldScreen
import com.microchallenge.core.challenges.games.CubeFoldSession
import com.microchallenge.app.games.PaperPunchScreen
import com.microchallenge.core.challenges.games.PaperPunchSession
import com.microchallenge.app.games.GearTurnScreen
import com.microchallenge.core.challenges.games.GearTurnSession
import com.microchallenge.app.games.SeesawScreen
import com.microchallenge.core.challenges.games.SeesawSession
import com.microchallenge.app.games.MatrixGapScreen
import com.microchallenge.core.challenges.games.MatrixGapSession
import com.microchallenge.app.games.ShellSwapScreen
import com.microchallenge.core.challenges.games.ShellSwapSession
import com.microchallenge.app.games.DayFinderScreen
import com.microchallenge.core.challenges.games.DayFinderSession
import com.microchallenge.app.games.PathRecallScreen
import com.microchallenge.core.challenges.games.PathRecallSession
import com.microchallenge.app.games.LinkUpScreen
import com.microchallenge.core.challenges.games.LinkUpSession
import com.microchallenge.app.games.WhichFirstScreen
import com.microchallenge.core.challenges.games.WhichFirstSession
import com.microchallenge.app.games.KeepTrackScreen
import com.microchallenge.core.challenges.games.KeepTrackSession
import com.microchallenge.app.games.VennSortScreen
import com.microchallenge.core.challenges.games.VennSortSession
import com.microchallenge.app.ui.design.GameGlyph
import com.microchallenge.core.challenges.ChallengeSession
import com.microchallenge.core.model.ChallengeType

/**
 * Menu tiles for the games added in batch 03 (one line per game, e.g.
 * `ChallengeType.X to GameGlyph.Art(GameArt.ICON_STAR)` or `GameGlyph.Label("AB")`).
 * Each batch owns its own file, so batches built in parallel never touch the same lines.
 */
internal val batch03Glyphs: Map<ChallengeType, GameGlyph> = mapOf(
    ChallengeType.CUBE_FOLD to GameGlyph.Label("[+]"),
    ChallengeType.PAPER_PUNCH to GameGlyph.Label("o|o"),
    ChallengeType.GEAR_TURN to GameGlyph.Label("@"),
    ChallengeType.SEESAW to GameGlyph.Label("_^_"),
    ChallengeType.MATRIX_GAP to GameGlyph.Label("3x3"),
    ChallengeType.SHELL_SWAP to GameGlyph.Art(GameArt.ICON_GEM),
    ChallengeType.DAY_FINDER to GameGlyph.Label("Mon"),
    ChallengeType.PATH_RECALL to GameGlyph.Label("-->"),
    ChallengeType.LINK_UP to GameGlyph.Art(GameArt.ICON_HEART),
    ChallengeType.WHICH_FIRST to GameGlyph.Label("1st"),
    ChallengeType.KEEP_TRACK to GameGlyph.Label("#"),
    ChallengeType.VENN_SORT to GameGlyph.Label("oo"),
)

/**
 * Draws [session] when it is one of batch 03's games and returns true; returns false otherwise.
 * Add one branch per game: `is XSession -> { XScreen(session, elapsedMs, onInput); true }`.
 */
@Composable
internal fun Batch03Screen(session: ChallengeSession, elapsedMs: Long, onInput: () -> Unit): Boolean = when (session) {
    is CubeFoldSession -> { CubeFoldScreen(session, elapsedMs, onInput); true }
    is PaperPunchSession -> { PaperPunchScreen(session, elapsedMs, onInput); true }
    is GearTurnSession -> { GearTurnScreen(session, elapsedMs, onInput); true }
    is SeesawSession -> { SeesawScreen(session, elapsedMs, onInput); true }
    is MatrixGapSession -> { MatrixGapScreen(session, elapsedMs, onInput); true }
    is ShellSwapSession -> { ShellSwapScreen(session, elapsedMs, onInput); true }
    is DayFinderSession -> { DayFinderScreen(session, elapsedMs, onInput); true }
    is PathRecallSession -> { PathRecallScreen(session, elapsedMs, onInput); true }
    is LinkUpSession -> { LinkUpScreen(session, elapsedMs, onInput); true }
    is WhichFirstSession -> { WhichFirstScreen(session, elapsedMs, onInput); true }
    is KeepTrackSession -> { KeepTrackScreen(session, elapsedMs, onInput); true }
    is VennSortSession -> { VennSortScreen(session, elapsedMs, onInput); true }
    else -> false
}
