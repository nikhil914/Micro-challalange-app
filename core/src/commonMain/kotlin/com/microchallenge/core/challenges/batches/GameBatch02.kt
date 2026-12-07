package com.microchallenge.core.challenges.batches

import com.microchallenge.core.challenges.ChallengeFactory
import com.microchallenge.core.challenges.games.TwinFlashSession
import com.microchallenge.core.challenges.games.SwipeSortSession
import com.microchallenge.core.challenges.games.TargetSeekSession
import com.microchallenge.core.challenges.games.EdgeWatchSession
import com.microchallenge.core.challenges.games.ShadowMatchSession
import com.microchallenge.core.challenges.games.BigOrBoldSession
import com.microchallenge.core.challenges.games.TrueLengthSession
import com.microchallenge.core.challenges.games.MidpointSession
import com.microchallenge.core.challenges.games.AngleEyeSession
import com.microchallenge.core.challenges.games.BiggerSliceSession
import com.microchallenge.core.model.ChallengeType

/**
 * Factories for the games added in batch 02. Each batch owns its own file, so batches
 * built in parallel never edit the same lines of [com.microchallenge.core.challenges.ChallengeRegistry].
 * Add one line per game, e.g. `ChallengeType.X to ChallengeFactory { d, r, c -> XSession(d, r, c) },`.
 */
internal val batch02Factories: Map<ChallengeType, ChallengeFactory> = mapOf(
    ChallengeType.TWIN_FLASH to ChallengeFactory { d, r, c -> TwinFlashSession(d, r, c) },
    ChallengeType.SWIPE_SORT to ChallengeFactory { d, r, c -> SwipeSortSession(d, r, c) },
    ChallengeType.TARGET_SEEK to ChallengeFactory { d, r, c -> TargetSeekSession(d, r, c) },
    ChallengeType.EDGE_WATCH to ChallengeFactory { d, r, c -> EdgeWatchSession(d, r, c) },
    ChallengeType.SHADOW_MATCH to ChallengeFactory { d, r, c -> ShadowMatchSession(d, r, c) },
    ChallengeType.BIG_OR_BOLD to ChallengeFactory { d, r, c -> BigOrBoldSession(d, r, c) },
    ChallengeType.TRUE_LENGTH to ChallengeFactory { d, r, c -> TrueLengthSession(d, r, c) },
    ChallengeType.MIDPOINT to ChallengeFactory { d, r, c -> MidpointSession(d, r, c) },
    ChallengeType.ANGLE_EYE to ChallengeFactory { d, r, c -> AngleEyeSession(d, r, c) },
    ChallengeType.BIGGER_SLICE to ChallengeFactory { d, r, c -> BiggerSliceSession(d, r, c) },
)
