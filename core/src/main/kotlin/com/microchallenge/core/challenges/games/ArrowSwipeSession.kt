package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/** Swipe directions; the ordinal is the option index. */
enum class SwipeDir { UP, RIGHT, DOWN, LEFT;
    val opposite: SwipeDir get() = entries[(ordinal + 2) % 4]
}

/**
 * One arrow. Swipe the way it points, or the opposite way when [reversed] (drawn as a
 * hollow orange arrow with a "flip" badge, so the cue never relies on color alone).
 * [drift] is where the arrow is drawn off-center on hard levels, to tempt the wrong swipe.
 */
data class ArrowSwipeQuestion(
    val arrow: SwipeDir,
    val reversed: Boolean,
    val drift: SwipeDir?,
) : QuizQuestion {
    val expected: SwipeDir get() = if (reversed) arrow.opposite else arrow
    override val options: List<String> get() = OPTIONS
    override val answerIndex: Int get() = expected.ordinal

    companion object {
        val OPTIONS = SwipeDir.entries.map { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } }
    }
}

/**
 * Arrow Swipe: swipe in the arrow's direction, fast. Flipped arrows mean swipe the
 * opposite way.
 *
 * Difficulty: no flips at levels 1-2, then flips get more common (up to half the arrows);
 * from level 7 arrows are drawn off-center toward a misleading side.
 */
class ArrowSwipeSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : QuizSession<ArrowSwipeQuestion>(difficulty, random, clock) {

    override val type: ChallengeType = ChallengeType.ARROW_SWIPE
    override val pointsPerCorrect: Double = 45.0
    override val pointsPerMistake: Double = 60.0
    override val targetCorrect: Double = 16.0

    /** Chance in percent that an arrow is flipped. */
    val flipPercent: Int = when {
        this.difficulty <= 2 -> 0
        this.difficulty <= 5 -> 25
        this.difficulty <= 8 -> 40
        else -> 50
    }

    private var previous: ArrowSwipeQuestion? = null

    override fun generate(): ArrowSwipeQuestion {
        var q: ArrowSwipeQuestion
        do {
            val arrow = SwipeDir.entries[random.nextInt(4)]
            val reversed = random.nextInt(100) < flipPercent
            val drift = if (difficulty >= 7 && random.nextBoolean()) SwipeDir.entries[random.nextInt(4)] else null
            q = ArrowSwipeQuestion(arrow, reversed, drift)
        } while (q.arrow == previous?.arrow && q.reversed == previous?.reversed) // always visibly new
        previous = q
        return q
    }

    /** Convenience for the UI: answer with a swipe direction. */
    fun swipe(dir: SwipeDir): Boolean = answer(dir.ordinal)
}
