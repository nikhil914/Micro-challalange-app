package com.microchallenge.app.games.batches

import androidx.compose.runtime.Composable
import com.microchallenge.app.games.GameArt
import com.microchallenge.app.games.TrainSwitchScreen
import com.microchallenge.core.challenges.games.TrainSwitchSession
import com.microchallenge.app.games.SkyControlScreen
import com.microchallenge.core.challenges.games.SkyControlSession
import com.microchallenge.app.games.DominoChainScreen
import com.microchallenge.core.challenges.games.DominoChainSession
import com.microchallenge.app.games.BusyDayScreen
import com.microchallenge.core.challenges.games.BusyDaySession
import com.microchallenge.app.games.CityMapScreen
import com.microchallenge.core.challenges.games.CityMapSession
import com.microchallenge.app.games.CipherShiftScreen
import com.microchallenge.core.challenges.games.CipherShiftSession
import com.microchallenge.app.games.PriceMemoryScreen
import com.microchallenge.core.challenges.games.PriceMemorySession
import com.microchallenge.app.games.RecipeScaleScreen
import com.microchallenge.core.challenges.games.RecipeScaleSession
import com.microchallenge.app.games.SumPyramidScreen
import com.microchallenge.core.challenges.games.SumPyramidSession
import com.microchallenge.app.games.SuspectLineupScreen
import com.microchallenge.core.challenges.games.SuspectLineupSession
import com.microchallenge.app.ui.design.GameGlyph
import com.microchallenge.core.challenges.ChallengeSession
import com.microchallenge.core.model.ChallengeType

/**
 * Menu tiles for the games added in batch 07 (one line per game, e.g.
 * `ChallengeType.X to GameGlyph.Art(GameArt.ICON_STAR)` or `GameGlyph.Label("AB")`).
 * Each batch owns its own file, so batches built in parallel never touch the same lines.
 */
internal val batch07Glyphs: Map<ChallengeType, GameGlyph> = mapOf(
    ChallengeType.TRAIN_SWITCH to GameGlyph.Label("=|="),
    ChallengeType.SKY_CONTROL to GameGlyph.Label("^^"),
    ChallengeType.DOMINO_CHAIN to GameGlyph.Label("3|5"),
    ChallengeType.BUSY_DAY to GameGlyph.Label("9:00"),
    ChallengeType.CITY_MAP to GameGlyph.Label("+#+"),
    ChallengeType.CIPHER_SHIFT to GameGlyph.Label("ABC"),
    ChallengeType.PRICE_MEMORY to GameGlyph.Art(GameArt.ICON_GEM),
    ChallengeType.RECIPE_SCALE to GameGlyph.Label("x2"),
    ChallengeType.SUM_PYRAMID to GameGlyph.Label("/\\"),
    ChallengeType.SUSPECT_LINEUP to GameGlyph.Label("?!"),
)

/**
 * Draws [session] when it is one of batch 07's games and returns true; returns false otherwise.
 * Add one branch per game: `is XSession -> { XScreen(session, elapsedMs, onInput); true }`.
 */
@Composable
internal fun Batch07Screen(session: ChallengeSession, elapsedMs: Long, onInput: () -> Unit): Boolean = when (session) {
    is TrainSwitchSession -> { TrainSwitchScreen(session, elapsedMs, onInput); true }
    is SkyControlSession -> { SkyControlScreen(session, elapsedMs, onInput); true }
    is DominoChainSession -> { DominoChainScreen(session, elapsedMs, onInput); true }
    is BusyDaySession -> { BusyDayScreen(session, elapsedMs, onInput); true }
    is CityMapSession -> { CityMapScreen(session, elapsedMs, onInput); true }
    is CipherShiftSession -> { CipherShiftScreen(session, elapsedMs, onInput); true }
    is PriceMemorySession -> { PriceMemoryScreen(session, elapsedMs, onInput); true }
    is RecipeScaleSession -> { RecipeScaleScreen(session, elapsedMs, onInput); true }
    is SumPyramidSession -> { SumPyramidScreen(session, elapsedMs, onInput); true }
    is SuspectLineupSession -> { SuspectLineupScreen(session, elapsedMs, onInput); true }
    else -> false
}
