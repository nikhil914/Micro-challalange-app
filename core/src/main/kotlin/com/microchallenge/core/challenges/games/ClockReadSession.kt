package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/** A time on a 12-hour face. */
data class FaceTime(val hour: Int, val minute: Int) {
    init {
        require(hour in 1..12 && minute in 0..59)
    }
    val label: String get() = "$hour:${minute.toString().padStart(2, '0')}"

    /** Minutes after 12:00, 0 until 720. */
    val totalMinutes: Int get() = (hour % 12) * 60 + minute

    companion object {
        fun ofMinutes(m: Int): FaceTime {
            val x = ((m % 720) + 720) % 720
            val h = x / 60
            return FaceTime(if (h == 0) 12 else h, x % 60)
        }
    }
}

data class ClockReadQuestion(
    val time: FaceTime,
    val choices: List<FaceTime>,
    override val answerIndex: Int,
    /** Whether the face shows the 1..12 numbers (hidden on the hardest levels). */
    val showNumbers: Boolean,
) : QuizQuestion {
    override val options: List<String> get() = choices.map { it.label }
}

/**
 * Clock Reader: an analog clock face; tap the time it shows.
 *
 * Difficulty: 1-2 whole and half hours, 3-4 quarter hours, 5-6 five-minute steps,
 * 7-10 any minute. From level 9 the face has no numbers. Distractors include the classic
 * mix-ups: hands swapped, the hour one off, and the minutes a step off.
 */
class ClockReadSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : QuizSession<ClockReadQuestion>(difficulty, random, clock) {

    override val type: ChallengeType = ChallengeType.CLOCK_READ
    override val pointsPerCorrect: Double = 95.0
    override val targetCorrect: Double = 7.0

    private val step: Int = when {
        this.difficulty <= 2 -> 30
        this.difficulty <= 4 -> 15
        this.difficulty <= 6 -> 5
        else -> 1
    }

    private var previous: FaceTime? = null

    override fun generate(): ClockReadQuestion {
        var t: FaceTime
        do {
            t = FaceTime((1..12).pick(), (0 until 60 / step).pick() * step)
        } while (t == previous)
        previous = t
        val wrong = linkedSetOf<FaceTime>()
        val pool = buildList {
            swapped(t)?.let { add(it) }
            add(FaceTime.ofMinutes(t.totalMinutes + 60))
            add(FaceTime.ofMinutes(t.totalMinutes - 60))
            val near = maxOf(step, 5)
            add(FaceTime.ofMinutes(t.totalMinutes + near))
            add(FaceTime.ofMinutes(t.totalMinutes - near))
            // Minute hand read from the opposite side (e.g. 20 past vs 20 to).
            add(FaceTime(t.hour, (60 - t.minute) % 60))
        }.filter { it != t }.shuffled(random)
        for (p in pool) { if (wrong.size == 3) break; wrong += p }
        var k = 2
        while (wrong.size < 3) { wrong += FaceTime.ofMinutes(t.totalMinutes + k * 60); k++ }
        val choices = (wrong.toList() + t).shuffled(random)
        return ClockReadQuestion(t, choices, choices.indexOf(t), showNumbers = difficulty < 9)
    }

    /** The time you get by swapping the hands, when that is a valid reading. */
    private fun swapped(t: FaceTime): FaceTime? {
        val minuteAsHour = t.minute / 5
        val hourAsMinute = (t.hour % 12) * 5
        val h = if (minuteAsHour == 0) 12 else minuteAsHour
        return FaceTime(h, hourAsMinute).takeIf { it != t }
    }

    override fun detail(accuracy: Double): String =
        if (correct + mistakes == 0) "No answers" else "$correct read · ${(accuracy * 100).toInt()}% accurate"
}
