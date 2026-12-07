package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.PuzzleSession
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * Ice Slide: the puck slides on ice until a rock or the edge stops it. Swipe it up, down, left
 * or right so that it comes to rest on the goal. Each slide is a move; par is the fewest slides.
 */
class IceSlideSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : PuzzleSession(ChallengeType.ICE_SLIDE, difficulty, clock) {

    val size: Int = B6Grid.side(this.difficulty, 6, 9, 3)
    private val rocks = BooleanArray(size * size)
    val start: Int
    val goal: Int
    override val par: Int

    /** Where the puck is now. */
    var position: Int
        private set

    /** Squares the puck passed on its last slide, start first (for the slide animation). */
    var lastPath: List<Int> = emptyList()
        private set

    init {
        val window = when (this.difficulty) {
            1 -> 2..3; 2 -> 3..4; 3 -> 4..5; 4 -> 4..6; 5 -> 5..7
            6 -> 6..8; 7 -> 7..9; 8 -> 8..10; 9 -> 9..12; else -> 10..16
        }
        var made: Triple<Int, Int, Int>? = null
        var attempt = 0
        while (made == null) {
            attempt++
            rocks.fill(false)
            val density = 0.12 + 0.01 * this.difficulty
            for (i in rocks.indices) rocks[i] = random.nextDouble() < density
            val from = rocks.indices.filter { !rocks[it] }.random(random)
            val dist = distancesFrom(from)
            val fits = dist.indices.filter { dist[it] in window }
            val pick = when {
                fits.isNotEmpty() -> fits.random(random)
                attempt > 80 -> dist.indices.filter { dist[it] > 0 }.maxByOrNull { dist[it] } ?: -1
                else -> -1
            }
            if (pick >= 0) made = Triple(from, pick, dist[pick])
        }
        start = made.first
        goal = made.second
        par = made.third
        position = start
    }

    fun isRock(cell: Int): Boolean = rocks[cell]

    /** Slides the puck: 0 up, 1 right, 2 down, 3 left. False when it can't move that way. */
    fun slide(direction: Int): Boolean {
        if (!isActive || direction !in 0..3) return false
        val path = slidePath(position, direction)
        if (path.size < 2) return false
        lastPath = path
        position = path.last()
        countMove()
        if (position == goal) markSolved()
        return true
    }

    override fun hint(): Boolean {
        if (!canHint) return false
        val dir = bestDirection() ?: return false
        val path = slidePath(position, dir)
        lastPath = path
        position = path.last()
        countHint()
        if (position == goal) markSolved()
        return true
    }

    override fun detailExtra(): String = "${size}x$size"

    /** Squares from [from] to where a slide in [direction] stops, [from] included. */
    fun slidePath(from: Int, direction: Int): List<Int> {
        val (dr, dc) = STEPS[direction]
        val out = mutableListOf(from)
        var r = from / size
        var c = from % size
        while (true) {
            val nr = r + dr
            val nc = c + dc
            if (nr !in 0 until size || nc !in 0 until size || rocks[nr * size + nc]) break
            r = nr; c = nc
            out += r * size + c
        }
        return out
    }

    private fun distancesFrom(from: Int): IntArray {
        val dist = IntArray(size * size) { -1 }
        dist[from] = 0
        val queue = ArrayDeque(listOf(from))
        while (queue.isNotEmpty()) {
            val x = queue.removeFirst()
            for (d in 0..3) {
                val to = slidePath(x, d).last()
                if (dist[to] < 0) { dist[to] = dist[x] + 1; queue.addLast(to) }
            }
        }
        return dist
    }

    /** First slide of a shortest route from the puck to the goal. */
    private fun bestDirection(): Int? {
        // Distances to the goal are found by searching forward from each first slide.
        var best: Int? = null
        var bestLen = Int.MAX_VALUE
        for (d in 0..3) {
            val to = slidePath(position, d).last()
            if (to == position) continue
            val len = if (to == goal) 0 else distancesFrom(to)[goal].let { if (it < 0) Int.MAX_VALUE else it }
            if (len < bestLen) { bestLen = len; best = d }
        }
        return best
    }

    companion object {
        private val STEPS = listOf(-1 to 0, 0 to 1, 1 to 0, 0 to -1)
    }
}
