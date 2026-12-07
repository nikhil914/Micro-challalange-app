package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.Action10Sim
import com.microchallenge.core.challenges.games.BalanceBeamSession
import com.microchallenge.core.challenges.games.BubbleRiseSession
import com.microchallenge.core.challenges.games.ColorMixShotSession
import com.microchallenge.core.challenges.games.EchoBatSession
import com.microchallenge.core.challenges.games.EclipseSession
import com.microchallenge.core.challenges.games.KiteFlyerSession
import com.microchallenge.core.challenges.games.ParticleSortSession
import com.microchallenge.core.challenges.games.PlanetSlingSession
import com.microchallenge.core.challenges.games.SoftLandingSession
import com.microchallenge.core.challenges.games.WaveRiderSession
import com.microchallenge.core.engine.FakeClock
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ActionGames10Test {

    private fun <S : Action10Sim> play(make: (FakeClock) -> S, bot: (S) -> Unit): S {
        val clock = FakeClock()
        val s = make(clock)
        while (clock.mono < s.type.durationMs) {
            s.advance()
            bot(s)
            clock.advance(16)
        }
        assertTrue(s.finish().score >= 0)
        return s
    }

    @Test fun balanceBotKeepsItLevel() {
        val s = play({ BalanceBeamSession(4, Random(1), it) }) { s ->
            // Drop each weight where it cancels the current torque best.
            val tq = s.torque()
            val pos = (-tq / s.next).coerceIn(-1f, 1f)
            if (s.ticks % 90 == 0) s.drop(s.pivotX + pos * s.half)
        }
        assertEquals(0, s.bad)
        assertTrue(s.good >= 20, "${s.good}")
    }

    @Test fun balanceTipsWhenLopsided() {
        val s = play({ BalanceBeamSession(4, Random(1), it) }) { s -> if (s.ticks % 60 == 0) s.drop(s.pivotX + s.half) }
        assertTrue(s.bad >= 3)
    }

    @Test fun slingBotFindsShots() {
        val s = play({ PlanetSlingSession(5, Random(2), it) }) { s ->
            if (!s.flying && s.ticks % 30 == 0) {
                // Search launch angles with the aiming preview.
                val best = (0 until 160).map { i -> -0.1f - i * (2.94f / 160f) }.firstOrNull { a ->
                    val ax = s.launchX + cos(a) * 300f
                    val ay = s.launchY + sin(a) * 300f
                    val path = s.preview(ax, ay, 4.5f, 1)
                    val hitAt = path.indexOfFirst { hypot(it.first - s.targetX, it.second - s.targetY) < s.targetR * 0.7f }
                    hitAt >= 0 && path.take(hitAt).none { p -> s.planets.any { hypot(p.first - it.first, p.second - it.second) < it.third + 5f } || p.first !in -90f..1090f || p.second !in -140f..1590f }
                }
                if (best != null) s.aim(s.launchX + cos(best) * 300f, s.launchY + sin(best) * 300f)
                else s.aim(s.launchX, s.launchY - 300f)
            }
        }
        assertTrue(s.good >= 4, "${s.good} ${s.bad}")
    }

    @Test fun bubbleBotFollowsGaps() {
        val s = play({ BubbleRiseSession(3, Random(3), it) }) { s ->
            val row = s.rows.filter { !it.done && it.y < s.y }.maxByOrNull { it.y } ?: return@play
            if (s.ticks % 8 == 0 && abs(row.gapX - s.x) > 40f && abs(s.vx) < 150f) s.puff(if (row.gapX > s.x) s.x - 10f else s.x + 10f)
        }
        assertTrue(s.good > s.bad * 3, "${s.good} ${s.bad}")
    }

    @Test fun kiteBotStaysUp() {
        val s = play({ KiteFlyerSession(3, Random(4), it) }) { s ->
            if (s.strain < 0.75f && s.height < 0.85f) s.press() else s.release()
        }
        assertTrue(s.good >= 20, "${s.good} ${s.bad}")
        assertTrue(s.bad <= 2, "${s.good} ${s.bad}")
    }

    @Test fun sortBotSorts() {
        for (d in listOf(1, 8)) {
            val s = play({ ParticleSortSession(d, Random(5), it) }) { s ->
                val g = s.grains.filter { it.lane < 0 }.maxByOrNull { it.y } ?: return@play
                val want = s.jarColors.indexOf(g.color)
                if (want != s.chute) s.tap(if (want < s.chute) 0f else 1000f)
            }
            assertTrue(s.good > s.bad * 8, "d=$d ${s.good} ${s.bad}")
        }
    }

    @Test fun eclipseBotTapsAtLineUp() {
        val s = play({ EclipseSession(6, Random(6), it) }) { s -> if (s.spread() < s.tolerance * 0.5f) s.tap() }
        assertTrue(s.good >= 8, "${s.good}")
        assertEquals(0, s.bad)
    }

    @Test fun waveBotJumps() {
        val s = play({ WaveRiderSession(3, Random(7), it) }) { s ->
            val sl = s.ground(s.x + 5f) - s.ground(s.x)
            if (sl > 0f) s.press() else s.release()
        }
        assertTrue(s.good >= 3, "${s.good} ${s.bad}")
    }

    @Test fun batBotFliesTheMiddle() {
        val s = play({ EchoBatSession(5, Random(8), it) }) { s ->
            val ahead = s.x + 60f
            s.steer((s.ceiling(ahead) + s.floor(ahead)) / 2)
        }
        assertEquals(0, s.bad)
        assertTrue(s.good >= 20)
    }

    @Test fun landerBotLandsSoftly() {
        val s = play({ SoftLandingSession(3, Random(9), it) }) { s ->
            val h = s.groundY - s.y
            val want = 60f + h * 0.35f
            if (s.vy > want || abs(s.x - s.padX) > 50f && s.vy > -20f) s.press(s.padX) else s.release()
            s.move(s.padX)
        }
        assertTrue(s.good > s.bad, "${s.good} ${s.bad}")
    }

    @Test fun mixShotBotMatchesColours() {
        val s = play({ ColorMixShotSession(3, Random(10), it) }) { s ->
            if (s.blobs.isNotEmpty() || s.ticks % 20 != 0) return@play
            val t = s.targets.firstOrNull { it.x in 150f..850f } ?: return@play
            val pair = when (t.color) { 0 -> 0 to 0; 1 -> 1 to 1; 2 -> 2 to 2; 3 -> 0 to 1; 4 -> 1 to 2; else -> 0 to 2 }
            s.tap(s.buttonX(pair.first), s.buttonY)
            s.tap(s.buttonX(pair.second), s.buttonY)
            s.tap(t.x + t.speed * 0.7f, t.y)
        }
        assertTrue(s.good > s.bad, "${s.good} ${s.bad}")
        assertEquals(5, ColorMixShotSession.mix(0, 2))
        assertEquals(4, ColorMixShotSession.mix(2, 1))
    }
}
