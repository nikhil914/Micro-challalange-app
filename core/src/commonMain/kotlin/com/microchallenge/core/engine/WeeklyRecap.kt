package com.microchallenge.core.engine

import com.microchallenge.core.model.ChallengeType
import com.microchallenge.core.store.KeyValueStore

/** One Monday-to-Sunday week of play. */
data class WeekRecap(
    /** Epoch day of the week's Monday. */
    val weekStart: Long,
    val rounds: Int,
    val daysPlayed: Int,
    val bestType: ChallengeType?,
    val bestScore: Int,
    val newGolds: Int,
    val xp: Int,
) {
    /** Text for the share sheet. No Daily names, so no spoilers. */
    fun shareText(): String = buildString {
        append("My MicroMind week: $rounds round${if (rounds == 1) "" else "s"} on $daysPlayed day${if (daysPlayed == 1) "" else "s"}")
        if (newGolds > 0) append(", $newGolds new gold${if (newGolds == 1) "" else "s"}")
        if (bestType != null) append(", best $bestScore in ${bestType.title}")
        append(".")
    }
}

/**
 * Running totals for this week, rolled over to "last week" when a play lands in a new week.
 * The Play tab shows last week's recap once, from the first open of the new week until the
 * player dismisses it or the week ends.
 */
class WeeklyRecap(private val store: KeyValueStore) {
    companion object {
        private const val CUR = "week_cur"
        private const val LAST = "week_last"
        private const val K_SEEN = "week_recap_seen"
        private const val GOLD = 850

        fun mondayOf(day: Long): Long = day - LocalDays.mondayIndex(day)
    }

    private fun read(prefix: String): Pair<WeekRecap, Int>? {
        val start = store.getLong("${prefix}_start", Long.MIN_VALUE)
        if (start == Long.MIN_VALUE) return null
        val type = ChallengeType.entries.find { it.name == store.getString("${prefix}_best_type") }
        return WeekRecap(
            weekStart = start,
            rounds = store.getInt("${prefix}_rounds"),
            daysPlayed = store.getInt("${prefix}_days").countOneBits(),
            bestType = type,
            bestScore = store.getInt("${prefix}_best"),
            newGolds = store.getInt("${prefix}_golds"),
            xp = store.getInt("${prefix}_xp"),
        ) to store.getInt("${prefix}_days")
    }

    private fun write(prefix: String, r: WeekRecap, daysMask: Int) {
        store.putLong("${prefix}_start", r.weekStart)
        store.putInt("${prefix}_rounds", r.rounds)
        store.putInt("${prefix}_days", daysMask)
        store.putString("${prefix}_best_type", r.bestType?.name.orEmpty())
        store.putInt("${prefix}_best", r.bestScore)
        store.putInt("${prefix}_golds", r.newGolds)
        store.putInt("${prefix}_xp", r.xp)
    }

    /** Adds a finished play to this week's totals. */
    fun onPlay(today: Long, type: ChallengeType, score: Int, previousBest: Int, xp: Int) {
        val monday = mondayOf(today)
        var cur = read(CUR)
        if (cur != null && cur.first.weekStart != monday) {
            write(LAST, cur.first, cur.second)
            cur = null
        }
        val (r, mask) = cur ?: (WeekRecap(monday, 0, 0, null, 0, 0, 0) to 0)
        val better = score > r.bestScore || r.bestType == null
        write(
            CUR,
            r.copy(
                rounds = r.rounds + 1,
                bestType = if (better) type else r.bestType,
                bestScore = if (better) score else r.bestScore,
                newGolds = r.newGolds + if (score >= GOLD && previousBest < GOLD) 1 else 0,
                xp = r.xp + xp,
            ),
            mask or (1 shl LocalDays.mondayIndex(today)),
        )
    }

    /** Last week's recap, if there was play last week and it hasn't been dismissed this week. */
    fun recap(today: Long): WeekRecap? {
        val monday = mondayOf(today)
        if (store.getLong(K_SEEN, Long.MIN_VALUE) == monday) return null
        val lastWeek = monday - 7
        return listOfNotNull(read(CUR)?.first, read(LAST)?.first).firstOrNull { it.weekStart == lastWeek && it.rounds > 0 }
    }

    fun dismiss(today: Long) = store.putLong(K_SEEN, mondayOf(today))
}
