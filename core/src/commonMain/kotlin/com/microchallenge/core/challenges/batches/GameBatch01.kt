package com.microchallenge.core.challenges.batches

import com.microchallenge.core.challenges.ChallengeFactory
import com.microchallenge.core.challenges.games.GridFillSession
import com.microchallenge.core.challenges.games.ZeroOneSession
import com.microchallenge.core.challenges.games.CodeCrackSession
import com.microchallenge.core.challenges.games.JugPourSession
import com.microchallenge.core.challenges.games.KnightSwapSession
import com.microchallenge.core.challenges.games.PaintSpillSession
import com.microchallenge.core.challenges.games.NumberSnakeSession
import com.microchallenge.core.challenges.games.SkylineSession
import com.microchallenge.core.challenges.games.BoxSplitSession
import com.microchallenge.core.challenges.games.CrownRowsSession
import com.microchallenge.core.model.ChallengeType

/**
 * Factories for the games added in batch 01. Each batch owns its own file, so batches
 * built in parallel never edit the same lines of [com.microchallenge.core.challenges.ChallengeRegistry].
 * Add one line per game, e.g. `ChallengeType.X to ChallengeFactory { d, r, c -> XSession(d, r, c) },`.
 */
internal val batch01Factories: Map<ChallengeType, ChallengeFactory> = mapOf(
    ChallengeType.GRID_FILL to ChallengeFactory { d, r, c -> GridFillSession(d, r, c) },
    ChallengeType.ZERO_ONE to ChallengeFactory { d, r, c -> ZeroOneSession(d, r, c) },
    ChallengeType.CODE_CRACK to ChallengeFactory { d, r, c -> CodeCrackSession(d, r, c) },
    ChallengeType.JUG_POUR to ChallengeFactory { d, r, c -> JugPourSession(d, r, c) },
    ChallengeType.KNIGHT_SWAP to ChallengeFactory { d, r, c -> KnightSwapSession(d, r, c) },
    ChallengeType.PAINT_SPILL to ChallengeFactory { d, r, c -> PaintSpillSession(d, r, c) },
    ChallengeType.NUMBER_SNAKE to ChallengeFactory { d, r, c -> NumberSnakeSession(d, r, c) },
    ChallengeType.SKYLINE to ChallengeFactory { d, r, c -> SkylineSession(d, r, c) },
    ChallengeType.BOX_SPLIT to ChallengeFactory { d, r, c -> BoxSplitSession(d, r, c) },
    ChallengeType.CROWN_ROWS to ChallengeFactory { d, r, c -> CrownRowsSession(d, r, c) },
)
