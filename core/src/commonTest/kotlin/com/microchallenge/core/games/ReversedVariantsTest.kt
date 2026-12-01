package com.microchallenge.core.games

import com.microchallenge.core.challenges.ChallengeRegistry
import com.microchallenge.core.challenges.games.NumberMemorySession
import com.microchallenge.core.challenges.games.SequenceMemorySession
import com.microchallenge.core.model.ChallengeType
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.CHALLENGE_DURATION_MS
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.Test

class ReversedVariantsTest {

    @Test
    fun backwardDigitsWantsTheReverse() {
        val clock = FakeClock()
        val s = ChallengeRegistry.create(ChallengeType.BACKWARD_DIGITS, 4, Random(3), clock) as NumberMemorySession
        assertEquals(ChallengeType.BACKWARD_DIGITS, s.type)
        assertTrue(s.reversed)
        assertEquals(s.digits.reversed(), s.answer)
        clock.mono = s.showMs
        assertEquals(s.length, s.submit(s.answer))
        assertTrue(s.finish().detail.startsWith("Perfect"))
        val plain = NumberMemorySession(4, Random(3), FakeClock())
        assertEquals(plain.digits, plain.answer)
        assertEquals(plain.showMs + 1000, s.showMs)
    }

    @Test
    fun reverseRecallWantsTheReverse() {
        val clock = FakeClock()
        val s = ChallengeRegistry.create(ChallengeType.REVERSE_RECALL, 3, Random(5), clock) as SequenceMemorySession
        assertEquals(ChallengeType.REVERSE_RECALL, s.type)
        clock.mono = s.playbackEndMs
        for (t in s.sequence.reversed()) s.tap(t)
        assertTrue(s.isComplete)
        assertEquals(s.sequence.size, s.finish().correct)
    }
}
