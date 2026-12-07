package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

// Batch 03: twelve thinking (30 s) games on QuizSession. Memory games put a study phase at the
// start of a question: the screen shows the material until studyEndMs (round time), then the
// answer buttons.

/** Cube Fold: a net of six coloured faces; pick the colour on the face opposite the marked one. Cells are row * 5 + column. */
data class CubeFoldQuestion(val cells: List<Int>, val colors: List<Int>, val marked: Int, override val options: List<String>, val optionColors: List<Int>, override val answerIndex: Int) : QuizQuestion

class CubeFoldSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<CubeFoldQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.CUBE_FOLD
    override val pointsPerCorrect: Double = 90.0
    override val targetCorrect: Double = 2.5

    override fun generate(): CubeFoldQuestion {
        while (true) {
            val cells = grow()
            val normals = fold(cells) ?: continue
            val colors = (0 until 6).shuffled(random)
            val marked = random.nextInt(6)
            val opposite = normals.indexOfFirst { n -> n.indices.all { n[it] == -normals[marked][it] } }
            // Options: every face but the marked one (4 at low levels, all 5 from level 5).
            val others = (0 until 6).filter { it != marked }.shuffled(random).let { o -> if (difficulty >= 5) o else (o.filter { it != opposite }.take(3) + opposite).shuffled(random) }
            val optionColors = others.map { colors[it] }
            return CubeFoldQuestion(cells, colors, marked, optionColors.map { COLOR_NAMES[it] }, optionColors, others.indexOf(opposite))
        }
    }

    private fun grow(): List<Int> {
        val out = mutableListOf(12)
        while (out.size < 6) {
            val next = out.flatMap { c -> listOf(c - 5, c + 5, if (c % 5 > 0) c - 1 else -1, if (c % 5 < 4) c + 1 else -1) }
                .filter { it in 0 until 25 && it !in out }.random(random)
            out += next
        }
        return out
    }

    /** Folds the net; returns each cell's outward direction, or null if two cells land on the same face. */
    private fun fold(cells: List<Int>): List<IntArray>? {
        val normal = arrayOfNulls<IntArray>(cells.size)
        val right = arrayOfNulls<IntArray>(cells.size)
        val down = arrayOfNulls<IntArray>(cells.size)
        normal[0] = intArrayOf(0, 0, -1); right[0] = intArrayOf(1, 0, 0); down[0] = intArrayOf(0, 1, 0)
        val queue = ArrayDeque(listOf(0))
        fun neg(v: IntArray) = IntArray(3) { -v[it] }
        while (queue.isNotEmpty()) {
            val i = queue.removeFirst()
            val c = cells[i]
            for ((dc, dr) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) {
                if ((dc == 1 && c % 5 == 4) || (dc == -1 && c % 5 == 0)) continue
                val j = cells.indexOf(c + dc + dr * 5)
                if (j < 0 || normal[j] != null) continue
                val n = normal[i]!!; val r = right[i]!!; val d = down[i]!!
                when {
                    dc == 1 -> { normal[j] = r; right[j] = neg(n); down[j] = d }
                    dc == -1 -> { normal[j] = neg(r); right[j] = n; down[j] = d }
                    dr == 1 -> { normal[j] = d; down[j] = neg(n); right[j] = r }
                    else -> { normal[j] = neg(d); down[j] = n; right[j] = r }
                }
                queue.addLast(j)
            }
        }
        val list = normal.map { it!! }
        return if (list.map { it.toList() }.toSet().size == 6) list else null
    }

    companion object { val COLOR_NAMES = listOf("Red", "Blue", "Green", "Yellow", "Purple", "White") }
}

/** Paper Punch: a 4x4 sheet folded in half once or twice, punched once. Pick the unfolded hole pattern (cells row * 4 + column). */
data class PaperPunchQuestion(
    /** Folds in order: 0 = left half over right, 1 = top half over bottom. */
    val folds: List<Int>, val punch: Int, val patterns: List<Set<Int>>, override val answerIndex: Int,
) : QuizQuestion {
    override val options: List<String> get() = patterns.indices.map { "${'A' + it}" }
}

class PaperPunchSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<PaperPunchQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.PAPER_PUNCH
    override val pointsPerCorrect: Double = 85.0
    override val targetCorrect: Double = 3.0

    override fun generate(): PaperPunchQuestion {
        val folds = if (difficulty >= 4) listOf(0, 1).shuffled(random) else listOf(random.nextInt(2))
        // The punch lands on the part that stays still: the right half and/or the bottom half.
        val col = if (0 in folds) 2 + random.nextInt(2) else random.nextInt(4)
        val row = if (1 in folds) 2 + random.nextInt(2) else random.nextInt(4)
        val punch = row * 4 + col
        val right = unfold(punch, folds)
        val decoys = mutableListOf<Set<Int>>()
        val wrongFolds = folds.map { 1 - it }.distinct()
        unfold(punch, wrongFolds).let { if (it != right) decoys += it }
        decoys += setOf(punch)
        right.map { c -> c / 4 * 4 + (c % 4 + 1) % 4 }.toSet().let { if (it != right) decoys += it }
        if (right.size > 1) decoys += right.drop(1).toSet()
        var guard = 0
        while (decoys.size < 3 && guard++ < 50) {
            val other = unfold((if (1 in folds) 8 else 0) + random.nextInt(8).let { if (0 in folds) it / 4 * 4 + 2 + it % 2 else it }, folds)
            if (other != right) decoys += other
        }
        val all = (decoys.distinct().filter { it != right }.take(3) + listOf(right)).shuffled(random)
        return PaperPunchQuestion(folds, punch, all, all.indexOf(right))
    }

    private fun unfold(punch: Int, folds: List<Int>): Set<Int> {
        var holes = setOf(punch)
        for (f in folds.reversed()) holes = holes + holes.map { c -> if (f == 0) c / 4 * 4 + (3 - c % 4) else (3 - c / 4) * 4 + c % 4 }
        return holes
    }
}

/** Gear Turn: a chain of wheels; links are 0 = teeth meet, 1 = belt, 2 = crossed belt. First wheel turns clockwise. */
data class GearTurnQuestion(val links: List<Int>, val sizes: List<Float>, override val answerIndex: Int) : QuizQuestion {
    override val options: List<String> get() = listOf("Clockwise", "Anticlockwise")
}

class GearTurnSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<GearTurnQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.GEAR_TURN
    override val pointsPerCorrect: Double = 70.0
    override val targetCorrect: Double = 5.0

    override fun generate(): GearTurnQuestion {
        val wheels = (3 + difficulty / 2 + random.nextInt(2)).coerceAtMost(9)
        val links = List(wheels - 1) { if (difficulty >= 4 && random.nextInt(3) == 0) 1 + random.nextInt(2) else 0 }
        val flips = links.count { it != 1 }
        val sizes = List(wheels) { 0.7f + random.nextFloat() * 0.3f }
        return GearTurnQuestion(links, sizes, flips % 2)
    }
}

/** Seesaw: weights on the left at distances 1..4; one empty hook on the right at [hook]. Pick the weight that balances it. */
data class SeesawQuestion(val left: List<Pair<Int, Int>>, val hook: Int, val weights: List<Int>, override val answerIndex: Int) : QuizQuestion {
    override val options: List<String> get() = weights.map { "${it}kg" }
}

class SeesawSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<SeesawQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.SEESAW
    override val pointsPerCorrect: Double = 75.0
    override val targetCorrect: Double = 4.0

    override fun generate(): SeesawQuestion {
        while (true) {
            val count = 1 + minOf(difficulty / 3, 2)
            val spots = (1..4).shuffled(random).take(count)
            val left = spots.map { it to random.nextInt(1, 4 + difficulty / 2) }
            val torque = left.sumOf { it.first * it.second }
            val hook = (1..4).filter { torque % it == 0 && torque / it in 1..30 }.randomOrNull(random) ?: continue
            val answer = torque / hook
            val near = listOf(answer - 1, answer + 1, answer + hook, left.sumOf { it.second }, answer * 2, answer - 2)
                .filter { it in 1..40 && it != answer }.distinct().shuffled(random).take(3)
            if (near.size < 3) continue
            val weights = (near + answer).shuffled(random)
            return SeesawQuestion(left, hook, weights, weights.indexOf(answer))
        }
    }
}

/** A Matrix Gap cell: shape 0..3, count 1..3, colour 0..2. */
data class MatrixItem(val shape: Int, val count: Int, val color: Int)

data class MatrixGapQuestion(val grid: List<MatrixItem>, val gap: Int, val choices: List<MatrixItem>, override val answerIndex: Int) : QuizQuestion {
    override val options: List<String> get() = choices.indices.map { "${'A' + it}" }
}

class MatrixGapSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<MatrixGapQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.MATRIX_GAP
    override val pointsPerCorrect: Double = 85.0
    override val targetCorrect: Double = 3.0

    override fun generate(): MatrixGapQuestion {
        val shapes = (0 until 4).shuffled(random).take(3)
        val colors = (0 until 3).shuffled(random)
        val counts = (1..3).shuffled(random)
        // Shape follows the row, count the column; from level 4 colour runs along diagonals, from 7 it shifts each row.
        val grid = List(9) { i ->
            val r = i / 3
            val c = i % 3
            val color = when {
                difficulty >= 7 -> colors[(c + 2 * r) % 3]
                difficulty >= 4 -> colors[(r + c) % 3]
                else -> colors[0]
            }
            MatrixItem(shapes[r], counts[c], color)
        }
        val gap = if (difficulty >= 3) random.nextInt(9) else 8
        val right = grid[gap]
        val decoys = mutableSetOf<MatrixItem>()
        var guard = 0
        while (decoys.size < 3 && guard++ < 100) {
            val d = when (random.nextInt(3)) {
                0 -> right.copy(shape = (shapes + listOf((0 until 4).first { it !in shapes })).filter { it != right.shape }.random(random))
                1 -> right.copy(count = (1..3).filter { it != right.count }.random(random))
                else -> if (difficulty >= 4) right.copy(color = (0 until 3).filter { it != right.color }.random(random)) else continue
            }
            decoys += d
        }
        val choices = (decoys.toList() + right).shuffled(random)
        return MatrixGapQuestion(grid, gap, choices, choices.indexOf(right))
    }
}

/** Shell Swap: [cups] cups, the gem starts under [start]; [swaps] are pairs of positions swapped in order. */
data class ShellSwapQuestion(val cups: Int, val start: Int, val swaps: List<Pair<Int, Int>>, val swapMs: Long, val shownAtMs: Long, override val answerIndex: Int) : QuizQuestion {
    override val options: List<String> get() = (1..cups).map { "Cup $it" }
    /** Round time when the shuffle is over and answers open. */
    val studyEndMs: Long get() = shownAtMs + SHOW_MS + swaps.size * swapMs

    companion object { const val SHOW_MS = 900L }
}

class ShellSwapSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<ShellSwapQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.SHELL_SWAP
    override val pointsPerCorrect: Double = 110.0
    override val targetCorrect: Double = 2.0

    override fun generate(): ShellSwapQuestion {
        val cups = if (difficulty >= 6) 4 else 3
        val start = random.nextInt(cups)
        val swaps = List(3 + difficulty) {
            val a = random.nextInt(cups)
            a to (a + 1 + random.nextInt(cups - 1)) % cups
        }
        var at = start
        for ((a, b) in swaps) at = when (at) { a -> b; b -> a; else -> at }
        val swapMs = (650L - difficulty * 35L).coerceAtLeast(300L)
        return ShellSwapQuestion(cups, start, swaps, swapMs, elapsedMs(), at)
    }
}

/** Day Finder: "The [known]th is a [weekday]. What day is the [asked]th?" */
data class DayFinderQuestion(val known: Int, val knownDay: Int, val asked: Int, val days: List<Int>, override val answerIndex: Int) : QuizQuestion {
    override val options: List<String> get() = days.map { DAY_NAMES[it] }

    companion object { val DAY_NAMES = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday") }
}

class DayFinderSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<DayFinderQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.DAY_FINDER
    override val pointsPerCorrect: Double = 70.0
    override val targetCorrect: Double = 5.0

    override fun generate(): DayFinderQuestion {
        val known = random.nextInt(1, 29)
        val span = 6 + difficulty * 3
        var asked = known
        while (asked == known) asked = (known + random.nextInt(-span, span + 1)).coerceIn(1, 31)
        val knownDay = random.nextInt(7)
        val answer = ((knownDay + asked - known) % 7 + 7) % 7
        val days = (listOf(answer) + listOf(1, 6, 2, 5).map { (answer + it) % 7 }.shuffled(random).take(3)).shuffled(random)
        return DayFinderQuestion(known, knownDay, asked, days, days.indexOf(answer))
    }
}

/** Path Recall: a path over a [side] x [side] grid shows one step at a time, then hides. Tap it again in order. */
data class PathRecallQuestion(val side: Int, val path: List<Int>, val stepMs: Long, val shownAtMs: Long) : QuizQuestion {
    override val options: List<String> get() = listOf("Right", "Wrong")
    override val answerIndex: Int get() = 0
    val studyEndMs: Long get() = shownAtMs + path.size * stepMs + 400L
}

class PathRecallSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<PathRecallQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.PATH_RECALL
    override val pointsPerCorrect: Double = 110.0
    override val targetCorrect: Double = 2.0

    /** Squares tapped so far on the current path. */
    var progress: Int = 0
        private set

    override fun generate(): PathRecallQuestion {
        progress = 0
        val side = if (difficulty >= 5) 5 else 4
        val length = 3 + difficulty / 2
        val path = mutableListOf(random.nextInt(side * side))
        while (path.size < length) {
            val c = path.last()
            val options = listOf(c - side, c + side, if (c % side > 0) c - 1 else -1, if (c % side < side - 1) c + 1 else -1)
                .filter { it in 0 until side * side && it !in path }
            if (options.isEmpty()) { path.clear(); path += random.nextInt(side * side); continue }
            path += options.random(random)
        }
        return PathRecallQuestion(side, path, (520L - difficulty * 25L).coerceAtLeast(280L), elapsedMs())
    }

    /** Tap [cell]: the next square of the path moves on, a wrong one ends the question as a miss. Returns true when it was right. */
    fun tap(cell: Int): Boolean {
        val q = current
        if (progress >= q.path.size) return false
        if (cell == q.path[progress]) {
            progress++
            if (progress == q.path.size) answer(0)
            return true
        }
        answer(1)
        return false
    }
}

/** Link Up: study icon-colour pairs, then name each icon's colour. Pairs are (icon, colour); [askIcon] is the icon asked about. */
data class LinkUpQuestion(val pairs: List<Pair<Int, Int>>, val askIcon: Int, val studyEndMs: Long, override val options: List<String>, val optionColors: List<Int>, override val answerIndex: Int) : QuizQuestion

class LinkUpSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<LinkUpQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.LINK_UP
    override val pointsPerCorrect: Double = 70.0
    override val targetCorrect: Double = 5.0
    private var pairs: List<Pair<Int, Int>> = emptyList()
    private var asks: MutableList<Int> = mutableListOf()
    private var studyEnd = 0L

    override fun generate(): LinkUpQuestion {
        if (asks.isEmpty()) {
            val n = 3 + minOf(difficulty / 3, 2)
            val icons = (0 until 8).shuffled(random).take(n)
            val colors = (0 until 6).shuffled(random).take(n)
            pairs = icons.zip(colors)
            asks = pairs.indices.shuffled(random).toMutableList()
            studyEnd = elapsedMs() + 1_200L + n * (700L - difficulty * 30L)
        }
        val (icon, color) = pairs[asks.removeAt(0)]
        val choices = (pairs.map { it.second }.filter { it != color }.shuffled(random).take(3) + color).shuffled(random)
        return LinkUpQuestion(pairs, icon, studyEnd, choices.map { CubeFoldSession.COLOR_NAMES[it] }, choices, choices.indexOf(color))
    }
}

/** Which First: icons appear one by one, then two return; tap the one that appeared first. */
data class WhichFirstQuestion(val sequence: List<Int>, val pair: List<Int>, val stepMs: Long, val shownAtMs: Long, override val answerIndex: Int) : QuizQuestion {
    override val options: List<String> get() = pair.map { "Icon $it" }
    val studyEndMs: Long get() = shownAtMs + sequence.size * stepMs + 300L
}

class WhichFirstSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<WhichFirstQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.WHICH_FIRST
    override val pointsPerCorrect: Double = 90.0
    override val targetCorrect: Double = 3.0

    override fun generate(): WhichFirstQuestion {
        val n = (4 + difficulty / 2).coerceAtMost(8)
        val seq = (0 until 8).shuffled(random).take(n)
        // Pairs get closer together in time as levels rise.
        val gap = (n - 1 - difficulty / 3).coerceAtLeast(1)
        val i = random.nextInt(n - gap)
        val j = i + 1 + random.nextInt(gap)
        val pair = listOf(seq[i], seq[j]).shuffled(random)
        return WhichFirstQuestion(seq, pair, (700L - difficulty * 35L).coerceAtLeast(350L), elapsedMs(), pair.indexOf(seq[i]))
    }
}

/** Keep Track: shapes (0..[kinds]-1) flash one at a time; then count one kind. */
data class KeepTrackQuestion(val sequence: List<Int>, val kinds: Int, val asked: Int, val counts: List<Int>, val stepMs: Long, val shownAtMs: Long, override val answerIndex: Int) : QuizQuestion {
    override val options: List<String> get() = counts.map { "$it" }
    val studyEndMs: Long get() = shownAtMs + sequence.size * stepMs + 300L
}

class KeepTrackSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<KeepTrackQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.KEEP_TRACK
    override val pointsPerCorrect: Double = 90.0
    override val targetCorrect: Double = 3.0

    override fun generate(): KeepTrackQuestion {
        val kinds = if (difficulty >= 5) 3 else 2
        val n = 4 + difficulty
        val seq = List(n) { random.nextInt(kinds) }
        val asked = random.nextInt(kinds)
        val right = seq.count { it == asked }
        val counts = (listOf(right) + listOf(right - 1, right + 1, right + 2, right - 2).filter { it >= 0 }.shuffled(random).take(3)).sorted()
        return KeepTrackQuestion(seq, kinds, asked, counts, (650L - difficulty * 30L).coerceAtLeast(330L), elapsedMs(), counts.indexOf(right))
    }
}

/** Venn Sort: a number and two or three sets; pick the region it belongs to. Region = bitmask of the sets it is in. */
data class VennSortQuestion(val number: Int, val sets: List<String>, override val answerIndex: Int) : QuizQuestion {
    override val options: List<String> get() = (0 until (1 shl sets.size)).map { mask ->
        if (mask == 0) "None" else sets.indices.filter { mask shr it and 1 == 1 }.joinToString(" + ") { sets[it] }
    }
}

class VennSortSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<VennSortQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.VENN_SORT
    override val pointsPerCorrect: Double = 70.0
    override val targetCorrect: Double = 5.0

    override fun generate(): VennSortQuestion {
        val count = if (difficulty >= 7) 3 else 2
        val sets = RULES.indices.shuffled(random).take(count)
        val n = random.nextInt(1, 20 + difficulty * 8)
        val mask = sets.indices.fold(0) { m, i -> if (RULES[sets[i]].second(n)) m or (1 shl i) else m }
        return VennSortQuestion(n, sets.map { RULES[it].first }, mask)
    }

    companion object {
        val RULES: List<Pair<String, (Int) -> Boolean>> = listOf(
            "Even" to { n -> n % 2 == 0 },
            "Over 20" to { n -> n > 20 },
            "Times 3" to { n -> n % 3 == 0 },
            "Times 5" to { n -> n % 5 == 0 },
            "Ends in 1-4" to { n -> n % 10 in 1..4 },
        )
    }
}
