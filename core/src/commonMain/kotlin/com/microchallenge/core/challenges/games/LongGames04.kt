package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.ChallengeSession
import com.microchallenge.core.challenges.Scoring
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeResult
import com.microchallenge.core.model.ChallengeType
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

// Batch 04: thirteen long (60 / 90 s) games. Most are multi-step tasks on QuizSession: the
// player works on a task with the session's own methods, and the session calls answer(0)
// for a success or answer(1) for a miss, which deals the next task. Study phases end at
// studyEndMs (round time).

/** A multi-step task: the only "options" are success (0) and miss (1). */
interface TaskQuestion : QuizQuestion {
    override val options: List<String> get() = listOf("Done", "Missed")
    override val answerIndex: Int get() = 0
}

/** Number Forge: combine the four numbers with + - x / (whole results only) to make [target]. */
data class NumberForgeQuestion(val numbers: List<Int>, val target: Int) : TaskQuestion

class NumberForgeSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<NumberForgeQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.NUMBER_FORGE
    override val pointsPerCorrect: Double = 140.0
    override val targetCorrect: Double = 1.2
    override val pointsPerMistake: Double = 30.0

    /** Cards in play; null once used up in a combination. */
    val cards: MutableList<Int?> = mutableListOf()
    var picked: Int = -1
        private set
    /** Operation picked between two cards: 0 +, 1 -, 2 x, 3 /; -1 none. */
    var op: Int = -1
        private set

    override fun generate(): NumberForgeQuestion {
        while (true) {
            val nums = List(4) { random.nextInt(1, 7 + difficulty) }
            val reach = reachable(nums).filter { it in 10..(24 + difficulty * 12) && it != nums.sum() }
            if (reach.isEmpty()) continue
            cards.clear(); cards.addAll(nums); picked = -1; op = -1
            return NumberForgeQuestion(nums, reach.random(random))
        }
    }

    fun tapCard(i: Int): Boolean {
        if (i !in cards.indices || cards[i] == null) return false
        val q = current
        when {
            picked < 0 || op < 0 -> picked = if (picked == i) -1 else i
            i == picked -> { picked = -1; op = -1 }
            else -> {
                val r = apply(cards[picked]!!, cards[i]!!, op) ?: return false
                cards[i] = r; cards[picked] = null; picked = i; op = -1
                val left = cards.filterNotNull()
                if (left.size == 1) {
                    if (left[0] == q.target) answer(0) else reset()
                }
            }
        }
        return true
    }

    fun tapOp(o: Int) { if (picked >= 0 && o in 0..3) op = o }

    fun reset() {
        cards.clear(); cards.addAll(current.numbers); picked = -1; op = -1
    }

    fun skip() { answer(1) }

    companion object {
        val OPS = listOf("+", "−", "×", "÷")
        fun apply(a: Int, b: Int, op: Int): Int? = when (op) {
            0 -> a + b
            1 -> if (a - b >= 0) a - b else null
            2 -> a * b
            else -> if (b != 0 && a % b == 0) a / b else null
        }

        /** Every whole number reachable by combining all of [nums]. */
        fun reachable(nums: List<Int>): Set<Int> {
            if (nums.size == 1) return setOf(nums[0])
            val out = HashSet<Int>()
            for (i in nums.indices) for (j in nums.indices) {
                if (i == j) continue
                val rest = nums.filterIndexed { k, _ -> k != i && k != j }
                for (o in 0..3) {
                    val r = apply(nums[i], nums[j], o) ?: continue
                    out += reachable(rest + r)
                }
            }
            return out
        }
    }
}

/** Exact Change: give back price change from [paid] with the fewest coins. */
data class ExactChangeQuestion(val price: Int, val paid: Int, val coins: List<Int>, val fewest: Int) : TaskQuestion {
    val change: Int get() = paid - price
}

class ExactChangeSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<ExactChangeQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.EXACT_CHANGE
    override val pointsPerCorrect: Double = 90.0
    override val targetCorrect: Double = 2.0

    /** Coins put in the tray so far. */
    val tray: MutableList<Int> = mutableListOf()

    override fun generate(): ExactChangeQuestion {
        tray.clear()
        val coins = if (difficulty >= 5) listOf(1, 2, 5, 10, 20, 50) else listOf(1, 2, 5, 10, 20)
        val paid = if (difficulty >= 5) 100 else 50
        val price = random.nextInt(paid / 5, paid - 1)
        var left = paid - price
        var count = 0
        for (c in coins.reversed()) { count += left / c; left %= c }
        return ExactChangeQuestion(price, paid, coins, count)
    }

    fun addCoin(c: Int) { if (c in current.coins) tray += c }
    fun removeAt(i: Int) { if (i in tray.indices) tray.removeAt(i) }

    /** Hands over the tray: right when it is the exact change in the fewest coins. */
    fun give(): Boolean {
        val q = current
        val ok = tray.sum() == q.change && tray.size == q.fewest
        answer(if (ok) 0 else 1)
        return ok
    }
}

/** Value Line: cards showing fractions, decimals or percents; tap them from smallest to largest. */
data class ValueLineQuestion(val labels: List<String>, val values: List<Double>) : TaskQuestion

class ValueLineSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<ValueLineQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.VALUE_LINE
    override val pointsPerCorrect: Double = 110.0
    override val targetCorrect: Double = 1.5

    /** Cards tapped so far, in order. */
    val placed: MutableList<Int> = mutableListOf()

    override fun generate(): ValueLineQuestion {
        placed.clear()
        val count = (4 + difficulty / 4).coerceAtMost(6)
        val gap = (0.12 - 0.009 * difficulty).coerceAtLeast(0.03)
        val values = mutableListOf<Double>()
        val labels = mutableListOf<String>()
        while (values.size < count) {
            val (v, l) = when (random.nextInt(if (difficulty >= 3) 3 else 2)) {
                0 -> { val b = listOf(2, 3, 4, 5, 8, 10).random(random); val t = random.nextInt(1, b); t.toDouble() / b to "$t/$b" }
                1 -> { val p = random.nextInt(1, 100); p / 100.0 to "$p%" }
                else -> { val d = random.nextInt(1, 100); d / 100.0 to (if (d % 10 == 0) "0.${d / 10}" else "0.${d.toString().padStart(2, '0')}") }
            }
            if (values.all { abs(it - v) >= gap }) { values += v; labels += l }
        }
        return ValueLineQuestion(labels, values)
    }

    fun tap(i: Int): Boolean {
        val q = current
        if (i in placed || i !in q.values.indices) return false
        val next = q.values.indices.filter { it !in placed }.minBy { q.values[it] }
        if (i != next) { answer(1); return false }
        placed += i
        if (placed.size == q.values.size) answer(0)
        return true
    }
}

/** Short Route: start at [start], visit every stop. Points in a 0..1 square. */
data class ShortRouteQuestion(val start: Pair<Float, Float>, val stops: List<Pair<Float, Float>>, val best: Float) : TaskQuestion

class ShortRouteSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<ShortRouteQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.SHORT_ROUTE
    override val pointsPerCorrect: Double = 120.0
    override val targetCorrect: Double = 1.4

    val route: MutableList<Int> = mutableListOf()

    override fun generate(): ShortRouteQuestion {
        route.clear()
        val n = (4 + difficulty / 2).coerceAtMost(8)
        val pts = mutableListOf<Pair<Float, Float>>()
        while (pts.size < n + 1) {
            val p = 0.08f + random.nextFloat() * 0.84f to 0.08f + random.nextFloat() * 0.84f
            if (pts.all { hypot(it.first - p.first, it.second - p.second) > 0.14f }) pts += p
        }
        val start = pts[0]
        val stops = pts.drop(1)
        return ShortRouteQuestion(start, stops, bestLength(start, stops))
    }

    fun length(order: List<Int>, q: ShortRouteQuestion = current): Float {
        var at = q.start
        var sum = 0f
        for (i in order) { val p = q.stops[i]; sum += hypot(p.first - at.first, p.second - at.second); at = p }
        return sum
    }

    /** Adds stop [i] to the route (or takes back the last stop if [i] is it). Ends the task when all are visited. */
    fun tap(i: Int): Boolean {
        val q = current
        if (i !in q.stops.indices) return false
        if (route.lastOrNull() == i) { route.removeAt(route.size - 1); return true }
        if (i in route) return false
        route += i
        if (route.size == q.stops.size) answer(if (length(route) <= q.best * 1.02f) 0 else 1)
        return true
    }

    private fun bestLength(start: Pair<Float, Float>, stops: List<Pair<Float, Float>>): Float {
        var best = Float.MAX_VALUE
        val used = BooleanArray(stops.size)
        fun go(at: Pair<Float, Float>, count: Int, sum: Float) {
            if (sum >= best) return
            if (count == stops.size) { best = sum; return }
            for (i in stops.indices) if (!used[i]) {
                used[i] = true
                go(stops[i], count + 1, sum + hypot(stops[i].first - at.first, stops[i].second - at.second))
                used[i] = false
            }
        }
        go(start, 0, 0f)
        return best
    }
}

/** Double Back: each step lights a square (0..8) and shows a letter; say whether either matches [n] steps back. */
data class DoubleBackQuestion(val step: Int, val n: Int, val place: Int, val letter: Char, override val answerIndex: Int, override val scored: Boolean) : QuizQuestion {
    override val options: List<String> get() = listOf("Neither", "Place", "Letter", "Both")
}

class DoubleBackSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<DoubleBackQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.DOUBLE_BACK
    override val pointsPerCorrect: Double = 45.0
    override val targetCorrect: Double = 3.0
    private val n = if (difficulty <= 2) 1 else if (difficulty <= 7) 2 else 3
    private val places = mutableListOf<Int>()
    private val letters = mutableListOf<Char>()

    override fun generate(): DoubleBackQuestion {
        val k = places.size
        val place = if (k >= n && random.nextDouble() < 0.3) places[k - n] else random.nextInt(9)
        val letter = if (k >= n && random.nextDouble() < 0.3) letters[k - n] else "BCDFHKMR".random(random)
        places += place; letters += letter
        if (k < n) return DoubleBackQuestion(k, n, place, letter, 0, scored = false)
        val p = place == places[k - n]
        val l = letter == letters[k - n]
        return DoubleBackQuestion(k, n, place, letter, (if (p) 1 else 0) + (if (l) 2 else 0), scored = true)
    }
}

/** Room Recall: objects placed in rooms; recall each object's room. */
data class RoomRecallQuestion(val placements: List<Pair<String, Int>>, val rooms: List<String>, val asked: String, val studyEndMs: Long, override val answerIndex: Int) : QuizQuestion {
    override val options: List<String> get() = rooms
}

class RoomRecallSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<RoomRecallQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.ROOM_RECALL
    override val pointsPerCorrect: Double = 55.0
    override val targetCorrect: Double = 2.5
    private var placements: List<Pair<String, Int>> = emptyList()
    private var rooms: List<String> = emptyList()
    private val asks = mutableListOf<Int>()
    private var studyEnd = 0L

    override fun generate(): RoomRecallQuestion {
        if (asks.isEmpty()) {
            rooms = ROOMS.shuffled(random).take(if (difficulty >= 6) 5 else 4)
            val count = (4 + difficulty / 2).coerceAtMost(8)
            placements = OBJECTS.shuffled(random).take(count).map { it to random.nextInt(rooms.size) }
            asks += placements.indices.shuffled(random)
            studyEnd = elapsedMs() + 2_000L + count * (900L - difficulty * 40L)
        }
        val (obj, room) = placements[asks.removeAt(0)]
        return RoomRecallQuestion(placements, rooms, obj, studyEnd, room)
    }

    companion object {
        val ROOMS = listOf("Kitchen", "Bedroom", "Bathroom", "Garden", "Hall", "Attic")
        val OBJECTS = listOf("Clock", "Kite", "Teapot", "Drum", "Umbrella", "Globe", "Candle", "Hat", "Book", "Guitar", "Ball", "Plant")
    }
}

/** Order Up: customers place orders from a menu; after a wait, build each order from memory. Items are menu icon numbers. */
data class OrderUpQuestion(val orders: List<Set<Int>>, val customer: Int, val menu: List<Int>, val studyEndMs: Long) : TaskQuestion

class OrderUpSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<OrderUpQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.ORDER_UP
    override val pointsPerCorrect: Double = 80.0
    override val targetCorrect: Double = 2.0
    private var orders: List<Set<Int>> = emptyList()
    private var menu: List<Int> = emptyList()
    private val queue = mutableListOf<Int>()
    private var studyEnd = 0L

    /** Items on the plate being built. */
    val plate: MutableSet<Int> = mutableSetOf()

    override fun generate(): OrderUpQuestion {
        plate.clear()
        if (queue.isEmpty()) {
            menu = (0 until 8).shuffled(random).take(6)
            val customers = 2 + minOf(difficulty / 4, 2)
            val size = if (difficulty >= 5) 3 else 2
            orders = List(customers) { menu.shuffled(random).take(size).toSet() }
            queue += orders.indices
            studyEnd = elapsedMs() + 1_500L + customers * (1_600L - difficulty * 60L)
        }
        return OrderUpQuestion(orders, queue.removeAt(0), menu, studyEnd)
    }

    fun toggle(item: Int) { if (item in current.menu) { if (!plate.remove(item)) plate += item } }

    fun serve(): Boolean {
        val q = current
        val ok = plate == q.orders[q.customer]
        answer(if (ok) 0 else 1)
        return ok
    }
}

/** Rebuild: a pattern of coloured squares (colour 1..k, 0 empty) shows, then you paint it back. */
data class RebuildQuestion(val side: Int, val pattern: List<Int>, val colors: Int, val studyEndMs: Long) : TaskQuestion

class RebuildSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<RebuildQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.REBUILD
    override val pointsPerCorrect: Double = 100.0
    override val targetCorrect: Double = 1.6

    val board: MutableList<Int> = mutableListOf()
    var brush: Int = 1
        private set

    override fun generate(): RebuildQuestion {
        val side = if (difficulty >= 5) 5 else 4
        val colors = if (difficulty >= 7) 3 else if (difficulty >= 3) 2 else 1
        val count = 3 + difficulty / 2 + side - 4
        val pattern = MutableList(side * side) { 0 }
        (0 until side * side).shuffled(random).take(count).forEach { pattern[it] = 1 + random.nextInt(colors) }
        board.clear(); board.addAll(List(side * side) { 0 }); brush = 1
        return RebuildQuestion(side, pattern, colors, elapsedMs() + 1_200L + count * 260L)
    }

    fun pickBrush(c: Int) { if (c in 1..current.colors) brush = c }

    fun paint(cell: Int) { if (cell in board.indices) board[cell] = if (board[cell] == brush) 0 else brush }

    fun check(): Boolean {
        val ok = board == current.pattern
        answer(if (ok) 0 else 1)
        return ok
    }
}

/**
 * Balloon Bank: pump a balloon for points; each pump may pop it, losing the balloon's points.
 * Bank to keep them. Colours differ in risk. Score is the points banked.
 */
class BalloonBankSession(
    difficulty: Int,
    private val random: Random,
    private val clock: Clock,
) : ChallengeSession {
    override val type: ChallengeType = ChallengeType.BALLOON_BANK
    override val difficulty: Int = difficulty.coerceIn(1, 10)
    private val startMs = clock.monotonicMs()

    /** Colour of the balloon in play: 0 calm (pops late), 1 mid, 2 wild (pops early). */
    var color: Int = 0
        private set
    var pumps: Int = 0
        private set
    var banked: Int = 0
        private set
    var popped: Int = 0
        private set
    var balloons: Int = 0
        private set
    /** True right after a pop, until the next balloon is pumped. */
    var lastPopped: Boolean = false
        private set
    private var popAt = 0

    init { next() }

    override val isComplete: Boolean get() = false

    private fun elapsed(): Long = (clock.monotonicMs() - startMs).coerceIn(0L, type.durationMs)
    private val active: Boolean get() = elapsed() < type.durationMs

    private fun next() {
        color = random.nextInt(3)
        pumps = 0
        // Pop point: calm balloons last longest; higher levels narrow the safe range.
        val maxPumps = listOf(16, 10, 6)[color] - difficulty / 4
        popAt = 1 + random.nextInt(maxPumps.coerceAtLeast(3))
    }

    /** Points the balloon holds now. */
    val value: Int get() = pumps * listOf(2, 4, 7)[color]

    fun pump(): Boolean {
        if (!active) return false
        lastPopped = false
        pumps++
        if (pumps >= popAt) { popped++; balloons++; lastPopped = true; next(); return false }
        return true
    }

    fun bank(): Boolean {
        if (!active || pumps == 0) return false
        banked += value
        balloons++
        lastPopped = false
        next()
        return true
    }

    override fun finish(): ChallengeResult {
        val pace = type.paceFactor
        val raw = banked * 2.2 * pace * Scoring.difficultyBonus(difficulty)
        return ChallengeResult(
            type = type, score = Scoring.clampScore(raw),
            performance = (banked * pace / 60.0).coerceIn(0.0, 1.0),
            difficulty = difficulty, correct = balloons - popped, mistakes = popped,
            durationMs = elapsed(), detail = "$banked banked from $balloons balloons", timestampMs = clock.wallMs(),
        )
    }
}

/** Peg Plan: balls on three pegs (room for 3, 2 and 1). Move them so they match the goal. Stacks list ball colours bottom first. */
data class PegPlanQuestion(val start: List<List<Int>>, val goal: List<List<Int>>, val par: Int) : TaskQuestion

class PegPlanSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<PegPlanQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.PEG_PLAN
    override val pointsPerCorrect: Double = 120.0
    override val targetCorrect: Double = 1.4

    val pegs: MutableList<MutableList<Int>> = mutableListOf()
    var picked: Int = -1
        private set
    var moves: Int = 0
        private set

    override fun generate(): PegPlanQuestion {
        val want = (1 + difficulty / 2 + random.nextInt(2)).coerceAtMost(7)
        while (true) {
            val start = randomState()
            val dist = bfs(start)
            val goals = dist.filter { it.value == want }.keys.toList()
            val goal = if (goals.isNotEmpty()) goals.random(random) else dist.maxByOrNull { it.value }!!.key
            val par = dist[goal]!!
            if (par == 0) continue
            pegs.clear(); start.forEach { pegs += it.toMutableList() }; picked = -1; moves = 0
            return PegPlanQuestion(start, goal, par)
        }
    }

    /** Tap a peg: picks its top ball, or drops the picked ball onto it. */
    fun tapPeg(p: Int): Boolean {
        if (p !in 0..2) return false
        if (picked < 0) { if (pegs[p].isNotEmpty()) picked = p; return true }
        if (p == picked) { picked = -1; return true }
        if (pegs[p].size >= CAPACITY[p]) return false
        pegs[p] += pegs[picked].removeAt(pegs[picked].size - 1)
        picked = -1
        moves++
        val q = current
        if (pegs == q.goal) answer(if (moves <= q.par) 0 else 1)
        return true
    }

    fun restart() { pegs.clear(); current.start.forEach { pegs += it.toMutableList() }; picked = -1 }

    private fun randomState(): List<List<Int>> {
        val out = List(3) { mutableListOf<Int>() }
        for (ball in (0 until 3).shuffled(random)) {
            val open = (0..2).filter { out[it].size < CAPACITY[it] }
            out[open.random(random)] += ball
        }
        return out
    }

    private fun bfs(start: List<List<Int>>): Map<List<List<Int>>, Int> {
        val dist = HashMap<List<List<Int>>, Int>()
        dist[start] = 0
        val queue = ArrayDeque(listOf(start))
        while (queue.isNotEmpty()) {
            val s = queue.removeFirst()
            for (a in 0..2) for (b in 0..2) {
                if (a == b || s[a].isEmpty() || s[b].size >= CAPACITY[b]) continue
                val t = s.map { it.toMutableList() }
                t[b] += t[a].removeAt(t[a].size - 1)
                if (t !in dist) { dist[t] = dist[s]!! + 1; queue.addLast(t) }
            }
        }
        return dist
    }

    companion object { val CAPACITY = listOf(3, 2, 1) }
}

/** Truth Tellers: each islander says one thing; honest ones tell the truth, liars never do. */
data class TruthStatement(val speaker: Int, val kind: Int, val a: Int, val b: Int) {
    /** 0 "a is honest", 1 "a is a liar", 2 "a and b are the same kind", 3 "a and b are different". */
    fun holds(honest: List<Boolean>): Boolean = when (kind) {
        0 -> honest[a]
        1 -> !honest[a]
        2 -> honest[a] == honest[b]
        else -> honest[a] != honest[b]
    }
}

data class TruthTellersQuestion(val names: List<String>, val statements: List<TruthStatement>, val honest: List<Boolean>) : TaskQuestion

class TruthTellersSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<TruthTellersQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.TRUTH_TELLERS
    override val pointsPerCorrect: Double = 150.0
    override val targetCorrect: Double = 0.9

    /** The player's marks: true = honest. */
    val marks: MutableList<Boolean> = mutableListOf()

    override fun generate(): TruthTellersQuestion {
        val n = if (difficulty >= 6) 4 else 3
        while (true) {
            val honest = List(n) { random.nextBoolean() }
            val statements = (0 until n).map { s ->
                var st: TruthStatement
                do {
                    // "Same kind" / "different" claims are needed: with only "x is honest / a liar" claims,
                    // swapping everyone's role always fits too, so the answer is never unique.
                    val kind = random.nextInt(4)
                    val a = (0 until n).filter { it != s }.random(random)
                    val b = (0 until n).filter { it != a }.random(random)
                    st = TruthStatement(s, kind, a, b)
                } while (st.holds(honest) != honest[s])
                st
            }
            val fits = (0 until (1 shl n)).map { m -> List(n) { (m shr it) and 1 == 1 } }
                .filter { h -> statements.all { it.holds(h) == h[it.speaker] } }
            if (fits.size == 1) {
                marks.clear(); marks.addAll(List(n) { true })
                return TruthTellersQuestion(NAMES.shuffled(random).take(n), statements, honest)
            }
        }
    }

    fun toggle(i: Int) { if (i in marks.indices) marks[i] = !marks[i] }

    fun check(): Boolean {
        val ok = marks == current.honest
        answer(if (ok) 0 else 1)
        return ok
    }

    companion object { val NAMES = listOf("Ava", "Bo", "Cy", "Di", "Eli", "Fay") }
}

/** Who Has What: match each friend to a pet and a colour from the clues. */
data class WhoClue(val text: String, val check: (IntArray, IntArray) -> Boolean)

data class WhoHasWhatQuestion(val clues: List<String>, val pets: IntArray, val colors: IntArray) : TaskQuestion {
    override fun equals(other: Any?): Boolean = this === other
    override fun hashCode(): Int = clues.hashCode()
}

class WhoHasWhatSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<WhoHasWhatQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.WHO_HAS_WHAT
    override val pointsPerCorrect: Double = 150.0
    override val targetCorrect: Double = 0.9

    /** Player's picks per friend, -1 unset. */
    val petPick: IntArray = IntArray(3) { -1 }
    val colorPick: IntArray = IntArray(3) { -1 }

    override fun generate(): WhoHasWhatQuestion {
        val perms = permutations()
        while (true) {
            val pets = perms.random(random).toIntArray()
            val colors = perms.random(random).toIntArray()
            val pool = buildClues(pets, colors).shuffled(random).toMutableList()
            val chosen = mutableListOf<WhoClue>()
            var fits = perms.flatMap { p -> perms.map { c -> p.toIntArray() to c.toIntArray() } }
            while (fits.size > 1 && pool.isNotEmpty()) {
                val clue = pool.removeAt(0)
                val kept = fits.filter { (p, c) -> clue.check(p, c) }
                if (kept.size < fits.size) { chosen += clue; fits = kept }
            }
            if (fits.size == 1 && chosen.size >= 2 + difficulty / 4) {
                petPick.fill(-1); colorPick.fill(-1)
                return WhoHasWhatQuestion(chosen.map { it.text }, pets, colors)
            }
        }
    }

    fun cyclePet(friend: Int) { if (friend in 0..2) petPick[friend] = (petPick[friend] + 1) % 3 }
    fun cycleColor(friend: Int) { if (friend in 0..2) colorPick[friend] = (colorPick[friend] + 1) % 3 }

    fun check(): Boolean {
        val q = current
        val ok = petPick.contentEquals(q.pets) && colorPick.contentEquals(q.colors)
        answer(if (ok) 0 else 1)
        return ok
    }

    private fun permutations(): List<List<Int>> = listOf(listOf(0, 1, 2), listOf(0, 2, 1), listOf(1, 0, 2), listOf(1, 2, 0), listOf(2, 0, 1), listOf(2, 1, 0))

    private fun buildClues(pets: IntArray, colors: IntArray): List<WhoClue> {
        val out = mutableListOf<WhoClue>()
        for (f in 0..2) for (x in 0..2) {
            val fn = FRIENDS[f]
            if (pets[f] == x) out += WhoClue("$fn has the ${PETS[x]}.") { p, _ -> p[f] == x }
            else out += WhoClue("$fn doesn't have the ${PETS[x]}.") { p, _ -> p[f] != x }
            if (colors[f] != x) out += WhoClue("$fn doesn't like ${COLORS[x]}.") { _, c -> c[f] != x }
        }
        for (x in 0..2) for (y in 0..2) {
            val owner = pets.indexOf(x)
            if (colors[owner] == y) out += WhoClue("The ${PETS[x]}'s owner likes ${COLORS[y]}.") { p, c -> c[p.indexOf(x)] == y }
            else out += WhoClue("The ${PETS[x]}'s owner doesn't like ${COLORS[y]}.") { p, c -> c[p.indexOf(x)] != y }
        }
        return out
    }

    companion object {
        val FRIENDS = listOf("Mia", "Leo", "Zoe")
        val PETS = listOf("cat", "dog", "fish")
        val COLORS = listOf("red", "blue", "green")
    }
}

/** Logic Gates: a circuit as a tree of gates over input switches; flip switches until the bulb lights. */
data class Gate(val kind: Int, val children: List<Int>, val input: Int = -1) {
    companion object { const val INPUT = 0; const val AND = 1; const val OR = 2; const val NOT = 3 }
}

data class LogicGatesQuestion(val gates: List<Gate>, val inputs: Int, val start: List<Boolean>) : TaskQuestion

class LogicGatesSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<LogicGatesQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.LOGIC_GATES
    override val pointsPerCorrect: Double = 90.0
    override val targetCorrect: Double = 1.8
    override val pointsPerMistake: Double = 30.0

    val switches: MutableList<Boolean> = mutableListOf()

    override fun generate(): LogicGatesQuestion {
        val inputs = (2 + difficulty / 3).coerceAtMost(5)
        val depth = 1 + difficulty / 3
        while (true) {
            val gates = mutableListOf<Gate>()
            fun build(d: Int): Int {
                if (d == 0 || (d < depth && random.nextInt(3) == 0)) {
                    gates += Gate(Gate.INPUT, emptyList(), random.nextInt(inputs)); return gates.size - 1
                }
                val kind = if (difficulty >= 3 && random.nextInt(4) == 0) Gate.NOT else 1 + random.nextInt(2)
                val kids = if (kind == Gate.NOT) listOf(build(d - 1)) else listOf(build(d - 1), build(d - 1))
                gates += Gate(kind, kids); return gates.size - 1
            }
            build(depth)
            val used = gates.filter { it.kind == Gate.INPUT }.map { it.input }.toSet()
            if (used.size < inputs.coerceAtMost(2)) continue
            val all = (0 until (1 shl inputs)).map { m -> List(inputs) { (m shr it) and 1 == 1 } }
            val good = all.filter { eval(gates, it) }
            val bad = all.filter { !eval(gates, it) }
            if (good.isEmpty() || bad.isEmpty()) continue
            val start = bad.random(random)
            switches.clear(); switches.addAll(start)
            return LogicGatesQuestion(gates, inputs, start)
        }
    }

    fun flip(i: Int) {
        if (i !in switches.indices) return
        switches[i] = !switches[i]
        if (lit) answer(0)
    }

    val lit: Boolean get() = eval(current.gates, switches)

    fun skip() { answer(1) }

    companion object {
        /** Output of the circuit (root is the last gate). */
        fun eval(gates: List<Gate>, inputs: List<Boolean>): Boolean = value(gates, gates.size - 1, inputs)
        fun value(gates: List<Gate>, i: Int, inputs: List<Boolean>): Boolean {
            val g = gates[i]
            return when (g.kind) {
                Gate.INPUT -> inputs[g.input]
                Gate.AND -> g.children.all { value(gates, it, inputs) }
                Gate.OR -> g.children.any { value(gates, it, inputs) }
                else -> !value(gates, g.children[0], inputs)
            }
        }
    }
}
