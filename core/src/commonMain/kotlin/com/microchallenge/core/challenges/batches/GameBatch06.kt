package com.microchallenge.core.challenges.batches

import com.microchallenge.core.challenges.ChallengeFactory
import com.microchallenge.core.challenges.games.LampLightSession
import com.microchallenge.core.challenges.games.CampSiteSession
import com.microchallenge.core.challenges.games.FenceLoopSession
import com.microchallenge.core.challenges.games.KnightTrailSession
import com.microchallenge.core.challenges.games.PegHopSession
import com.microchallenge.core.challenges.games.ShapeFitSession
import com.microchallenge.core.challenges.games.SeaIslesSession
import com.microchallenge.core.challenges.games.ShadeOutSession
import com.microchallenge.core.challenges.games.IceSlideSession
import com.microchallenge.core.challenges.games.FairSplitSession
import com.microchallenge.core.model.ChallengeType

/**
 * Factories for the games added in batch 06. Each batch owns its own file, so batches
 * built in parallel never edit the same lines of [com.microchallenge.core.challenges.ChallengeRegistry].
 * Add one line per game, e.g. `ChallengeType.X to ChallengeFactory { d, r, c -> XSession(d, r, c) },`.
 */
internal val batch06Factories: Map<ChallengeType, ChallengeFactory> = mapOf(
    ChallengeType.LAMP_LIGHT to ChallengeFactory { d, r, c -> LampLightSession(d, r, c) },
    ChallengeType.CAMP_SITE to ChallengeFactory { d, r, c -> CampSiteSession(d, r, c) },
    ChallengeType.FENCE_LOOP to ChallengeFactory { d, r, c -> FenceLoopSession(d, r, c) },
    ChallengeType.KNIGHT_TRAIL to ChallengeFactory { d, r, c -> KnightTrailSession(d, r, c) },
    ChallengeType.PEG_HOP to ChallengeFactory { d, r, c -> PegHopSession(d, r, c) },
    ChallengeType.SHAPE_FIT to ChallengeFactory { d, r, c -> ShapeFitSession(d, r, c) },
    ChallengeType.SEA_AND_ISLES to ChallengeFactory { d, r, c -> SeaIslesSession(d, r, c) },
    ChallengeType.SHADE_OUT to ChallengeFactory { d, r, c -> ShadeOutSession(d, r, c) },
    ChallengeType.ICE_SLIDE to ChallengeFactory { d, r, c -> IceSlideSession(d, r, c) },
    ChallengeType.FAIR_SPLIT to ChallengeFactory { d, r, c -> FairSplitSession(d, r, c) },
)
