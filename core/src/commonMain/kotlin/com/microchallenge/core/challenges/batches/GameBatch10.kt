package com.microchallenge.core.challenges.batches

import com.microchallenge.core.challenges.ChallengeFactory
import com.microchallenge.core.challenges.games.BalanceBeamSession
import com.microchallenge.core.challenges.games.PlanetSlingSession
import com.microchallenge.core.challenges.games.BubbleRiseSession
import com.microchallenge.core.challenges.games.KiteFlyerSession
import com.microchallenge.core.challenges.games.ParticleSortSession
import com.microchallenge.core.challenges.games.EclipseSession
import com.microchallenge.core.challenges.games.WaveRiderSession
import com.microchallenge.core.challenges.games.EchoBatSession
import com.microchallenge.core.challenges.games.SoftLandingSession
import com.microchallenge.core.challenges.games.ColorMixShotSession
import com.microchallenge.core.model.ChallengeType

/**
 * Factories for the games added in batch 10. Each batch owns its own file, so batches
 * built in parallel never edit the same lines of [com.microchallenge.core.challenges.ChallengeRegistry].
 * Add one line per game, e.g. `ChallengeType.X to ChallengeFactory { d, r, c -> XSession(d, r, c) },`.
 */
internal val batch10Factories: Map<ChallengeType, ChallengeFactory> = mapOf(
    ChallengeType.BALANCE_BEAM to ChallengeFactory { d, r, c -> BalanceBeamSession(d, r, c) },
    ChallengeType.PLANET_SLING to ChallengeFactory { d, r, c -> PlanetSlingSession(d, r, c) },
    ChallengeType.BUBBLE_RISE to ChallengeFactory { d, r, c -> BubbleRiseSession(d, r, c) },
    ChallengeType.KITE_FLYER to ChallengeFactory { d, r, c -> KiteFlyerSession(d, r, c) },
    ChallengeType.PARTICLE_SORT to ChallengeFactory { d, r, c -> ParticleSortSession(d, r, c) },
    ChallengeType.ECLIPSE to ChallengeFactory { d, r, c -> EclipseSession(d, r, c) },
    ChallengeType.WAVE_RIDER to ChallengeFactory { d, r, c -> WaveRiderSession(d, r, c) },
    ChallengeType.ECHO_BAT to ChallengeFactory { d, r, c -> EchoBatSession(d, r, c) },
    ChallengeType.SOFT_LANDING to ChallengeFactory { d, r, c -> SoftLandingSession(d, r, c) },
    ChallengeType.COLOR_MIX_SHOT to ChallengeFactory { d, r, c -> ColorMixShotSession(d, r, c) },
)
