package com.microchallenge.app.games.batches

import androidx.compose.runtime.Composable
import com.microchallenge.app.games.GameArt
import com.microchallenge.app.games.BalanceBeamScreen
import com.microchallenge.core.challenges.games.BalanceBeamSession
import com.microchallenge.app.games.PlanetSlingScreen
import com.microchallenge.core.challenges.games.PlanetSlingSession
import com.microchallenge.app.games.BubbleRiseScreen
import com.microchallenge.core.challenges.games.BubbleRiseSession
import com.microchallenge.app.games.KiteFlyerScreen
import com.microchallenge.core.challenges.games.KiteFlyerSession
import com.microchallenge.app.games.ParticleSortScreen
import com.microchallenge.core.challenges.games.ParticleSortSession
import com.microchallenge.app.games.EclipseScreen
import com.microchallenge.core.challenges.games.EclipseSession
import com.microchallenge.app.games.WaveRiderScreen
import com.microchallenge.core.challenges.games.WaveRiderSession
import com.microchallenge.app.games.EchoBatScreen
import com.microchallenge.core.challenges.games.EchoBatSession
import com.microchallenge.app.games.SoftLandingScreen
import com.microchallenge.core.challenges.games.SoftLandingSession
import com.microchallenge.app.games.ColorMixShotScreen
import com.microchallenge.core.challenges.games.ColorMixShotSession
import com.microchallenge.app.ui.design.GameGlyph
import com.microchallenge.core.challenges.ChallengeSession
import com.microchallenge.core.model.ChallengeType

/**
 * Menu tiles for the games added in batch 10 (one line per game, e.g.
 * `ChallengeType.X to GameGlyph.Art(GameArt.ICON_STAR)` or `GameGlyph.Label("AB")`).
 * Each batch owns its own file, so batches built in parallel never touch the same lines.
 */
internal val batch10Glyphs: Map<ChallengeType, GameGlyph> = mapOf(
    ChallengeType.BALANCE_BEAM to GameGlyph.Label("_A_"),
    ChallengeType.PLANET_SLING to GameGlyph.Art(GameArt.ICON_MOON),
    ChallengeType.BUBBLE_RISE to GameGlyph.Label("o^"),
    ChallengeType.KITE_FLYER to GameGlyph.Label("<>"),
    ChallengeType.PARTICLE_SORT to GameGlyph.Label("..."),
    ChallengeType.ECLIPSE to GameGlyph.Label("o-o-o"),
    ChallengeType.WAVE_RIDER to GameGlyph.Label("~~"),
    ChallengeType.ECHO_BAT to GameGlyph.Label("))"),
    ChallengeType.SOFT_LANDING to GameGlyph.Label("_|_"),
    ChallengeType.COLOR_MIX_SHOT to GameGlyph.Art(GameArt.ICON_DROP),
)

/**
 * Draws [session] when it is one of batch 10's games and returns true; returns false otherwise.
 * Add one branch per game: `is XSession -> { XScreen(session, elapsedMs, onInput); true }`.
 */
@Composable
internal fun Batch10Screen(session: ChallengeSession, elapsedMs: Long, onInput: () -> Unit): Boolean = when (session) {
    is BalanceBeamSession -> { BalanceBeamScreen(session, elapsedMs, onInput); true }
    is PlanetSlingSession -> { PlanetSlingScreen(session, elapsedMs, onInput); true }
    is BubbleRiseSession -> { BubbleRiseScreen(session, elapsedMs, onInput); true }
    is KiteFlyerSession -> { KiteFlyerScreen(session, elapsedMs, onInput); true }
    is ParticleSortSession -> { ParticleSortScreen(session, elapsedMs, onInput); true }
    is EclipseSession -> { EclipseScreen(session, elapsedMs, onInput); true }
    is WaveRiderSession -> { WaveRiderScreen(session, elapsedMs, onInput); true }
    is EchoBatSession -> { EchoBatScreen(session, elapsedMs, onInput); true }
    is SoftLandingSession -> { SoftLandingScreen(session, elapsedMs, onInput); true }
    is ColorMixShotSession -> { ColorMixShotScreen(session, elapsedMs, onInput); true }
    else -> false
}
