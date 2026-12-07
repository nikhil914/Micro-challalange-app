package com.microchallenge.core.challenges.batches

import com.microchallenge.core.challenges.ChallengeFactory
import com.microchallenge.core.challenges.games.TrainSwitchSession
import com.microchallenge.core.challenges.games.SkyControlSession
import com.microchallenge.core.challenges.games.DominoChainSession
import com.microchallenge.core.challenges.games.BusyDaySession
import com.microchallenge.core.challenges.games.CityMapSession
import com.microchallenge.core.challenges.games.CipherShiftSession
import com.microchallenge.core.challenges.games.PriceMemorySession
import com.microchallenge.core.challenges.games.RecipeScaleSession
import com.microchallenge.core.challenges.games.SumPyramidSession
import com.microchallenge.core.challenges.games.SuspectLineupSession
import com.microchallenge.core.model.ChallengeType

/**
 * Factories for the games added in batch 07. Each batch owns its own file, so batches
 * built in parallel never edit the same lines of [com.microchallenge.core.challenges.ChallengeRegistry].
 * Add one line per game, e.g. `ChallengeType.X to ChallengeFactory { d, r, c -> XSession(d, r, c) },`.
 */
internal val batch07Factories: Map<ChallengeType, ChallengeFactory> = mapOf(
    ChallengeType.TRAIN_SWITCH to ChallengeFactory { d, r, c -> TrainSwitchSession(d, r, c) },
    ChallengeType.SKY_CONTROL to ChallengeFactory { d, r, c -> SkyControlSession(d, r, c) },
    ChallengeType.DOMINO_CHAIN to ChallengeFactory { d, r, c -> DominoChainSession(d, r, c) },
    ChallengeType.BUSY_DAY to ChallengeFactory { d, r, c -> BusyDaySession(d, r, c) },
    ChallengeType.CITY_MAP to ChallengeFactory { d, r, c -> CityMapSession(d, r, c) },
    ChallengeType.CIPHER_SHIFT to ChallengeFactory { d, r, c -> CipherShiftSession(d, r, c) },
    ChallengeType.PRICE_MEMORY to ChallengeFactory { d, r, c -> PriceMemorySession(d, r, c) },
    ChallengeType.RECIPE_SCALE to ChallengeFactory { d, r, c -> RecipeScaleSession(d, r, c) },
    ChallengeType.SUM_PYRAMID to ChallengeFactory { d, r, c -> SumPyramidSession(d, r, c) },
    ChallengeType.SUSPECT_LINEUP to ChallengeFactory { d, r, c -> SuspectLineupSession(d, r, c) },
)
