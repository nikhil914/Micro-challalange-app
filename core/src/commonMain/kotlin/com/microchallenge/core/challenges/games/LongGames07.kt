package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.ChallengeSession
import com.microchallenge.core.challenges.Scoring
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeResult
import com.microchallenge.core.model.ChallengeType
import kotlin.math.abs
import kotlin.random.Random

// Batch 07: ten more long (60 / 90 s) games. Two run a small fixed-step simulation
// (Train Switch, Sky Control), three are study-then-answer games on [StudyAskSession],
// two are multi-step tasks on [QuizSession] (success = answer(0), miss = answer(1)),
// and the rest are plain quizzes.

/** A multi-step task: the only "options" are success (0) and miss (1). */
interface B7Task : QuizQuestion {
    override val options: List<String> get() = listOf("Done", "Missed")
    override val answerIndex: Int get() = 0
}

/** Four distinct numeric options containing [right]; returns the labels and the right index. */
internal fun b7Options(random: Random, right: Int, candidates: List<Int>, min: Int = 0): Pair<List<String>, Int> {
    val set = linkedSetOf(right)
    for (c in candidates.shuffled(random)) if (set.size < 4 && c >= min) set += c
    var spread = 1
    while (set.size < 4) {
        val c = right + if (random.nextBoolean()) spread else -spread
        if (c >= min) set += c
        spread++
    }
    val list = set.toList().shuffled(random)
    return list.map { it.toString() } to list.indexOf(right)
}

/**
 * Base for the two simulation games: advances a fixed 16 ms step up to the round clock
 * whenever the screen calls [update] (and before every input), so play is deterministic
 * for a given seed and input timing.
 */
abstract class B7SimSession(difficulty: Int, protected val random: Random, protected val clock: Clock) : ChallengeSession {
    final override val difficulty: Int = difficulty.coerceIn(1, 10)
    private val startMs = clock.monotonicMs()
    override val isComplete: Boolean get() = false

    /** Simulated time in ms. */
    var simMs: Long = 0L
        private set
    var correct: Int = 0
        private set
    var mistakes: Int = 0
        private set
    var streak: Int = 0
        private set
    /** Bumps on every scored event; the last one's result is [lastGood]. */
    var events: Int = 0
        private set
    var lastGood: Boolean? = null
        private set

    protected abstract val pointsPerGood: Double
    protected abstract val pointsPerBad: Double
    /** Good events per 10 s for a full-performance run. */
    protected abstract val targetGood: Double

    fun elapsed(): Long = (clock.monotonicMs() - startMs).coerceIn(0L, type.durationMs)

    fun update() {
        val to = elapsed()
        while (simMs + STEP_MS <= to) {
            simMs += STEP_MS
            step(STEP_MS)
        }
    }

    protected abstract fun step(dt: Long)

    protected fun score(good: Boolean) {
        if (good) { correct++; streak++ } else { mistakes++; streak = 0 }
        lastGood = good
        events++
    }

    protected open fun detail(): String = "$correct right · $mistakes wrong"

    override fun finish(): ChallengeResult {
        update()
        val pace = type.paceFactor
        val raw = (correct * pointsPerGood - mistakes * pointsPerBad) * pace * Scoring.difficultyBonus(difficulty)
        val acc = Scoring.accuracy(correct, mistakes)
        return ChallengeResult(
            type = type, score = Scoring.clampScore(raw),
            performance = ((correct * pace / targetGood) * acc).coerceIn(0.0, 1.0),
            difficulty = difficulty, correct = correct, mistakes = mistakes,
            durationMs = elapsed(), detail = detail(), timestampMs = clock.wallMs(),
        )
    }

    companion object { const val STEP_MS = 16L }
}

/** A train on the line: [y] runs 0..1 down the trunk; once [station] is set it rolls out along that branch ([out] 0..1). */
class B7Train(val id: Int, val color: Int) {
    var y: Float = 0f
        internal set
    var station: Int = -1
        internal set
    var out: Float = 0f
        internal set
    var good: Boolean = false
        internal set
}

/**
 * Train Switch: a trunk line runs down the screen with [switchCount] switches. A switch that is on sends
 * the next train passing it to its side station; a train that passes every switch reaches the last
 * station. Get each train to the station of its colour.
 */
class TrainSwitchSession(difficulty: Int, random: Random, clock: Clock) : B7SimSession(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.TRAIN_SWITCH
    override val pointsPerGood: Double = 30.0
    override val pointsPerBad: Double = 20.0
    override val targetGood: Double = 2.4

    val switchCount: Int = when { this.difficulty >= 7 -> 4; this.difficulty >= 4 -> 3; else -> 2 }
    /** Colour of each station: index i < switchCount is switch i's side station, the last is the end of the line. */
    val stations: List<Int> = (0..5).shuffled(random).take(switchCount + 1)
    val switches: BooleanArray = BooleanArray(switchCount)
    val trains: MutableList<B7Train> = mutableListOf()

    private val travelMs = 7000L - this.difficulty * 350L
    private val gapMs get() = (3600L - this.difficulty * 200L - simMs / 40).coerceAtLeast(1300L)
    private var nextSpawn = 400L
    private var nextId = 0

    /** Where switch [i] sits on the trunk, 0..1. */
    fun switchY(i: Int): Float = (i + 1f) / (switchCount + 1f)

    fun toggle(i: Int) {
        update()
        if (i in switches.indices && elapsed() < type.durationMs) switches[i] = !switches[i]
    }

    override fun step(dt: Long) {
        if (simMs >= nextSpawn) {
            trains += B7Train(nextId++, stations.random(random))
            nextSpawn = simMs + gapMs + random.nextLong(0, 900)
        }
        val it = trains.iterator()
        while (it.hasNext()) {
            val t = it.next()
            if (t.station >= 0) {
                t.out += dt / 700f
                if (t.out >= 1f) it.remove()
                continue
            }
            val ny = t.y + dt.toFloat() / travelMs
            var to = -1
            for (i in 0 until switchCount) {
                val sy = switchY(i)
                if (t.y < sy && ny >= sy && switches[i]) { to = i; break }
            }
            if (to < 0 && ny >= 1f) to = switchCount
            if (to >= 0) {
                t.y = if (to < switchCount) switchY(to) else 1f
                t.station = to
                t.good = stations[to] == t.color
                score(t.good)
            } else t.y = ny
        }
    }

    override fun detail(): String = "$correct of ${correct + mistakes} trains home"
}

/** A plane on approach to [runway]: [flown] counts up to the approach time; held planes circle and burn [holdMs]. */
class B7Plane(val id: Int, val runway: Int) {
    var flown: Long = 0L
        internal set
    var held: Boolean = false
        internal set
    var holdMs: Long = 0L
        internal set
}

/**
 * Sky Control: planes fly in toward two runways. Two landings on one runway closer than [separationMs]
 * is a near miss. Tap a plane to hold it (it circles) and again to clear it. Held planes run low on fuel
 * and must land once [fuelMs] is spent.
 */
class SkyControlSession(difficulty: Int, random: Random, clock: Clock) : B7SimSession(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.SKY_CONTROL
    override val pointsPerGood: Double = 26.0
    override val pointsPerBad: Double = 30.0
    override val targetGood: Double = 2.2

    val approachMs: Long = 9000L - this.difficulty * 300L
    val separationMs: Long = 2000L + this.difficulty * 60L
    val fuelMs: Long = 6000L - this.difficulty * 250L
    val planes: MutableList<B7Plane> = mutableListOf()
    /** Sim time of the last landing on each runway. */
    val lastLanding: LongArray = longArrayOf(-100_000L, -100_000L)
    private var nextSpawn = 300L
    private var nextId = 0

    /** 0..1 of the approach flown. */
    fun progress(p: B7Plane): Float = (p.flown.toFloat() / approachMs).coerceIn(0f, 1f)

    /** 0..1 of the fuel left for holding. */
    fun fuel(p: B7Plane): Float = (1f - p.holdMs.toFloat() / fuelMs).coerceIn(0f, 1f)

    fun tap(id: Int) {
        update()
        if (elapsed() >= type.durationMs) return
        val p = planes.firstOrNull { it.id == id } ?: return
        if (p.held) p.held = false else if (p.holdMs < fuelMs) p.held = true
    }

    override fun step(dt: Long) {
        if (simMs >= nextSpawn) {
            planes += B7Plane(nextId++, random.nextInt(2))
            nextSpawn = simMs + (2300L - difficulty * 110L) + random.nextLong(0, 1400)
        }
        val it = planes.iterator()
        while (it.hasNext()) {
            val p = it.next()
            if (p.held) {
                p.holdMs += dt
                if (p.holdMs >= fuelMs) p.held = false
                continue
            }
            p.flown += dt
            if (p.flown >= approachMs) {
                val ok = simMs - lastLanding[p.runway] >= separationMs
                lastLanding[p.runway] = simMs
                score(ok)
                it.remove()
            }
        }
    }

    override fun detail(): String = "$correct safe landings · $mistakes near misses"
}

/** Domino Chain: lay every domino in one line so touching ends match. Dominoes are (a, b) pairs. */
data class DominoChainQuestion(val dominoes: List<Pair<Int, Int>>) : B7Task

class DominoChainSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<DominoChainQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.DOMINO_CHAIN
    override val pointsPerCorrect: Double = 120.0
    override val targetCorrect: Double = 1.0
    override val pointsPerMistake: Double = 30.0

    /** The chain left to right: domino index and whether it is laid flipped (b, a). */
    val chain: MutableList<Pair<Int, Boolean>> = mutableListOf()

    override fun generate(): DominoChainQuestion {
        chain.clear()
        val n = 4 + difficulty / 2
        val top = if (difficulty >= 6) 6 else 5
        while (true) {
            val used = HashSet<Pair<Int, Int>>()
            var v = random.nextInt(top + 1)
            val list = mutableListOf<Pair<Int, Int>>()
            var tries = 0
            while (list.size < n && tries < 200) {
                tries++
                val w = random.nextInt(top + 1)
                val key = minOf(v, w) to maxOf(v, w)
                if (key in used) continue
                used += key
                list += v to w
                v = w
            }
            if (list.size < n) continue
            return DominoChainQuestion(list.shuffled(random).map { if (random.nextBoolean()) it.second to it.first else it })
        }
    }

    fun ends(): Pair<Int, Int>? {
        if (chain.isEmpty()) return null
        val d = current.dominoes
        val (fi, ff) = chain.first()
        val (li, lf) = chain.last()
        val left = if (ff) d[fi].second else d[fi].first
        val right = if (lf) d[li].first else d[li].second
        return left to right
    }

    /** Lays domino [i] on the right end if it fits, else the left end. Returns false when it fits nowhere. */
    fun place(i: Int): Boolean {
        val d = current.dominoes
        if (i !in d.indices || chain.any { it.first == i }) return false
        val (a, b) = d[i]
        val e = ends()
        when {
            e == null -> chain += i to false
            a == e.second -> chain += i to false
            b == e.second -> chain += i to true
            b == e.first -> chain.add(0, i to false)
            a == e.first -> chain.add(0, i to true)
            else -> return false
        }
        if (chain.size == d.size) answer(0)
        return true
    }

    /** Takes back the domino at the left (true) or right end. */
    fun takeBack(left: Boolean) {
        if (chain.isEmpty()) return
        if (left) chain.removeAt(0) else chain.removeAt(chain.size - 1)
    }

    fun skip() { answer(1) }
}

/** A Busy Day rule over event indices; [kind]: 0 a before b, 1 a right after b, 2 a in the morning, 3 a in the afternoon, 4 a not at slot s, 5 a and b not next to each other, 6 a at slot s. */
data class BusyRule(val kind: Int, val a: Int, val b: Int = -1, val slot: Int = -1)

/** Busy Day: put each event in a time slot so every rule holds. [morning] slots come before lunch. */
data class BusyDayQuestion(val events: List<String>, val slots: List<String>, val morning: Int, val rules: List<BusyRule>) : B7Task

class BusyDaySession(difficulty: Int, random: Random, clock: Clock) : QuizSession<BusyDayQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.BUSY_DAY
    override val pointsPerCorrect: Double = 130.0
    override val targetCorrect: Double = 0.9
    override val pointsPerMistake: Double = 30.0

    /** Event placed in each slot, -1 when empty. */
    val plan: IntArray = IntArray(5) { -1 }
    var picked: Int = -1
        private set
    /** Rules broken by the last failed check (empty otherwise). */
    var broken: List<Int> = emptyList()
        private set
    private var failedChecks = 0

    override fun generate(): BusyDayQuestion {
        val n = if (difficulty >= 5) 5 else 4
        val slots = if (n == 5) listOf("9:00", "10:00", "11:00", "1:00", "2:00") else listOf("9:00", "10:00", "1:00", "2:00")
        val morning = if (n == 5) 3 else 2
        val events = EVENTS.shuffled(random).take(n)
        val perms = permutations(n)
        while (true) {
            val answer = perms.random(random) // answer[slot] = event
            val pos = IntArray(n).also { p -> answer.forEachIndexed { s, e -> p[e] = s } }
            val rules = mutableListOf<BusyRule>()
            var left = perms
            var guard = 0
            while (left.size > 1 && guard++ < 60) {
                val r = randomRule(n, pos, morning) ?: continue
                val next = left.filter { holds(r, it, morning) }
                if (next.size < left.size) { rules += r; left = next }
            }
            if (left.size != 1) continue
            plan.fill(-1); picked = -1; broken = emptyList(); failedChecks = 0
            return BusyDayQuestion(events, slots, morning, rules.shuffled(random))
        }
    }

    private fun randomRule(n: Int, pos: IntArray, morning: Int): BusyRule? {
        val a = random.nextInt(n)
        var b = random.nextInt(n)
        if (b == a) b = (a + 1) % n
        return when (random.nextInt(if (difficulty >= 4) 7 else 5)) {
            0 -> if (pos[a] < pos[b]) BusyRule(0, a, b) else BusyRule(0, b, a)
            1 -> if (abs(pos[a] - pos[b]) == 1) (if (pos[a] == pos[b] + 1) BusyRule(1, a, b) else BusyRule(1, b, a)) else null
            2, 3 -> if (pos[a] < morning) BusyRule(2, a) else BusyRule(3, a)
            4 -> BusyRule(4, a, slot = (pos[a] + 1 + random.nextInt(n - 1)) % n)
            5 -> if (abs(pos[a] - pos[b]) > 1) BusyRule(5, a, b) else null
            else -> if (difficulty >= 7) null else BusyRule(6, a, slot = pos[a])
        }
    }

    fun pick(event: Int) { picked = if (picked == event) -1 else event }

    /** Puts the picked event in [slot], or clears the slot when nothing is picked. */
    fun tapSlot(slot: Int) {
        val q = current
        if (slot !in q.slots.indices) return
        broken = emptyList()
        if (picked < 0) { plan[slot] = -1; return }
        for (s in plan.indices) if (plan[s] == picked) plan[s] = -1
        plan[slot] = picked
        picked = -1
    }

    val full: Boolean get() = (0 until current.slots.size).all { plan[it] >= 0 }

    /** Checks a full plan: right → next day; wrong once → shows the broken rules; wrong twice → a miss. */
    fun check(): Boolean {
        val q = current
        if (!full) return false
        val order = List(q.slots.size) { plan[it] }
        broken = q.rules.indices.filter { !holds(q.rules[it], order, q.morning) }
        if (broken.isEmpty()) { answer(0); return true }
        failedChecks++
        if (failedChecks >= 2) answer(1)
        return false
    }

    fun skip() { answer(1) }

    fun ruleText(r: BusyRule): String {
        val e = current.events
        val s = current.slots
        return when (r.kind) {
            0 -> "${e[r.a]} before ${e[r.b]}"
            1 -> "${e[r.a]} right after ${e[r.b]}"
            2 -> "${e[r.a]} before lunch"
            3 -> "${e[r.a]} after lunch"
            4 -> "${e[r.a]} not at ${s[r.slot]}"
            5 -> "${e[r.a]} and ${e[r.b]} not back to back"
            else -> "${e[r.a]} at ${s[r.slot]}"
        }
    }

    companion object {
        val EVENTS = listOf("Gym", "Call", "Dentist", "Ana", "Ben", "Shop", "Study")

        /** True when [order] (order[slot] = event) keeps rule [r]. */
        fun holds(r: BusyRule, order: List<Int>, morning: Int): Boolean {
            val pa = order.indexOf(r.a)
            val pb = if (r.b >= 0) order.indexOf(r.b) else -1
            return when (r.kind) {
                0 -> pa < pb
                1 -> pa == pb + 1
                2 -> pa < morning
                3 -> pa >= morning
                4 -> pa != r.slot
                5 -> abs(pa - pb) > 1
                else -> pa == r.slot
            }
        }

        fun permutations(n: Int): List<List<Int>> {
            if (n == 0) return listOf(emptyList())
            return permutations(n - 1).flatMap { p -> (0..p.size).map { i -> p.toMutableList().apply { add(i, n - 1) } } }
        }
    }
}

/** A landmark on the City Map grid. */
data class CityLandmark(val name: String, val col: Int, val row: Int)

data class CityMapScene(val size: Int, val landmarks: List<CityLandmark>)

/** "Start at [start] facing up, then follow [steps]": where do you end up? */
data class CityMapQuestion(val start: String, val steps: List<String>, override val options: List<String>, override val answerIndex: Int) : QuizQuestion

class CityMapSession(difficulty: Int, random: Random, clock: Clock) : StudyAskSession<CityMapScene, CityMapQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.CITY_MAP
    override val studyMs: Long = 9000L - this.difficulty * 400L
    override val pointsPerCorrect: Double = 70.0
    override val targetCorrect: Double = 1.0

    override fun newScene(): Pair<CityMapScene, List<CityMapQuestion>> {
        while (true) {
            val size = if (difficulty >= 5) 5 else 4
            val cells = (0 until size * size).shuffled(random).take(if (difficulty >= 5) 7 else 6)
            val names = PLACES.shuffled(random).take(cells.size)
            val marks = cells.mapIndexed { i, c -> CityLandmark(names[i], c % size, c / size) }
            val qs = mutableListOf<CityMapQuestion>()
            var tries = 0
            while (qs.size < 2 && tries++ < 300) route(size, marks)?.let { q -> if (qs.none { it.start == q.start }) qs += q }
            if (qs.size == 2) return CityMapScene(size, marks) to qs
        }
    }

    private fun route(size: Int, marks: List<CityLandmark>): CityMapQuestion? {
        val start = marks.random(random)
        var c = start.col
        var r = start.row
        var dir = 0 // 0 up, 1 right, 2 down, 3 left
        val steps = mutableListOf<String>()
        val legs = 2 + difficulty / 4
        for (leg in 0 until legs) {
            if (leg > 0) {
                val right = random.nextBoolean()
                dir = (dir + if (right) 1 else 3) % 4
                steps += if (right) "turn right" else "turn left"
            }
            val dc = intArrayOf(0, 1, 0, -1)[dir]
            val dr = intArrayOf(-1, 0, 1, 0)[dir]
            var room = 0
            while (c + dc * (room + 1) in 0 until size && r + dr * (room + 1) in 0 until size) room++
            if (room == 0) return null
            val go = 1 + random.nextInt(minOf(room, 3))
            c += dc * go; r += dr * go
            steps += "go $go"
        }
        val end = marks.firstOrNull { it.col == c && it.row == r } ?: return null
        if (end == start) return null
        val others = marks.filter { it != end }.shuffled(random).take(3).map { it.name }
        val opts = (others + end.name).shuffled(random)
        return CityMapQuestion(start.name, steps, opts, opts.indexOf(end.name))
    }

    companion object {
        val PLACES = listOf("Park", "School", "Bank", "Cafe", "Library", "Museum", "Station", "Bakery", "Zoo", "Pool")
    }
}

/** Cipher Shift: [example] encodes to [exampleCode]; decode [code]. */
data class CipherShiftQuestion(val example: String, val exampleCode: String, val code: String, override val options: List<String>, override val answerIndex: Int) : QuizQuestion

class CipherShiftSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<CipherShiftQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.CIPHER_SHIFT
    override val pointsPerCorrect: Double = 60.0
    override val targetCorrect: Double = 1.0
    override val pointsPerMistake: Double = 30.0

    override fun generate(): CipherShiftQuestion {
        // Key: shift by k (k may be negative from level 4); from level 7 sometimes a mirror alphabet (A<->Z).
        val mirror = difficulty >= 7 && random.nextInt(3) == 0
        val k = if (difficulty >= 4) listOf(-3, -2, -1, 1, 2, 3, 4, 5).random(random) else random.nextInt(1, 4)
        val enc = { w: String -> encode(w, k, mirror) }
        val ex = WORDS.random(random)
        var w = WORDS.random(random)
        while (w == ex) w = WORDS.random(random)
        val sameLength = WORDS.filter { it.length == w.length && it != w && it != ex }.shuffled(random)
        val opts = linkedSetOf(w)
        if (!mirror) opts += encode(enc(w), -(k + 1), false) // decoded one letter off
        for (s in sameLength) if (opts.size < 4) opts += s
        for (s in WORDS.shuffled(random)) if (opts.size < 4 && s != ex) opts += s
        val list = opts.toList().shuffled(random)
        return CipherShiftQuestion(ex, enc(ex), enc(w), list, list.indexOf(w))
    }

    companion object {
        val WORDS = listOf("CAT", "DOG", "SUN", "MAP", "HAT", "BOX", "FISH", "BIRD", "TREE", "CAKE", "MOON", "STAR", "LAMP", "SHIP", "FROG", "RAIN", "BELL", "KITE", "ROSE", "WOLF", "APPLE", "TRAIN", "HOUSE", "CLOUD", "LEMON")

        fun encode(w: String, k: Int, mirror: Boolean): String = buildString {
            for (ch in w) {
                val i = ch - 'A'
                val j = if (mirror) 25 - i else ((i + k) % 26 + 26) % 26
                append('A' + j)
            }
        }
    }
}

data class PriceItem(val name: String, val price: Int)

/** A basket: quantity of each item index. */
data class PriceMemoryQuestion(val basket: List<Pair<Int, Int>>, override val options: List<String>, override val answerIndex: Int) : QuizQuestion

class PriceMemorySession(difficulty: Int, random: Random, clock: Clock) : StudyAskSession<List<PriceItem>, PriceMemoryQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.PRICE_MEMORY
    override val studyMs: Long = 7000L - this.difficulty * 250L
    override val pointsPerCorrect: Double = 60.0
    override val targetCorrect: Double = 1.2

    override fun newScene(): Pair<List<PriceItem>, List<PriceMemoryQuestion>> {
        val n = if (difficulty >= 6) 5 else 4
        val top = 5 + difficulty
        val items = ITEMS.shuffled(random).take(n).map { PriceItem(it, random.nextInt(1, top + 1)) }
        val qs = List(2) {
            val lines = (0 until n).shuffled(random).take(if (difficulty >= 4) 3 else 2).sorted()
                .map { it to if (difficulty >= 3) random.nextInt(1, 4) else 1 }
            val total = lines.sumOf { (i, q) -> items[i].price * q }
            val near = lines.map { (i, _) -> total + items[i].price } + lines.map { (i, _) -> total - items[i].price } + listOf(total + 1, total - 1, total + 2)
            val (opts, ans) = b7Options(random, total, near, min = 1)
            PriceMemoryQuestion(lines, opts, ans)
        }
        return items to qs
    }

    companion object {
        val ITEMS = listOf("Apple", "Milk", "Bread", "Eggs", "Cheese", "Juice", "Rice", "Tea", "Soap", "Honey")
    }
}

/** Recipe Scale: [amount] [unit] of [ingredient] serves [serves]; how much for [people]? */
data class RecipeScaleQuestion(val ingredient: String, val unit: String, val amount: Int, val serves: Int, val people: Int, override val options: List<String>, override val answerIndex: Int) : QuizQuestion

class RecipeScaleSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<RecipeScaleQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.RECIPE_SCALE
    override val pointsPerCorrect: Double = 50.0
    override val targetCorrect: Double = 1.4
    override val pointsPerMistake: Double = 30.0

    override fun generate(): RecipeScaleQuestion {
        val serves = if (difficulty >= 6) listOf(2, 4, 6).random(random) else 4
        val people = listOf(2, 3, 6, 8, 10, 12, 5).filter { it != serves && (difficulty >= 4 || it % 2 == 0 || it == 3) }.random(random)
        val (name, unit, step) = INGREDIENTS.random(random)
        // amount must make amount * people / serves whole
        val g = gcd(serves, people)
        val base = serves / g
        val mult = (1 + random.nextInt(2 + difficulty / 2)) * base
        val amount = mult * step
        val right = amount * people / serves
        val wrong = listOf(amount + (people - serves) * step, amount * people, right + step, right - step, right + base * step, amount)
        val (opts, ans) = b7Options(random, right, wrong.filter { it != right }, min = 1)
        return RecipeScaleQuestion(name, unit, amount, serves, people, opts, ans)
    }

    private fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)

    companion object {
        val INGREDIENTS = listOf(Triple("flour", "g", 50), Triple("milk", "ml", 50), Triple("eggs", "", 1), Triple("sugar", "g", 25), Triple("butter", "g", 10), Triple("rice", "g", 100))
    }
}

/** Sum Pyramid: rows from the top; each block is the sum of the two below it. [hidden] is the "?" block. */
data class SumPyramidQuestion(val rows: List<List<Int>>, val hidden: Pair<Int, Int>, override val options: List<String>, override val answerIndex: Int) : QuizQuestion

class SumPyramidSession(difficulty: Int, random: Random, clock: Clock) : QuizSession<SumPyramidQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.SUM_PYRAMID
    override val pointsPerCorrect: Double = 50.0
    override val targetCorrect: Double = 1.4
    override val pointsPerMistake: Double = 30.0

    override fun generate(): SumPyramidQuestion {
        val n = if (difficulty >= 4) 4 else 3
        val base = List(n) { random.nextInt(1, 4 + difficulty * 2) }
        val rows = mutableListOf(base)
        while (rows.first().size > 1) { val b = rows.first(); rows.add(0, List(b.size - 1) { b[it] + b[it + 1] }) }
        // Low levels hide an upper block (add); higher ones can hide a lower block (subtract).
        val row = if (difficulty >= 3 && random.nextBoolean()) random.nextInt(1, n) else random.nextInt(0, n - 1)
        val col = random.nextInt(rows[row].size)
        val right = rows[row][col]
        val (opts, ans) = b7Options(random, right, listOf(right + 1, right - 1, right + 2, right - 2, right + 10, right - 10), min = 0)
        return SumPyramidQuestion(rows, row to col, opts, ans)
    }
}

/** A face: hair 0..3, hat 0..2 (none, cap, top hat), glasses 0..1, beard 0..1, shirt 0..3. */
data class SuspectFace(val hair: Int, val hat: Int, val glasses: Int, val beard: Int, val shirt: Int) {
    fun feature(i: Int): Int = when (i) { 0 -> hair; 1 -> hat; 2 -> glasses; 3 -> beard; else -> shirt }
    fun with(i: Int, v: Int): SuspectFace = when (i) { 0 -> copy(hair = v); 1 -> copy(hat = v); 2 -> copy(glasses = v); 3 -> copy(beard = v); else -> copy(shirt = v) }
}

/** The witness statement: which features of [suspect] are described. */
data class SuspectScene(val suspect: SuspectFace, val described: List<Int>)

data class SuspectLineupQuestion(val faces: List<SuspectFace>, override val answerIndex: Int) : QuizQuestion {
    override val options: List<String> get() = faces.indices.map { "${it + 1}" }
}

class SuspectLineupSession(difficulty: Int, random: Random, clock: Clock) : StudyAskSession<SuspectScene, SuspectLineupQuestion>(difficulty, random, clock) {
    override val type: ChallengeType = ChallengeType.SUSPECT_LINEUP
    override val studyMs: Long = 5000L + featureCount * 300L - this.difficulty * 150L
    override val pointsPerCorrect: Double = 60.0
    override val targetCorrect: Double = 1.0

    private val featureCount get() = when { difficulty >= 7 -> 5; difficulty >= 4 -> 4; else -> 3 }

    override fun newScene(): Pair<SuspectScene, List<SuspectLineupQuestion>> {
        val suspect = randomFace()
        val described = (0 until 5).shuffled(random).take(featureCount).sorted()
        val faces = mutableListOf(suspect)
        while (faces.size < 4) {
            var f = randomFace()
            // Copy the described features, then break one (at high levels only one) so each decoy is close.
            for (i in described) f = f.with(i, suspect.feature(i))
            val breaks = if (difficulty >= 5) 1 else 1 + random.nextInt(2)
            for (i in described.shuffled(random).take(breaks)) {
                var v = random.nextInt(RANGES[i])
                while (v == suspect.feature(i)) v = random.nextInt(RANGES[i])
                f = f.with(i, v)
            }
            if (f !in faces) faces += f
        }
        val order = faces.shuffled(random)
        return SuspectScene(suspect, described) to listOf(SuspectLineupQuestion(order, order.indexOf(suspect)))
    }

    private fun randomFace() = SuspectFace(random.nextInt(4), random.nextInt(3), random.nextInt(2), random.nextInt(2), random.nextInt(4))

    companion object {
        val RANGES = intArrayOf(4, 3, 2, 2, 4)
        val HAIR = listOf("black hair", "red hair", "blond hair", "grey hair")
        val HAT = listOf("no hat", "a cap", "a top hat")
        val SHIRT = listOf("a blue shirt", "a green shirt", "a red shirt", "a yellow shirt")

        fun describe(f: SuspectFace, i: Int): String = when (i) {
            0 -> HAIR[f.hair]
            1 -> HAT[f.hat]
            2 -> if (f.glasses == 1) "glasses" else "no glasses"
            3 -> if (f.beard == 1) "a beard" else "no beard"
            else -> SHIRT[f.shirt]
        }
    }
}
