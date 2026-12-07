package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.math.abs
import kotlin.random.Random

// Batch 02: ten quick (10 s) games, all built on QuizSession. Each question records when it
// appeared (shownAtMs, round time) so screens can flash or hide things on time.

/** Twin Flash: two icons, Same or Different. Turned copies count as different. */
data class TwinFlashQuestion(
    val leftIcon: Int, val rightIcon: Int,
    val leftTurn: Int, val rightTurn: Int,
    /** Icons hide this long after they appear; 0 = they stay. */
    val hideAfterMs: Long,
    val shownAtMs: Long,
    override val answerIndex: Int,
) : QuizQuestion {
    override val options: List<String> get() = listOf("Same", "Different")
}

class TwinFlashSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<TwinFlashQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.TWIN_FLASH
    override val pointsPerCorrect: Double = 60.0
    override val targetCorrect: Double = 12.0

    override fun generate(): TwinFlashQuestion {
        val icon = random.nextInt(ICONS)
        val turn = if (difficulty >= 4) random.nextInt(4) else 0
        val same = random.nextBoolean()
        var rIcon = icon
        var rTurn = turn
        if (!same) {
            // From level 4, half the differences are only a quarter turn.
            if (difficulty >= 4 && random.nextBoolean()) rTurn = (turn + 1 + random.nextInt(3)) % 4
            else rIcon = (icon + 1 + random.nextInt(ICONS - 1)) % ICONS
        }
        val hide = if (difficulty >= 5) (1_400L - (difficulty - 5) * 200L).coerceAtLeast(400L) else 0L
        return TwinFlashQuestion(icon, rIcon, turn, rTurn, hide, elapsedMs(), if (same) 0 else 1)
    }

    companion object { const val ICONS = 8 }
}

/** Swipe Sort: one card, two bins; [rule] names what decides the bin. */
data class SwipeSortQuestion(val card: String, val rule: String, override val options: List<String>, override val answerIndex: Int) : QuizQuestion

class SwipeSortSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<SwipeSortQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.SWIPE_SORT
    override val pointsPerCorrect: Double = 55.0
    override val targetCorrect: Double = 13.0
    private val ruleCount = (1 + (difficulty - 1) / 3).coerceAtMost(4)
    private var rule = 0
    private var sinceSwitch = 0

    override fun generate(): SwipeSortQuestion {
        // Rules switch more often at higher levels.
        if (ruleCount > 1 && sinceSwitch >= 6 - difficulty / 3 && random.nextInt(2) == 0) {
            rule = (rule + 1 + random.nextInt(ruleCount - 1)) % ruleCount
            sinceSwitch = 0
        }
        sinceSwitch++
        val (card, first, labels) = when (rule) {
            0 -> random.nextInt(1, 100).let { Triple("$it", it % 2 == 0, listOf("Even", "Odd")) }
            1 -> listOf(1, 2, 3, 4, 6, 7, 8, 9).random(random).let { Triple("$it", it < 5, listOf("Under 5", "Over 5")) }
            2 -> ('A'..'Z').random(random).let { Triple("$it", it in "AEIOU", listOf("Vowel", "Consonant")) }
            else -> (LIVING.map { it to true } + THINGS.map { it to false }).random(random).let { Triple(it.first, it.second, listOf("Living", "Object")) }
        }
        val swap = difficulty >= 7 && random.nextInt(3) == 0
        val options = if (swap) labels.reversed() else labels
        val answer = options.indexOf(if (first) labels[0] else labels[1])
        return SwipeSortQuestion(card, RULES[rule], options, answer)
    }

    companion object {
        val RULES = listOf("Even or odd?", "Under or over 5?", "Vowel or consonant?", "Living or object?")
        val LIVING = listOf("Cat", "Tree", "Fish", "Bee", "Horse", "Rose", "Owl", "Frog", "Fern", "Whale", "Ant", "Moss")
        val THINGS = listOf("Chair", "Spoon", "Lamp", "Brick", "Phone", "Cup", "Shoe", "Kite", "Bell", "Coin", "Rope", "Desk")
    }
}

/** A shape with a fill, for Target Seek. Shapes: 0 circle, 1 square, 2 triangle, 3 diamond. Fills: 0 solid, 1 hollow, 2 striped. */
data class SeekItem(val shape: Int, val fill: Int)

data class TargetSeekQuestion(val target: SeekItem, val grid: List<SeekItem>, val columns: Int, override val answerIndex: Int) : QuizQuestion {
    override val options: List<String> get() = grid.indices.map { "${it + 1}" }
}

class TargetSeekSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<TargetSeekQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.TARGET_SEEK
    override val pointsPerCorrect: Double = 70.0
    override val targetCorrect: Double = 8.0

    override fun generate(): TargetSeekQuestion {
        val (rows, cols) = when {
            difficulty <= 2 -> 3 to 3; difficulty <= 4 -> 3 to 4; difficulty <= 7 -> 4 to 4; else -> 5 to 4
        }
        val target = SeekItem(random.nextInt(4), random.nextInt(3))
        val at = random.nextInt(rows * cols)
        // Decoys share one feature with the target, so only the exact pair stands out.
        val grid = List(rows * cols) { i ->
            if (i == at) target else if (random.nextBoolean()) SeekItem(target.shape, (target.fill + 1 + random.nextInt(2)) % 3)
            else SeekItem((target.shape + 1 + random.nextInt(3)) % 4, if (difficulty >= 5 || random.nextBoolean()) target.fill else random.nextInt(3))
        }
        return TargetSeekQuestion(target, grid, cols, at)
    }
}

/** Edge Watch: a centre letter and a dot near the edge flash together; report both. Option = letter * spots + spot. */
data class EdgeWatchQuestion(
    val letters: List<String>, val letter: Int,
    val spots: Int, val spot: Int,
    /** Hollow decoy dots shown with the real one (spot indices). */
    val decoys: List<Int>,
    val flashMs: Long, val shownAtMs: Long,
) : QuizQuestion {
    override val options: List<String> get() = letters.flatMap { l -> (1..spots).map { "$l$it" } }
    override val answerIndex: Int get() = letter * spots + spot
}

class EdgeWatchSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<EdgeWatchQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.EDGE_WATCH
    override val pointsPerCorrect: Double = 90.0
    override val targetCorrect: Double = 5.0

    override fun generate(): EdgeWatchQuestion {
        val pair = PAIRS.random(random)
        val spots = if (difficulty >= 4) 8 else 4
        val spot = random.nextInt(spots)
        val decoys = if (difficulty >= 6) (0 until spots).filter { it != spot }.shuffled(random).take(1 + (difficulty - 6) / 2) else emptyList()
        val flash = (700L - (difficulty - 1) * 55L).coerceAtLeast(205L)
        return EdgeWatchQuestion(pair, random.nextInt(2), spots, spot, decoys, flash, elapsedMs())
    }

    companion object { val PAIRS = listOf(listOf("E", "F"), listOf("O", "Q"), listOf("P", "R"), listOf("C", "G"), listOf("M", "N")) }
}

/** Shadow Match: a coloured shape and silhouettes; pick the silhouette of exactly this shape. Cells are row * 4 + column. */
data class ShadowMatchQuestion(val shape: List<Int>, val shadows: List<List<Int>>, override val answerIndex: Int) : QuizQuestion {
    override val options: List<String> get() = shadows.indices.map { "Shadow ${it + 1}" }
}

class ShadowMatchSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<ShadowMatchQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.SHADOW_MATCH
    override val pointsPerCorrect: Double = 75.0
    override val targetCorrect: Double = 7.0

    override fun generate(): ShadowMatchQuestion {
        val cells = 4 + minOf(difficulty / 2, 4)
        val shape = grow(cells)
        val count = if (difficulty >= 3) 4 else 3
        val shadows = mutableListOf(norm(shape))
        var guard = 0
        while (shadows.size < count && guard++ < 200) {
            val d = if (difficulty >= 6 && random.nextInt(3) == 0) norm(shape.map { it / SIDE * SIDE + (SIDE - 1 - it % SIDE) }) else moveOne(shape)
            if (d != null && shadows.none { it == norm(d) }) shadows += norm(d)
        }
        while (shadows.size < count) norm(grow(cells)).let { if (it !in shadows) shadows += it }
        val order = shadows.indices.shuffled(random)
        return ShadowMatchQuestion(shape, order.map { shadows[it] }, order.indexOf(0))
    }

    private fun grow(n: Int): List<Int> {
        val out = mutableListOf(random.nextInt(SIDE * SIDE))
        while (out.size < n) {
            val next = out.flatMap { around(it) }.filter { it !in out }.random(random)
            out += next
        }
        return out
    }

    /** The shape with one square moved to another spot, still joined; null if no such move. */
    private fun moveOne(shape: List<Int>): List<Int>? {
        repeat(30) {
            val drop = shape.random(random)
            val rest = shape - drop
            if (!joined(rest)) return@repeat
            val spots = rest.flatMap { around(it) }.filter { it !in shape }
            if (spots.isEmpty()) return@repeat
            return rest + spots.random(random)
        }
        return null
    }

    private fun around(c: Int): List<Int> = buildList {
        val r = c / SIDE
        val col = c % SIDE
        if (r > 0) add(c - SIDE)
        if (r < SIDE - 1) add(c + SIDE)
        if (col > 0) add(c - 1)
        if (col < SIDE - 1) add(c + 1)
    }

    private fun joined(cells: List<Int>): Boolean {
        val seen = mutableSetOf(cells[0])
        val stack = ArrayDeque(listOf(cells[0]))
        while (stack.isNotEmpty()) for (y in around(stack.removeLast())) if (y in cells && seen.add(y)) stack.addLast(y)
        return seen.size == cells.size
    }

    companion object {
        const val SIDE = 4
        /** Shifted to the top-left corner and sorted, so equal shapes compare equal. */
        fun norm(cells: List<Int>): List<Int> {
            val r0 = cells.minOf { it / SIDE }
            val c0 = cells.minOf { it % SIDE }
            return cells.map { (it / SIDE - r0) * SIDE + (it % SIDE - c0) }.sorted()
        }
    }
}

/** Big or Bold: two digits printed at different sizes; pick the one worth more. */
data class BigOrBoldQuestion(val values: List<Int>, val sizes: List<Float>, override val answerIndex: Int) : QuizQuestion {
    override val options: List<String> get() = values.map { "$it" }
}

class BigOrBoldSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<BigOrBoldQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.BIG_OR_BOLD
    override val pointsPerCorrect: Double = 50.0
    override val targetCorrect: Double = 14.0

    override fun generate(): BigOrBoldQuestion {
        val gap = if (difficulty >= 7) 1 else 1 + random.nextInt(4 - difficulty / 3)
        val low = random.nextInt(1, 10 - gap)
        val values = listOf(low, low + gap).shuffled(random)
        val big = values.indexOf(low + gap)
        // Mismatched sizes (the bigger number printed smaller) get more common with level.
        val tricky = random.nextDouble() < 0.3 + 0.05 * difficulty
        val sizes = values.indices.map { i -> if ((i == big) != tricky) 1f else 0.55f }
        return BigOrBoldQuestion(values, sizes, big)
    }
}

/** True Length: two lines; pick the longer. [fins]: 0 none, 1 arrows in, 2 arrows out, per line. */
data class TrueLengthQuestion(val lengths: List<Float>, val fins: List<Int>, override val answerIndex: Int) : QuizQuestion {
    override val options: List<String> get() = listOf("Top", "Bottom")
}

class TrueLengthSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<TrueLengthQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.TRUE_LENGTH
    override val pointsPerCorrect: Double = 60.0
    override val targetCorrect: Double = 11.0

    override fun generate(): TrueLengthQuestion {
        val gap = (0.22f - 0.02f * (difficulty - 1)).coerceAtLeast(0.04f)
        val base = 0.5f + random.nextFloat() * 0.2f
        val longer = random.nextInt(2)
        val lengths = List(2) { if (it == longer) base * (1 + gap) else base }
        val fins = if (difficulty < 4) listOf(0, 0) else {
            // Misleading fins: arrows out make the shorter line look longer.
            val misleading = random.nextDouble() < 0.4 + 0.05 * difficulty
            List(2) { i -> if ((i == longer) == misleading) 1 else 2 }
        }
        return TrueLengthQuestion(lengths, fins, longer)
    }
}

/** Midpoint: a line with three marks; pick the mark exactly in the middle. Positions run 0..1 along the line. */
data class MidpointQuestion(val marks: List<Float>, val tiltDeg: Float, val heavyEnd: Int, override val answerIndex: Int) : QuizQuestion {
    override val options: List<String> get() = listOf("A", "B", "C")
}

class MidpointSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<MidpointQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.MIDPOINT
    override val pointsPerCorrect: Double = 60.0
    override val targetCorrect: Double = 10.0

    override fun generate(): MidpointQuestion {
        val off = (0.12f - 0.008f * (difficulty - 1)).coerceAtLeast(0.045f)
        // Decoys sit both left, both right or one each side, so the answer isn't always the middle mark.
        val near = off
        val far = off * 2f
        val shown = when (random.nextInt(3)) {
            0 -> listOf(0.5f, 0.5f + near, 0.5f + far)
            1 -> listOf(0.5f - far, 0.5f - near, 0.5f)
            else -> listOf(0.5f - near, 0.5f, 0.5f + far * 0.8f)
        }
        val tilt = if (difficulty >= 4) random.nextInt(-35, 36).toFloat() else 0f
        val heavy = if (difficulty >= 8) random.nextInt(2) else -1
        return MidpointQuestion(shown, tilt, heavy, shown.indexOf(0.5f))
    }
}

/** Angle Eye: two angles at random turns; pick the wider (or, in "right" mode, the one closer to 90 degrees). */
data class AngleEyeQuestion(val angles: List<Float>, val turns: List<Float>, val armLengths: List<Float>, val nearRight: Boolean, override val answerIndex: Int) : QuizQuestion {
    override val options: List<String> get() = listOf("Left", "Right")
}

class AngleEyeSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<AngleEyeQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.ANGLE_EYE
    override val pointsPerCorrect: Double = 65.0
    override val targetCorrect: Double = 10.0

    override fun generate(): AngleEyeQuestion {
        val gap = (26f - 2.3f * (difficulty - 1)).coerceAtLeast(5f)
        val nearRight = difficulty >= 5 && random.nextInt(3) == 0
        val angles: List<Float>
        val answer: Int
        if (nearRight) {
            val close = 90f + (if (random.nextBoolean()) 1 else -1) * random.nextFloat() * gap * 0.4f
            val far = 90f + (if (random.nextBoolean()) 1 else -1) * (abs(close - 90f) + gap)
            answer = random.nextInt(2)
            angles = if (answer == 0) listOf(close, far) else listOf(far, close)
        } else {
            val small = 25f + random.nextFloat() * 100f
            answer = random.nextInt(2)
            angles = if (answer == 0) listOf(small + gap, small) else listOf(small, small + gap)
        }
        val turns = List(2) { random.nextFloat() * 360f }
        // Longer arms on the wrong angle make it look bigger.
        val arms = List(2) { i -> if (difficulty >= 5 && i != answer) 1f else 0.75f }
        return AngleEyeQuestion(angles, turns, arms, nearRight, answer)
    }
}

/** Bigger Slice: two fractions drawn as pies or bars; pick the bigger. */
data class BiggerSliceQuestion(val tops: List<Int>, val bottoms: List<Int>, val pies: List<Boolean>, val numerals: Boolean, override val answerIndex: Int) : QuizQuestion {
    override val options: List<String> get() = listOf("Left", "Right")
}

class BiggerSliceSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<BiggerSliceQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.BIGGER_SLICE
    override val pointsPerCorrect: Double = 65.0
    override val targetCorrect: Double = 10.0

    override fun generate(): BiggerSliceQuestion {
        val minGap = (0.25 - 0.022 * (difficulty - 1)).coerceAtLeast(0.05)
        while (true) {
            val b1 = random.nextInt(2, 4 + difficulty)
            val b2 = random.nextInt(2, 4 + difficulty)
            val t1 = random.nextInt(1, b1)
            val t2 = random.nextInt(1, b2)
            val v1 = t1.toDouble() / b1
            val v2 = t2.toDouble() / b2
            if (abs(v1 - v2) < minGap || abs(v1 - v2) > minGap * 2.5) continue
            // From level 6 the smaller fraction often has more shaded slices.
            if (difficulty >= 6 && random.nextBoolean() && (if (v1 < v2) t1 <= t2 else t2 <= t1)) continue
            val pies = if (difficulty >= 4) listOf(random.nextBoolean(), random.nextBoolean()) else List(2) { true }
            return BiggerSliceQuestion(listOf(t1, t2), listOf(b1, b2), pies, difficulty >= 8, if (v1 > v2) 0 else 1)
        }
    }
}
