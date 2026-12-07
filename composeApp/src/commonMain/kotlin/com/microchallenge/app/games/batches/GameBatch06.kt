package com.microchallenge.app.games.batches

import androidx.compose.runtime.Composable
import com.microchallenge.app.games.GameArt
import com.microchallenge.app.games.LampLightScreen
import com.microchallenge.core.challenges.games.LampLightSession
import com.microchallenge.app.games.CampSiteScreen
import com.microchallenge.core.challenges.games.CampSiteSession
import com.microchallenge.app.games.FenceLoopScreen
import com.microchallenge.core.challenges.games.FenceLoopSession
import com.microchallenge.app.games.KnightTrailScreen
import com.microchallenge.core.challenges.games.KnightTrailSession
import com.microchallenge.app.games.PegHopScreen
import com.microchallenge.core.challenges.games.PegHopSession
import com.microchallenge.app.games.ShapeFitScreen
import com.microchallenge.core.challenges.games.ShapeFitSession
import com.microchallenge.app.games.SeaIslesScreen
import com.microchallenge.core.challenges.games.SeaIslesSession
import com.microchallenge.app.games.ShadeOutScreen
import com.microchallenge.core.challenges.games.ShadeOutSession
import com.microchallenge.app.games.IceSlideScreen
import com.microchallenge.core.challenges.games.IceSlideSession
import com.microchallenge.app.games.FairSplitScreen
import com.microchallenge.core.challenges.games.FairSplitSession
import com.microchallenge.app.ui.design.GameGlyph
import com.microchallenge.core.challenges.ChallengeSession
import com.microchallenge.core.model.ChallengeType

/**
 * Menu tiles for the games added in batch 06 (one line per game, e.g.
 * `ChallengeType.X to GameGlyph.Art(GameArt.ICON_STAR)` or `GameGlyph.Label("AB")`).
 * Each batch owns its own file, so batches built in parallel never touch the same lines.
 */
internal val batch06Glyphs: Map<ChallengeType, GameGlyph> = mapOf(
    ChallengeType.LAMP_LIGHT to GameGlyph.Art(GameArt.ICON_BOLT),
    ChallengeType.CAMP_SITE to GameGlyph.Art(GameArt.ICON_LEAF),
    ChallengeType.FENCE_LOOP to GameGlyph.Label("[3]"),
    ChallengeType.KNIGHT_TRAIL to GameGlyph.Label("L+"),
    ChallengeType.PEG_HOP to GameGlyph.Label("o o"),
    ChallengeType.SHAPE_FIT to GameGlyph.Label("T+L"),
    ChallengeType.SEA_AND_ISLES to GameGlyph.Art(GameArt.ICON_DROP),
    ChallengeType.SHADE_OUT to GameGlyph.Label("2 2"),
    ChallengeType.ICE_SLIDE to GameGlyph.Art(GameArt.ICON_GEM),
    ChallengeType.FAIR_SPLIT to GameGlyph.Label("="),
)

/**
 * Draws [session] when it is one of batch 06's games and returns true; returns false otherwise.
 * Add one branch per game: `is XSession -> { XScreen(session, elapsedMs, onInput); true }`.
 */
@Composable
internal fun Batch06Screen(session: ChallengeSession, elapsedMs: Long, onInput: () -> Unit): Boolean = when (session) {
    is LampLightSession -> { LampLightScreen(session, elapsedMs, onInput); true }
    is CampSiteSession -> { CampSiteScreen(session, elapsedMs, onInput); true }
    is FenceLoopSession -> { FenceLoopScreen(session, elapsedMs, onInput); true }
    is KnightTrailSession -> { KnightTrailScreen(session, elapsedMs, onInput); true }
    is PegHopSession -> { PegHopScreen(session, elapsedMs, onInput); true }
    is ShapeFitSession -> { ShapeFitScreen(session, elapsedMs, onInput); true }
    is SeaIslesSession -> { SeaIslesScreen(session, elapsedMs, onInput); true }
    is ShadeOutSession -> { ShadeOutScreen(session, elapsedMs, onInput); true }
    is IceSlideSession -> { IceSlideScreen(session, elapsedMs, onInput); true }
    is FairSplitSession -> { FairSplitScreen(session, elapsedMs, onInput); true }
    else -> false
}
