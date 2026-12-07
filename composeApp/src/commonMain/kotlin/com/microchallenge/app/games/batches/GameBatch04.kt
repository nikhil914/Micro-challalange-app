package com.microchallenge.app.games.batches

import androidx.compose.runtime.Composable
import com.microchallenge.app.games.GameArt
import com.microchallenge.app.games.NumberForgeScreen
import com.microchallenge.core.challenges.games.NumberForgeSession
import com.microchallenge.app.games.ExactChangeScreen
import com.microchallenge.core.challenges.games.ExactChangeSession
import com.microchallenge.app.games.ValueLineScreen
import com.microchallenge.core.challenges.games.ValueLineSession
import com.microchallenge.app.games.ShortRouteScreen
import com.microchallenge.core.challenges.games.ShortRouteSession
import com.microchallenge.app.games.DoubleBackScreen
import com.microchallenge.core.challenges.games.DoubleBackSession
import com.microchallenge.app.games.RoomRecallScreen
import com.microchallenge.core.challenges.games.RoomRecallSession
import com.microchallenge.app.games.OrderUpScreen
import com.microchallenge.core.challenges.games.OrderUpSession
import com.microchallenge.app.games.RebuildScreen
import com.microchallenge.core.challenges.games.RebuildSession
import com.microchallenge.app.games.BalloonBankScreen
import com.microchallenge.core.challenges.games.BalloonBankSession
import com.microchallenge.app.games.PegPlanScreen
import com.microchallenge.core.challenges.games.PegPlanSession
import com.microchallenge.app.games.TruthTellersScreen
import com.microchallenge.core.challenges.games.TruthTellersSession
import com.microchallenge.app.games.WhoHasWhatScreen
import com.microchallenge.core.challenges.games.WhoHasWhatSession
import com.microchallenge.app.games.LogicGatesScreen
import com.microchallenge.core.challenges.games.LogicGatesSession
import com.microchallenge.app.ui.design.GameGlyph
import com.microchallenge.core.challenges.ChallengeSession
import com.microchallenge.core.model.ChallengeType

/**
 * Menu tiles for the games added in batch 04 (one line per game, e.g.
 * `ChallengeType.X to GameGlyph.Art(GameArt.ICON_STAR)` or `GameGlyph.Label("AB")`).
 * Each batch owns its own file, so batches built in parallel never touch the same lines.
 */
internal val batch04Glyphs: Map<ChallengeType, GameGlyph> = mapOf(
    ChallengeType.NUMBER_FORGE to GameGlyph.Label("24"),
    ChallengeType.EXACT_CHANGE to GameGlyph.Art(GameArt.ICON_GEM),
    ChallengeType.VALUE_LINE to GameGlyph.Label("1<2"),
    ChallengeType.SHORT_ROUTE to GameGlyph.Label("o-o"),
    ChallengeType.DOUBLE_BACK to GameGlyph.Label("n-2"),
    ChallengeType.ROOM_RECALL to GameGlyph.Label("Rm"),
    ChallengeType.ORDER_UP to GameGlyph.Art(GameArt.ICON_HEART),
    ChallengeType.REBUILD to GameGlyph.Label("##"),
    ChallengeType.BALLOON_BANK to GameGlyph.Art(GameArt.ICON_DROP),
    ChallengeType.PEG_PLAN to GameGlyph.Label("|||"),
    ChallengeType.TRUTH_TELLERS to GameGlyph.Label("T/F"),
    ChallengeType.WHO_HAS_WHAT to GameGlyph.Label("?"),
    ChallengeType.LOGIC_GATES to GameGlyph.Art(GameArt.ICON_BOLT),
)

/**
 * Draws [session] when it is one of batch 04's games and returns true; returns false otherwise.
 * Add one branch per game: `is XSession -> { XScreen(session, elapsedMs, onInput); true }`.
 */
@Composable
internal fun Batch04Screen(session: ChallengeSession, elapsedMs: Long, onInput: () -> Unit): Boolean = when (session) {
    is NumberForgeSession -> { NumberForgeScreen(session, elapsedMs, onInput); true }
    is ExactChangeSession -> { ExactChangeScreen(session, elapsedMs, onInput); true }
    is ValueLineSession -> { ValueLineScreen(session, elapsedMs, onInput); true }
    is ShortRouteSession -> { ShortRouteScreen(session, elapsedMs, onInput); true }
    is DoubleBackSession -> { DoubleBackScreen(session, elapsedMs, onInput); true }
    is RoomRecallSession -> { RoomRecallScreen(session, elapsedMs, onInput); true }
    is OrderUpSession -> { OrderUpScreen(session, elapsedMs, onInput); true }
    is RebuildSession -> { RebuildScreen(session, elapsedMs, onInput); true }
    is BalloonBankSession -> { BalloonBankScreen(session, elapsedMs, onInput); true }
    is PegPlanSession -> { PegPlanScreen(session, elapsedMs, onInput); true }
    is TruthTellersSession -> { TruthTellersScreen(session, elapsedMs, onInput); true }
    is WhoHasWhatSession -> { WhoHasWhatScreen(session, elapsedMs, onInput); true }
    is LogicGatesSession -> { LogicGatesScreen(session, elapsedMs, onInput); true }
    else -> false
}
