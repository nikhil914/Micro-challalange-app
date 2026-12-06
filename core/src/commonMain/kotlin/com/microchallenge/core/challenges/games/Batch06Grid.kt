package com.microchallenge.core.challenges.games

/** Small square-grid helpers shared by the batch 06 puzzles. Cells are row * side + column. */
internal object B6Grid {
    /** Up, right, down and left neighbours of [cell] on a [side] x [side] board. */
    fun around(cell: Int, side: Int): List<Int> {
        val r = cell / side
        val c = cell % side
        val out = ArrayList<Int>(4)
        if (r > 0) out += cell - side
        if (c < side - 1) out += cell + 1
        if (r < side - 1) out += cell + side
        if (c > 0) out += cell - 1
        return out
    }

    /** True when the cells marked in [mask] form one group joined side to side (or there are none). */
    fun joined(mask: BooleanArray, side: Int): Boolean {
        val first = mask.indexOfFirst { it }
        if (first < 0) return true
        val seen = BooleanArray(mask.size)
        val stack = ArrayDeque(listOf(first))
        seen[first] = true
        var count = 1
        while (stack.isNotEmpty()) {
            val x = stack.removeLast()
            for (y in around(x, side)) if (mask[y] && !seen[y]) { seen[y] = true; count++; stack.addLast(y) }
        }
        return count == mask.count { it }
    }

    /** Groups of side-joined cells marked in [mask]. */
    fun groups(mask: BooleanArray, side: Int): List<List<Int>> {
        val seen = BooleanArray(mask.size)
        val out = ArrayList<List<Int>>()
        for (s in mask.indices) {
            if (!mask[s] || seen[s]) continue
            val group = ArrayList<Int>()
            val stack = ArrayDeque(listOf(s))
            seen[s] = true
            while (stack.isNotEmpty()) {
                val x = stack.removeLast()
                group += x
                for (y in around(x, side)) if (mask[y] && !seen[y]) { seen[y] = true; stack.addLast(y) }
            }
            out += group
        }
        return out
    }

    /** Board side for a level: [small] at level 1, growing by one every [every] levels, at most [big]. */
    fun side(difficulty: Int, small: Int, big: Int, every: Int): Int = (small + (difficulty - 1) / every).coerceAtMost(big)
}
