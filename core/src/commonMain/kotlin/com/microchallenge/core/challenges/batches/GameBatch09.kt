package com.microchallenge.core.challenges.batches

import com.microchallenge.core.challenges.ChallengeFactory
import com.microchallenge.core.challenges.games.InkFlowSession
import com.microchallenge.core.challenges.games.MarbleTrackSession
import com.microchallenge.core.challenges.games.LanternDriftSession
import com.microchallenge.core.challenges.games.FishSchoolSession
import com.microchallenge.core.challenges.games.ShapeShifterSession
import com.microchallenge.core.challenges.games.LighthouseSession
import com.microchallenge.core.challenges.games.FireflyJarSession
import com.microchallenge.core.challenges.games.FlipRunnerSession
import com.microchallenge.core.challenges.games.SnowballSession
import com.microchallenge.core.challenges.games.HoopTossSession
import com.microchallenge.core.model.ChallengeType

/**
 * Factories for the games added in batch 09. Each batch owns its own file, so batches
 * built in parallel never edit the same lines of [com.microchallenge.core.challenges.ChallengeRegistry].
 * Add one line per game, e.g. `ChallengeType.X to ChallengeFactory { d, r, c -> XSession(d, r, c) },`.
 */
internal val batch09Factories: Map<ChallengeType, ChallengeFactory> = mapOf(
    ChallengeType.INK_FLOW to ChallengeFactory { d, r, c -> InkFlowSession(d, r, c) },
    ChallengeType.MARBLE_TRACK to ChallengeFactory { d, r, c -> MarbleTrackSession(d, r, c) },
    ChallengeType.LANTERN_DRIFT to ChallengeFactory { d, r, c -> LanternDriftSession(d, r, c) },
    ChallengeType.FISH_SCHOOL to ChallengeFactory { d, r, c -> FishSchoolSession(d, r, c) },
    ChallengeType.SHAPE_SHIFTER to ChallengeFactory { d, r, c -> ShapeShifterSession(d, r, c) },
    ChallengeType.LIGHTHOUSE to ChallengeFactory { d, r, c -> LighthouseSession(d, r, c) },
    ChallengeType.FIREFLY_JAR to ChallengeFactory { d, r, c -> FireflyJarSession(d, r, c) },
    ChallengeType.FLIP_RUNNER to ChallengeFactory { d, r, c -> FlipRunnerSession(d, r, c) },
    ChallengeType.SNOWBALL to ChallengeFactory { d, r, c -> SnowballSession(d, r, c) },
    ChallengeType.HOOP_TOSS to ChallengeFactory { d, r, c -> HoopTossSession(d, r, c) },
)
