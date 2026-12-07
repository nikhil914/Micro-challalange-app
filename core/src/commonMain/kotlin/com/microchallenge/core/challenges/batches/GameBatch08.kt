package com.microchallenge.core.challenges.batches

import com.microchallenge.core.challenges.ChallengeFactory
import com.microchallenge.core.challenges.games.OrbitHopSession
import com.microchallenge.core.challenges.games.CometWeaveSession
import com.microchallenge.core.challenges.games.PendulumDropSession
import com.microchallenge.core.challenges.games.KeepUpSession
import com.microchallenge.core.challenges.games.RipplePondSession
import com.microchallenge.core.challenges.games.MagnetRunSession
import com.microchallenge.core.challenges.games.ThermalGlideSession
import com.microchallenge.core.challenges.games.SpinLockSession
import com.microchallenge.core.challenges.games.SparkChainSession
import com.microchallenge.core.challenges.games.RopeSwingSession
import com.microchallenge.core.model.ChallengeType

/**
 * Factories for the games added in batch 08. Each batch owns its own file, so batches
 * built in parallel never edit the same lines of [com.microchallenge.core.challenges.ChallengeRegistry].
 * Add one line per game, e.g. `ChallengeType.X to ChallengeFactory { d, r, c -> XSession(d, r, c) },`.
 */
internal val batch08Factories: Map<ChallengeType, ChallengeFactory> = mapOf(
    ChallengeType.ORBIT_HOP to ChallengeFactory { d, r, c -> OrbitHopSession(d, r, c) },
    ChallengeType.COMET_WEAVE to ChallengeFactory { d, r, c -> CometWeaveSession(d, r, c) },
    ChallengeType.PENDULUM_DROP to ChallengeFactory { d, r, c -> PendulumDropSession(d, r, c) },
    ChallengeType.KEEP_UP to ChallengeFactory { d, r, c -> KeepUpSession(d, r, c) },
    ChallengeType.RIPPLE_POND to ChallengeFactory { d, r, c -> RipplePondSession(d, r, c) },
    ChallengeType.MAGNET_RUN to ChallengeFactory { d, r, c -> MagnetRunSession(d, r, c) },
    ChallengeType.THERMAL_GLIDE to ChallengeFactory { d, r, c -> ThermalGlideSession(d, r, c) },
    ChallengeType.SPIN_LOCK to ChallengeFactory { d, r, c -> SpinLockSession(d, r, c) },
    ChallengeType.SPARK_CHAIN to ChallengeFactory { d, r, c -> SparkChainSession(d, r, c) },
    ChallengeType.ROPE_SWING to ChallengeFactory { d, r, c -> RopeSwingSession(d, r, c) },
)
