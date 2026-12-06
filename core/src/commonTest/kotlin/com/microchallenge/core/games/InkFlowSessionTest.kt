package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.InkFlowSession
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class InkFlowSessionTest {

    @Test
    fun dropsFallPastAnEmptyPage() {
        val clock = FakeClock()
        val s = InkFlowSession(3, Random(1), clock)
        assertEquals(ChallengeType.INK_FLOW, s.type)
        clock.mono = s.type.durationMs
        val r = s.finish()
        assertEquals(0, s.caught)
        assertTrue(s.missed > 10)
        assertEquals(0, r.score)
    }

    @Test
    fun aDropAboveTheCupIsCaught() {
        val clock = FakeClock()
        val s = InkFlowSession(1, Random(2), clock)
        s.drops += InkFlowSession.Drop(s.cupX, InkFlowSession.CUP_TOP - 40f)
        clock.advance(600)
        s.advance()
        assertTrue(s.caught >= 1)
        assertTrue(s.fxEvents.any { it.kind == InkFlowSession.FX_CATCH })
    }

    @Test
    fun dropsRollDownASlopedLine() {
        val clock = FakeClock()
        val s = InkFlowSession(1, Random(3), clock)
        s.startStroke(200f, 600f)
        for (i in 1..20) s.extendStroke(200f + i * 20f, 600f + i * 10f)
        s.endStroke()
        assertEquals(1, s.strokes.size)
        assertTrue(s.inkUsed > 300f)
        val d = InkFlowSession.Drop(260f, 560f)
        s.drops.clear()
        s.drops += d
        clock.advance(400)
        s.advance()
        // It lands on the line and slides right and down along it.
        assertTrue(d.x > 270f, "x ${d.x}")
        assertTrue(d.vx > 0f)
    }

    @Test
    fun linesFadeAndInkIsLimited() {
        val clock = FakeClock()
        val s = InkFlowSession(5, Random(4), clock)
        s.startStroke(0f, 300f)
        for (i in 1..200) s.extendStroke((i * 20f) % 1000f, 300f + i * 5f)
        assertTrue(s.inkUsed <= s.inkBudget + 1f)
        s.endStroke()
        clock.advance(5_000)
        s.advance()
        assertTrue(s.strokes.isEmpty())
    }
}
