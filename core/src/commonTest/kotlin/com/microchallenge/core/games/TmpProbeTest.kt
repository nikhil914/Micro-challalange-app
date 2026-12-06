package com.microchallenge.core.games
import com.microchallenge.core.challenges.ChallengeRegistry
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random
import kotlin.test.Test
class TmpProbeTest {
    @Test fun probe() {
        val names = listOf("INK_FLOW","MARBLE_TRACK","LANTERN_DRIFT","FISH_SCHOOL","SHAPE_SHIFTER","LIGHTHOUSE","FIREFLY_JAR","FLIP_RUNNER","SNOWBALL","HOOP_TOSS")
        for (n in names) for (d in listOf(1,5,10)) {
            val t = ChallengeType.valueOf(n); val c = FakeClock()
            val s = ChallengeRegistry.create(t, d, Random(d.toLong()), c)
            c.mono = t.durationMs
            val r = s.finish()
            println("PROBE $n d$d score=${r.score} perf=${r.performance} ${r.detail}")
        }
    }
}
