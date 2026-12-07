package com.microchallenge.app.games.batches

import androidx.compose.runtime.Composable
import com.microchallenge.app.games.GameArt
import com.microchallenge.app.games.OrbitHopScreen
import com.microchallenge.core.challenges.games.OrbitHopSession
import com.microchallenge.app.games.CometWeaveScreen
import com.microchallenge.core.challenges.games.CometWeaveSession
import com.microchallenge.app.games.PendulumDropScreen
import com.microchallenge.core.challenges.games.PendulumDropSession
import com.microchallenge.app.games.KeepUpScreen
import com.microchallenge.core.challenges.games.KeepUpSession
import com.microchallenge.app.games.RipplePondScreen
import com.microchallenge.core.challenges.games.RipplePondSession
import com.microchallenge.app.games.MagnetRunScreen
import com.microchallenge.core.challenges.games.MagnetRunSession
import com.microchallenge.app.games.ThermalGlideScreen
import com.microchallenge.core.challenges.games.ThermalGlideSession
import com.microchallenge.app.games.SpinLockScreen
import com.microchallenge.core.challenges.games.SpinLockSession
import com.microchallenge.app.games.SparkChainScreen
import com.microchallenge.core.challenges.games.SparkChainSession
import com.microchallenge.app.games.RopeSwingScreen
import com.microchallenge.core.challenges.games.RopeSwingSession
import com.microchallenge.app.ui.design.GameGlyph
import com.microchallenge.core.challenges.ChallengeSession
import com.microchallenge.core.model.ChallengeType

/**
 * Menu tiles for the games added in batch 08 (one line per game, e.g.
 * `ChallengeType.X to GameGlyph.Art(GameArt.ICON_STAR)` or `GameGlyph.Label("AB")`).
 * Each batch owns its own file, so batches built in parallel never touch the same lines.
 */
internal val batch08Glyphs: Map<ChallengeType, GameGlyph> = mapOf(
    ChallengeType.ORBIT_HOP to GameGlyph.Art(GameArt.ICON_MOON),
    ChallengeType.COMET_WEAVE to GameGlyph.Art(GameArt.ICON_STAR),
    ChallengeType.PENDULUM_DROP to GameGlyph.Label("\\o"),
    ChallengeType.KEEP_UP to GameGlyph.Label("o o"),
    ChallengeType.RIPPLE_POND to GameGlyph.Art(GameArt.ICON_LEAF),
    ChallengeType.MAGNET_RUN to GameGlyph.Label("U"),
    ChallengeType.THERMAL_GLIDE to GameGlyph.Label("~v~"),
    ChallengeType.SPIN_LOCK to GameGlyph.Label("(o)"),
    ChallengeType.SPARK_CHAIN to GameGlyph.Art(GameArt.ICON_BOLT),
    ChallengeType.ROPE_SWING to GameGlyph.Label("/o"),
)

/**
 * Draws [session] when it is one of batch 08's games and returns true; returns false otherwise.
 * Add one branch per game: `is XSession -> { XScreen(session, elapsedMs, onInput); true }`.
 */
@Composable
internal fun Batch08Screen(session: ChallengeSession, elapsedMs: Long, onInput: () -> Unit): Boolean = when (session) {
    is OrbitHopSession -> { OrbitHopScreen(session, elapsedMs, onInput); true }
    is CometWeaveSession -> { CometWeaveScreen(session, elapsedMs, onInput); true }
    is PendulumDropSession -> { PendulumDropScreen(session, elapsedMs, onInput); true }
    is KeepUpSession -> { KeepUpScreen(session, elapsedMs, onInput); true }
    is RipplePondSession -> { RipplePondScreen(session, elapsedMs, onInput); true }
    is MagnetRunSession -> { MagnetRunScreen(session, elapsedMs, onInput); true }
    is ThermalGlideSession -> { ThermalGlideScreen(session, elapsedMs, onInput); true }
    is SpinLockSession -> { SpinLockScreen(session, elapsedMs, onInput); true }
    is SparkChainSession -> { SparkChainScreen(session, elapsedMs, onInput); true }
    is RopeSwingSession -> { RopeSwingScreen(session, elapsedMs, onInput); true }
    else -> false
}
