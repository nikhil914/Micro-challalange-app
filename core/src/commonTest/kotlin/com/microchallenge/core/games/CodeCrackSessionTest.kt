package com.microchallenge.core.games

import com.microchallenge.core.challenges.games.CodeCrackSession
import com.microchallenge.core.engine.FakeClock
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CodeCrackSessionTest {
    @Test fun pegsCountExactAndPartial() {
        val s = CodeCrackSession(1, Random(5), FakeClock())
        val code = List(s.length) { s.codeAt(it) }
        assertEquals(s.length, s.score(code).exact)
        val rotated = code.drop(1) + code.first()
        val g = s.score(rotated)
        assertEquals(0, g.exact)
        assertEquals(s.length, g.partial)
    }

    @Test fun guessingTheCodeSolves() {
        val s = CodeCrackSession(7, Random(9), FakeClock())
        assertNull(s.submit())
        repeat(s.length) { s.put((s.codeAt(0) + 1) % s.symbolCount) }
        val first = s.submit()!!
        assertTrue(first.exact < s.length || s.solved)
        repeat(s.length) { s.put(s.codeAt(it)) }
        s.submit()
        assertTrue(s.solved)
        assertEquals(2, s.moves)
        assertTrue(s.finish().score > 500)
    }

    @Test fun hintsLockSlots() {
        val s = CodeCrackSession(9, Random(2), FakeClock())
        while (s.canHint) s.hint()
        assertEquals(s.length - 1, s.hintsUsed)
        val open = (0 until s.length).first { !s.isRevealed(it) }
        s.put(s.codeAt(open))
        s.submit()
        assertTrue(s.solved)
    }
}
