package com.microchallenge.core.challenges

import com.microchallenge.core.challenges.games.ColorWordSession
import com.microchallenge.core.challenges.games.GoNoGoSession
import com.microchallenge.core.challenges.games.MathSprintSession
import com.microchallenge.core.challenges.games.NumberMemorySession
import com.microchallenge.core.challenges.games.OddOneOutSession
import com.microchallenge.core.challenges.games.QuickCompareSession
import com.microchallenge.core.challenges.games.ReactionTapSession
import com.microchallenge.core.challenges.games.SequenceMemorySession
import com.microchallenge.core.challenges.games.FlankerSession
import com.microchallenge.core.challenges.games.ChimpOrderSession
import com.microchallenge.core.challenges.games.RuleSwitchSession
import com.microchallenge.core.challenges.games.LightsOutSession
import com.microchallenge.core.challenges.games.NumberSeriesSession
import com.microchallenge.core.challenges.games.DotCountSession
import com.microchallenge.core.challenges.games.SpotChangeSession
import com.microchallenge.core.challenges.games.StopClockSession
import com.microchallenge.core.challenges.games.MirrorMatchSession
import com.microchallenge.core.challenges.games.ColorRushSession
import com.microchallenge.core.challenges.games.PairUpSession
import com.microchallenge.core.challenges.games.BubbleSumSession
import com.microchallenge.core.challenges.games.StarCatcherSession
import com.microchallenge.core.challenges.games.SlideShiftSession
import com.microchallenge.core.challenges.games.WeighInSession
import com.microchallenge.core.challenges.games.BankShotSession
import com.microchallenge.core.challenges.games.GlowGridSession
import com.microchallenge.core.challenges.games.SlidingTileSession
import com.microchallenge.core.challenges.games.WordScrambleSession
import com.microchallenge.core.challenges.games.PipeFlowSession
import com.microchallenge.core.challenges.games.NeonDashSession
import com.microchallenge.core.challenges.games.MathBlitzSession
import com.microchallenge.core.challenges.games.RhythmTapSession
import com.microchallenge.core.challenges.games.StackTowerSession
import com.microchallenge.core.challenges.games.TwinScenesSession
import com.microchallenge.core.challenges.games.MissingSignSession
import com.microchallenge.core.challenges.games.CoinCountSession
import com.microchallenge.core.challenges.games.ClockReadSession
import com.microchallenge.core.challenges.games.MatchBackSession
import com.microchallenge.core.challenges.games.TrailLinkSession
import com.microchallenge.core.challenges.games.ArrowSwipeSession
import com.microchallenge.core.challenges.games.StopSignalSession
import com.microchallenge.core.challenges.games.RightOrWrongSession
import com.microchallenge.core.challenges.games.NumberHuntSession
import com.microchallenge.core.challenges.games.SymbolKeySession
import com.microchallenge.core.challenges.games.RunningTotalSession
import com.microchallenge.core.challenges.games.LadderPathSession
import com.microchallenge.core.challenges.games.CrowdCountSession
import com.microchallenge.core.challenges.games.CompassTurnSession
import com.microchallenge.core.challenges.games.TimeJumpSession
import com.microchallenge.core.challenges.games.HideSeekSession
import com.microchallenge.core.challenges.games.ArrowMazeSession
import com.microchallenge.core.challenges.games.NewcomerSession
import com.microchallenge.core.challenges.batches.batch01Factories
import com.microchallenge.core.challenges.batches.batch02Factories
import com.microchallenge.core.challenges.batches.batch03Factories
import com.microchallenge.core.challenges.batches.batch04Factories
import com.microchallenge.core.challenges.batches.batch05Factories
import com.microchallenge.core.challenges.batches.batch06Factories
import com.microchallenge.core.challenges.batches.batch07Factories
import com.microchallenge.core.challenges.batches.batch08Factories
import com.microchallenge.core.challenges.batches.batch09Factories
import com.microchallenge.core.challenges.batches.batch10Factories
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/** Maps each [ChallengeType] to its factory. Games added in batches register in `batches/GameBatchNN.kt`. */
object ChallengeRegistry {
    private val factories: Map<ChallengeType, ChallengeFactory> = mapOf(
        ChallengeType.REACTION_TAP to ChallengeFactory { d, r, c -> ReactionTapSession(d, r, c) },
        ChallengeType.NUMBER_MEMORY to ChallengeFactory { d, r, c -> NumberMemorySession(d, r, c) },
        ChallengeType.SEQUENCE_MEMORY to ChallengeFactory { d, r, c -> SequenceMemorySession(d, r, c) },
        ChallengeType.COLOR_WORD to ChallengeFactory { d, r, c -> ColorWordSession(d, r, c) },
        ChallengeType.MATH_SPRINT to ChallengeFactory { d, r, c -> MathSprintSession(d, r, c) },
        ChallengeType.ODD_ONE_OUT to ChallengeFactory { d, r, c -> OddOneOutSession(d, r, c) },
        ChallengeType.GO_NO_GO to ChallengeFactory { d, r, c -> GoNoGoSession(d, r, c) },
        ChallengeType.QUICK_COMPARE to ChallengeFactory { d, r, c -> QuickCompareSession(d, r, c) },
        ChallengeType.FLANKER to ChallengeFactory { d, r, c -> FlankerSession(d, r, c) },
        ChallengeType.CHIMP_ORDER to ChallengeFactory { d, r, c -> ChimpOrderSession(d, r, c) },
        ChallengeType.RULE_SWITCH to ChallengeFactory { d, r, c -> RuleSwitchSession(d, r, c) },
        ChallengeType.LIGHTS_OUT to ChallengeFactory { d, r, c -> LightsOutSession(d, r, c) },
        ChallengeType.NUMBER_SERIES to ChallengeFactory { d, r, c -> NumberSeriesSession(d, r, c) },
        ChallengeType.DOT_COUNT to ChallengeFactory { d, r, c -> DotCountSession(d, r, c) },
        ChallengeType.SPOT_CHANGE to ChallengeFactory { d, r, c -> SpotChangeSession(d, r, c) },
        ChallengeType.STOP_CLOCK to ChallengeFactory { d, r, c -> StopClockSession(d, r, c) },
        ChallengeType.MIRROR_MATCH to ChallengeFactory { d, r, c -> MirrorMatchSession(d, r, c) },
        ChallengeType.COLOR_RUSH to ChallengeFactory { d, r, c -> ColorRushSession(d, r, c) },
        ChallengeType.PAIR_UP to ChallengeFactory { d, r, c -> PairUpSession(d, r, c) },
        ChallengeType.BUBBLE_SUM to ChallengeFactory { d, r, c -> BubbleSumSession(d, r, c) },
        ChallengeType.STAR_CATCHER to ChallengeFactory { d, r, c -> StarCatcherSession(d, r, c) },
        ChallengeType.SLIDE_SHIFT to ChallengeFactory { d, r, c -> SlideShiftSession(d, r, c) },
        ChallengeType.WEIGH_IN to ChallengeFactory { d, r, c -> WeighInSession(d, r, c) },
        ChallengeType.BANK_SHOT to ChallengeFactory { d, r, c -> BankShotSession(d, r, c) },
        ChallengeType.GLOW_GRID to ChallengeFactory { d, r, c -> GlowGridSession(d, r, c) },
        ChallengeType.WORD_SCRAMBLE to ChallengeFactory { d, r, c -> WordScrambleSession(d, r, c) },
        ChallengeType.PIPE_FLOW to ChallengeFactory { d, r, c -> PipeFlowSession(d, r, c) },
        ChallengeType.NEON_DASH to ChallengeFactory { d, r, c -> NeonDashSession(d, r, c) },
        ChallengeType.MATH_BLITZ to ChallengeFactory { d, r, c -> MathBlitzSession(d, r, c) },
        ChallengeType.SLIDING_TILE to ChallengeFactory { d, r, c -> SlidingTileSession(d, r, c) },
        ChallengeType.RHYTHM_TAP to ChallengeFactory { d, r, c -> RhythmTapSession(d, r, c) },
        ChallengeType.STACK_TOWER to ChallengeFactory { d, r, c -> StackTowerSession(d, r, c) },
        ChallengeType.TWIN_SCENES to ChallengeFactory { d, r, c -> TwinScenesSession(d, r, c) },
        ChallengeType.MISSING_SIGN to ChallengeFactory { d, r, c -> MissingSignSession(d, r, c) },
        ChallengeType.COIN_COUNT to ChallengeFactory { d, r, c -> CoinCountSession(d, r, c) },
        ChallengeType.CLOCK_READ to ChallengeFactory { d, r, c -> ClockReadSession(d, r, c) },
        ChallengeType.MATCH_BACK to ChallengeFactory { d, r, c -> MatchBackSession(d, r, c) },
        ChallengeType.TRAIL_LINK to ChallengeFactory { d, r, c -> TrailLinkSession(d, r, c) },
        ChallengeType.ARROW_SWIPE to ChallengeFactory { d, r, c -> ArrowSwipeSession(d, r, c) },
        ChallengeType.BACKWARD_DIGITS to ChallengeFactory { d, r, c -> NumberMemorySession(d, r, c, reversed = true) },
        ChallengeType.REVERSE_RECALL to ChallengeFactory { d, r, c -> SequenceMemorySession(d, r, c, reversed = true) },
        ChallengeType.STOP_SIGNAL to ChallengeFactory { d, r, c -> StopSignalSession(d, r, c) },
        ChallengeType.RIGHT_OR_WRONG to ChallengeFactory { d, r, c -> RightOrWrongSession(d, r, c) },
        ChallengeType.NUMBER_HUNT to ChallengeFactory { d, r, c -> NumberHuntSession(d, r, c) },
        ChallengeType.SYMBOL_KEY to ChallengeFactory { d, r, c -> SymbolKeySession(d, r, c) },
        ChallengeType.RUNNING_TOTAL to ChallengeFactory { d, r, c -> RunningTotalSession(d, r, c) },
        ChallengeType.LADDER_PATH to ChallengeFactory { d, r, c -> LadderPathSession(d, r, c) },
        ChallengeType.CROWD_COUNT to ChallengeFactory { d, r, c -> CrowdCountSession(d, r, c) },
        ChallengeType.COMPASS_TURN to ChallengeFactory { d, r, c -> CompassTurnSession(d, r, c) },
        ChallengeType.TIME_JUMP to ChallengeFactory { d, r, c -> TimeJumpSession(d, r, c) },
        ChallengeType.HIDE_SEEK to ChallengeFactory { d, r, c -> HideSeekSession(d, r, c) },
        ChallengeType.ARROW_MAZE to ChallengeFactory { d, r, c -> ArrowMazeSession(d, r, c) },
        ChallengeType.NEWCOMER to ChallengeFactory { d, r, c -> NewcomerSession(d, r, c) },
    ) + batch01Factories + batch02Factories + batch03Factories + batch04Factories + batch05Factories +
        batch06Factories + batch07Factories + batch08Factories + batch09Factories + batch10Factories

    fun create(type: ChallengeType, difficulty: Int, random: Random, clock: Clock): ChallengeSession =
        factories.getValue(type).create(difficulty.coerceIn(MIN_DIFFICULTY, MAX_DIFFICULTY), random, clock)
}
