package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/** One dot in a [CrowdScene]: position in 0..1 on both axes, and its kind (0 = circle, 1 = square). */
data class CrowdDot(val x: Float, val y: Float, val kind: Int)

/** Two kinds of dots mixed together; the answer is the kind with more dots. */
data class CrowdScene(val dots: List<CrowdDot>) : QuizQuestion {
    val circles: Int get() = dots.count { it.kind == 0 }
    val squares: Int get() = dots.count { it.kind == 1 }
    override val answerIndex: Int get() = if (circles > squares) 0 else 1
    override val options: List<String> get() = OPTIONS

    companion object {
        val OPTIONS = listOf("Circles", "Squares")
    }
}

/**
 * Crowd Count: a crowd of circles and squares. Which kind is there more of? No time to
 * count one by one, so this trains the quick sense of "more".
 *
 * Difficulty: the crowd grows from about 15 dots to about 45 and the two groups get closer,
 * from a 2:1 ratio at level 1 to about 10:9 at level 10.
 */
class CrowdCountSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : QuizSession<CrowdScene>(difficulty, random, clock) {

    override val type: ChallengeType = ChallengeType.CROWD_COUNT
    override val pointsPerCorrect: Double = 90.0
    override val targetCorrect: Double = 8.0

    /** Size of the smaller group as a fraction of the larger one. */
    val ratio: Double = 0.5 + (this.difficulty - 1) * 0.4 / 9

    override fun generate(): CrowdScene {
        val big = 8 + difficulty + random.nextInt(4 + difficulty / 2)
        val small = (big * ratio).toInt().coerceIn(1, big - 1)
        val moreCircles = random.nextBoolean()
        val kinds = (List(big) { if (moreCircles) 0 else 1 } + List(small) { if (moreCircles) 1 else 0 }).shuffled(random)
        val minGap = 0.6f / kotlin.math.sqrt(kinds.size.toFloat())
        val dots = mutableListOf<CrowdDot>()
        for (k in kinds) {
            var x = 0f
            var y = 0f
            for (attempt in 0 until 60) {
                x = 0.05f + random.nextFloat() * 0.9f
                y = 0.05f + random.nextFloat() * 0.9f
                if (dots.none { (it.x - x) * (it.x - x) + (it.y - y) * (it.y - y) < minGap * minGap }) break
            }
            dots += CrowdDot(x, y, k)
        }
        return CrowdScene(dots)
    }

    override fun detail(accuracy: Double): String =
        if (correct + mistakes == 0) "No answers" else "$correct crowds · ${(accuracy * 100).toInt()}% accurate"
}
