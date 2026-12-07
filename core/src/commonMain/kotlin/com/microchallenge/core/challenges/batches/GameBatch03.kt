package com.microchallenge.core.challenges.batches

import com.microchallenge.core.challenges.ChallengeFactory
import com.microchallenge.core.challenges.games.CubeFoldSession
import com.microchallenge.core.challenges.games.PaperPunchSession
import com.microchallenge.core.challenges.games.GearTurnSession
import com.microchallenge.core.challenges.games.SeesawSession
import com.microchallenge.core.challenges.games.MatrixGapSession
import com.microchallenge.core.challenges.games.ShellSwapSession
import com.microchallenge.core.challenges.games.DayFinderSession
import com.microchallenge.core.challenges.games.PathRecallSession
import com.microchallenge.core.challenges.games.LinkUpSession
import com.microchallenge.core.challenges.games.WhichFirstSession
import com.microchallenge.core.challenges.games.KeepTrackSession
import com.microchallenge.core.challenges.games.VennSortSession
import com.microchallenge.core.model.ChallengeType

/**
 * Factories for the games added in batch 03. Each batch owns its own file, so batches
 * built in parallel never edit the same lines of [com.microchallenge.core.challenges.ChallengeRegistry].
 * Add one line per game, e.g. `ChallengeType.X to ChallengeFactory { d, r, c -> XSession(d, r, c) },`.
 */
internal val batch03Factories: Map<ChallengeType, ChallengeFactory> = mapOf(
    ChallengeType.CUBE_FOLD to ChallengeFactory { d, r, c -> CubeFoldSession(d, r, c) },
    ChallengeType.PAPER_PUNCH to ChallengeFactory { d, r, c -> PaperPunchSession(d, r, c) },
    ChallengeType.GEAR_TURN to ChallengeFactory { d, r, c -> GearTurnSession(d, r, c) },
    ChallengeType.SEESAW to ChallengeFactory { d, r, c -> SeesawSession(d, r, c) },
    ChallengeType.MATRIX_GAP to ChallengeFactory { d, r, c -> MatrixGapSession(d, r, c) },
    ChallengeType.SHELL_SWAP to ChallengeFactory { d, r, c -> ShellSwapSession(d, r, c) },
    ChallengeType.DAY_FINDER to ChallengeFactory { d, r, c -> DayFinderSession(d, r, c) },
    ChallengeType.PATH_RECALL to ChallengeFactory { d, r, c -> PathRecallSession(d, r, c) },
    ChallengeType.LINK_UP to ChallengeFactory { d, r, c -> LinkUpSession(d, r, c) },
    ChallengeType.WHICH_FIRST to ChallengeFactory { d, r, c -> WhichFirstSession(d, r, c) },
    ChallengeType.KEEP_TRACK to ChallengeFactory { d, r, c -> KeepTrackSession(d, r, c) },
    ChallengeType.VENN_SORT to ChallengeFactory { d, r, c -> VennSortSession(d, r, c) },
)
