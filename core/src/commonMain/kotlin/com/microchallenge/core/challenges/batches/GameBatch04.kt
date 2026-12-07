package com.microchallenge.core.challenges.batches

import com.microchallenge.core.challenges.ChallengeFactory
import com.microchallenge.core.challenges.games.NumberForgeSession
import com.microchallenge.core.challenges.games.ExactChangeSession
import com.microchallenge.core.challenges.games.ValueLineSession
import com.microchallenge.core.challenges.games.ShortRouteSession
import com.microchallenge.core.challenges.games.DoubleBackSession
import com.microchallenge.core.challenges.games.RoomRecallSession
import com.microchallenge.core.challenges.games.OrderUpSession
import com.microchallenge.core.challenges.games.RebuildSession
import com.microchallenge.core.challenges.games.BalloonBankSession
import com.microchallenge.core.challenges.games.PegPlanSession
import com.microchallenge.core.challenges.games.TruthTellersSession
import com.microchallenge.core.challenges.games.WhoHasWhatSession
import com.microchallenge.core.challenges.games.LogicGatesSession
import com.microchallenge.core.model.ChallengeType

/**
 * Factories for the games added in batch 04. Each batch owns its own file, so batches
 * built in parallel never edit the same lines of [com.microchallenge.core.challenges.ChallengeRegistry].
 * Add one line per game, e.g. `ChallengeType.X to ChallengeFactory { d, r, c -> XSession(d, r, c) },`.
 */
internal val batch04Factories: Map<ChallengeType, ChallengeFactory> = mapOf(
    ChallengeType.NUMBER_FORGE to ChallengeFactory { d, r, c -> NumberForgeSession(d, r, c) },
    ChallengeType.EXACT_CHANGE to ChallengeFactory { d, r, c -> ExactChangeSession(d, r, c) },
    ChallengeType.VALUE_LINE to ChallengeFactory { d, r, c -> ValueLineSession(d, r, c) },
    ChallengeType.SHORT_ROUTE to ChallengeFactory { d, r, c -> ShortRouteSession(d, r, c) },
    ChallengeType.DOUBLE_BACK to ChallengeFactory { d, r, c -> DoubleBackSession(d, r, c) },
    ChallengeType.ROOM_RECALL to ChallengeFactory { d, r, c -> RoomRecallSession(d, r, c) },
    ChallengeType.ORDER_UP to ChallengeFactory { d, r, c -> OrderUpSession(d, r, c) },
    ChallengeType.REBUILD to ChallengeFactory { d, r, c -> RebuildSession(d, r, c) },
    ChallengeType.BALLOON_BANK to ChallengeFactory { d, r, c -> BalloonBankSession(d, r, c) },
    ChallengeType.PEG_PLAN to ChallengeFactory { d, r, c -> PegPlanSession(d, r, c) },
    ChallengeType.TRUTH_TELLERS to ChallengeFactory { d, r, c -> TruthTellersSession(d, r, c) },
    ChallengeType.WHO_HAS_WHAT to ChallengeFactory { d, r, c -> WhoHasWhatSession(d, r, c) },
    ChallengeType.LOGIC_GATES to ChallengeFactory { d, r, c -> LogicGatesSession(d, r, c) },
)
