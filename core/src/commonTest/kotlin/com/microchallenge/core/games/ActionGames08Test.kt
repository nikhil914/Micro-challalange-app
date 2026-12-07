package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.Action08Sim
import com.microchallenge.core.challenges.games.CometWeaveSession
import com.microchallenge.core.challenges.games.KeepUpSession
import com.microchallenge.core.challenges.games.MagnetRunSession
import com.microchallenge.core.challenges.games.OrbitHopSession
import com.microchallenge.core.challenges.games.PendulumDropSession
import com.microchallenge.core.challenges.games.RipplePondSession
import com.microchallenge.core.challenges.games.RopeSwingSession
import com.microchallenge.core.challenges.games.SparkChainSession
import com.microchallenge.core.challenges.games.SpinLockSession
import com.microchallenge.core.challenges.games.ThermalGlideSession
import com.microchallenge.core.engine.FakeClock
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ActionGames08Test {

    /** Runs [s] to the end in 16 ms frames, calling [bot] before each frame. */
    private fun <S : Action08Sim> play(make: (FakeClock) -> S, bot: (S) -> Unit): S {
        val clock = FakeClock()
        val s = make(clock)
        while (clock.mono < s.type.durationMs) {
            s.advance()
            bot(s)
            clock.advance(16)
        }
        val r = s.finish()
        assertTrue(r.score >= 0)
        return s
    }

    private fun angleGap(a: Float, b: Float): Float {
        var d = (a - b) % (2f * PI.toFloat())
        if (d > PI) d -= 2f * PI.toFloat()
        if (d < -PI) d += 2f * PI.toFloat()
        return abs(d)
    }

    @Test fun orbitHopBotClimbs() {
        for (d in listOf(1, 5, 10)) {
            val s = play({ OrbitHopSession(d, Random(d.toLong()), it) }) { s ->
                if (s.on >= 0) {
                    val t = s.planets[s.on + 1]
                    if (angleGap(s.shipAngle(), atan2(t.y - s.shipY, t.x - s.shipX)) < 0.08f) s.tap()
                }
            }
            assertTrue(s.good >= 4, "d=$d hops=${s.good} lost=${s.bad}")
        }
    }

    @Test fun cometCollectsWhenWeaving() {
        val s = play({ CometWeaveSession(3, Random(4), it) }) { s ->
            val dust = s.spots.filter { it.dust && !it.taken && it.y < s.y }.maxByOrNull { it.y }
            if (dust != null && abs(dust.x - s.x) > 60f) s.press() else s.release()
        }
        assertTrue(s.good + s.bad > 5, "${s.good} ${s.bad}")
    }

    @Test fun pendulumDropsLandSomewhere() {
        val s = play({ PendulumDropSession(4, Random(2), it) }) { s ->
            val (x, t) = s.preview()
            if (s.hanging && s.boats.any { abs(it.x + it.speed * t - x) < it.width * 0.3f }) s.tap()
        }
        assertTrue(s.good + s.bad >= 10, "${s.good} ${s.bad}")
        assertTrue(s.good >= 3, "${s.good} ${s.bad}")
    }

    @Test fun keepUpBotNeverDrops() {
        val s = play({ KeepUpSession(1, Random(1), it) }) { s ->
            for (b in s.balls) if (b.away <= 0f && b.y > 1150f && b.vy > 0f) s.tap(b.x, b.y)
        }
        assertEquals(0, s.bad)
        assertTrue(s.good > 20)
    }

    @Test fun ripplesPushLeaves() {
        val clock = FakeClock()
        val s = RipplePondSession(2, Random(3), clock)
        val l = s.leaves.first()
        val before = abs(l.vx) + abs(l.vy)
        s.tap(l.x + 60f, l.y)
        clock.advance(300); s.advance()
        assertTrue(abs(l.vx) + abs(l.vy) > before + 50f)
        val p = play({ RipplePondSession(5, Random(5), it) }) { r ->
            if (r.ticks % 40 == 0) r.leaves.firstOrNull()?.let { leaf ->
                val pad = r.pads.minBy { (it.first - leaf.x) * (it.first - leaf.x) + (it.second - leaf.y) * (it.second - leaf.y) }
                val dx = leaf.x - pad.first
                val dy = leaf.y - pad.second
                val d = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
                r.tap(leaf.x + dx / d * 70f, leaf.y + dy / d * 70f)
            }
        }
        assertTrue(p.good >= 2, "${p.good} ${p.bad}")
    }

    @Test fun magnetBotPassesGates() {
        val s = play({ MagnetRunSession(1, Random(6), it) }) { s ->
            val g = s.gates.filter { !it.done && it.y < s.y }.maxByOrNull { it.y } ?: return@play
            val wantPull = when {
                g.gapX == 500f -> true
                (g.gapX < 500f) == (s.x < 500f) -> false
                else -> abs(s.x - 500f) > 30f // swing back across the middle first
            }
            if (s.pull != wantPull) s.flip()
        }
        assertTrue(s.good > s.bad, "${s.good} ${s.bad}")
    }

    @Test fun glideBotGetsFeathers() {
        val s = play({ ThermalGlideSession(2, Random(7), it) }) { s ->
            val f = s.things.filter { it.dust && !it.taken && it.x > s.x }.minByOrNull { it.x }
            if ((f?.y ?: 700f) < s.y) s.press() else s.release()
        }
        assertTrue(s.good > 8, "${s.good} ${s.bad}")
    }

    @Test fun spinLockBotOpensLocks() {
        for (d in listOf(1, 10)) {
            val s = play({ SpinLockSession(d, Random(d.toLong()), it) }) { s ->
                val i = s.active
                if (i >= 0 && s.openFor <= 0f && abs(s.offPin(i)) < s.tolerance / 2) s.tap()
            }
            assertTrue(s.opened >= 3, "d=$d opened=${s.opened}")
            assertEquals(0, s.bad)
        }
    }

    @Test fun sparkChainsGrow() {
        val s = play({ SparkChainSession(3, Random(8), it) }) { s ->
            if (s.spark == null && s.ticks % 30 == 0) {
                // Aim at the orb with the most neighbours.
                val o = s.orbs.maxBy { a -> s.orbs.count { b -> abs(a.x - b.x) + abs(a.y - b.y) < 200f } }
                s.tap(o.x, o.y)
            }
        }
        assertTrue(s.fields >= 5)
        assertTrue(s.good > 15, "${s.good} in ${s.fields}")
    }

    @Test fun ropeBotSwingsForward() {
        val s = play({ RopeSwingSession(2, Random(9), it) }) { s ->
            if (s.holding >= 0) {
                val (ax, _) = s.anchors[s.holding]
                if (s.x > ax + 60f && s.vx > 0f && s.vy < -150f) s.tap()
            } else {
                val next = s.anchors.firstOrNull { it.first > s.x + 60f }
                if (next != null && kotlin.math.hypot(next.first - s.x, next.second - s.y) < s.reach * 0.9f) s.tap()
            }
        }
        assertTrue(s.good >= 3, "${s.good} ${s.bad}")
    }

    @Test fun runsAreDeterministic() {
        fun run(): Pair<Int, Int> {
            val s = play({ PendulumDropSession(6, Random(11), it) }) { s -> if (s.ticks % 50 == 0) s.tap() }
            return s.good to s.bad
        }
        assertEquals(run(), run())
    }
}
