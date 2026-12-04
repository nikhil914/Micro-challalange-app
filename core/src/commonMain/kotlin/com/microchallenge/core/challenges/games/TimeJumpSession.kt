package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.math.abs
import kotlin.random.Random

/**
 * One question of [TimeJumpSession]: a 12-hour clock time ([startMinutes] after 12:00) moved
 * by [deltaMinutes] (negative means "earlier"). [choices] are minutes after 12:00, 0..719.
 */
data class TimeJump(
    val startMinutes: Int,
    val deltaMinutes: Int,
    val choices: List<Int>,
) : QuizQuestion {
    val endMinutes: Int get() = (startMinutes + deltaMinutes).mod(MINUTES_12H)
    override val answerIndex: Int get() = choices.indexOf(endMinutes)
    override val options: List<String> get() = choices.map { format(it) }

    /** "+ 1 h 25 min" / "- 40 min". */
    val deltaLabel: String get() {
        val m = abs(deltaMinutes)
        val sign = if (deltaMinutes < 0) "-" else "+"
        val text = when {
            m >= 60 && m % 60 != 0 -> "${m / 60} h ${m % 60} min"
            m >= 60 -> "${m / 60} h"
            else -> "$m min"
        }
        return "$sign $text"
    }

    companion object {
        const val MINUTES_12H = 12 * 60

        /** 0 is shown as 12:00, like a wall clock. */
        fun format(minutes: Int): String {
            val m = minutes.mod(MINUTES_12H)
            val h = m / 60
            val mm = m % 60
            return "${if (h == 0) 12 else h}:${if (mm < 10) "0" else ""}$mm"
        }
    }
}

/**
 * Time Jump: a clock time and a jump ("+ 45 min"). Tap the time it lands on.
 *
 * Difficulty: levels 1-2 add quarter hours to a time on the hour or half hour; levels 3-5 add
 * 5-minute steps that cross the hour; from level 6 jumps can include hours and minutes, and
 * from level 8 half of them go back in time. Wrong choices are near misses (5, 10 or 60 off).
 */
class TimeJumpSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : QuizSession<TimeJump>(difficulty, random, clock) {

    override val type: ChallengeType = ChallengeType.TIME_JUMP
    override val pointsPerCorrect: Double = 110.0
    override val targetCorrect: Double = 6.0

    override fun generate(): TimeJump {
        val start: Int
        var delta: Int
        when {
            difficulty <= 2 -> {
                start = random.nextInt(12) * 60 + random.nextInt(2) * 30
                delta = (1..3).pick() * 15
            }
            difficulty <= 5 -> {
                start = random.nextInt(12) * 60 + random.nextInt(12) * 5
                delta = (2..11).pick() * 5
            }
            else -> {
                start = random.nextInt(12) * 60 + random.nextInt(60)
                delta = (1..3).pick() * 60 * random.nextInt(2) + (1..11).pick() * 5
            }
        }
        if (difficulty >= 8 && random.nextBoolean()) delta = -delta
        val end = (start + delta).mod(TimeJump.MINUTES_12H)
        val near = listOf(5, -5, 10, -10, 60, -60, 15, -15).shuffled(random)
            .map { (end + it).mod(TimeJump.MINUTES_12H) }
            .filter { it != end && it != start }
            .distinct()
            .take(3)
        val choices = (near + end).shuffled(random)
        return TimeJump(start, delta, choices)
    }

    override fun detail(accuracy: Double): String =
        if (correct + mistakes == 0) "No answers" else "$correct times · ${(accuracy * 100).toInt()}% accurate"
}
