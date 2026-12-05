package com.microchallenge.core.challenges.batches

import com.microchallenge.core.challenges.ChallengeFactory
import com.microchallenge.core.challenges.games.PixelCluesSession
import com.microchallenge.core.model.ChallengeType

/**
 * Factories for the games added in batch 05. Each batch owns its own file, so batches
 * built in parallel never edit the same lines of [com.microchallenge.core.challenges.ChallengeRegistry].
 * Add one line per game, e.g. `ChallengeType.X to ChallengeFactory { d, r, c -> XSession(d, r, c) },`.
 */
internal val batch05Factories: Map<ChallengeType, ChallengeFactory> = mapOf(
    ChallengeType.PIXEL_CLUES to ChallengeFactory { d, r, c -> PixelCluesSession(d, r, c) },
)
