package com.microchallenge.core

import com.microchallenge.core.engine.ReviewGate
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReviewGateTest {
    private fun ask(
        asked: Boolean = false,
        plays: Int = 12,
        score: Int = 750,
        isBest: Boolean = false,
        previousBest: Int = 0,
        rankedUp: Boolean = false,
        milestone: Int = 0,
    ) = ReviewGate.shouldAsk(asked, plays, score, isBest, previousBest, rankedUp, milestone)

    @Test fun asksAfterAGoodWinOnceEnoughPlays() {
        assertTrue(ask())
        assertTrue(ask(score = 300, isBest = true, previousBest = 250))
    }

    @Test fun neverAsksTwice() = assertFalse(ask(asked = true))

    @Test fun waitsForEnoughPlays() = assertFalse(ask(plays = ReviewGate.MIN_PLAYS - 1))

    @Test fun skipsOrdinaryResults() {
        assertFalse(ask(score = 400))
        // A first score is always a "best"; it is not a win worth asking about.
        assertFalse(ask(score = 400, isBest = true, previousBest = 0))
    }

    @Test fun leavesOtherCelebrationsAlone() {
        assertFalse(ask(rankedUp = true))
        assertFalse(ask(milestone = 7))
    }
}
