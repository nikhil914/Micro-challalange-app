package com.microchallenge.core.challenges.batches

import com.microchallenge.core.challenges.ChallengeFactory
import com.microchallenge.core.challenges.games.PixelCluesSession
import com.microchallenge.core.challenges.games.IslandBridgesSession
import com.microchallenge.core.challenges.games.BeamBounceSession
import com.microchallenge.core.challenges.games.SumCagesSession
import com.microchallenge.core.challenges.games.GridlockExitSession
import com.microchallenge.core.model.ChallengeType

/**
 * Factories for the games added in batch 05. Each batch owns its own file, so batches
 * built in parallel never edit the same lines of [com.microchallenge.core.challenges.ChallengeRegistry].
 * Add one line per game, e.g. `ChallengeType.X to ChallengeFactory { d, r, c -> XSession(d, r, c) },`.
 */
internal val batch05Factories: Map<ChallengeType, ChallengeFactory> = mapOf(
    ChallengeType.PIXEL_CLUES to ChallengeFactory { d, r, c -> PixelCluesSession(d, r, c) },
    ChallengeType.ISLAND_BRIDGES to ChallengeFactory { d, r, c -> IslandBridgesSession(d, r, c) },
    ChallengeType.BEAM_BOUNCE to ChallengeFactory { d, r, c -> BeamBounceSession(d, r, c) },
    ChallengeType.SUM_CAGES to ChallengeFactory { d, r, c -> SumCagesSession(d, r, c) },
    ChallengeType.GRIDLOCK_EXIT to ChallengeFactory { d, r, c -> GridlockExitSession(d, r, c) },
)
