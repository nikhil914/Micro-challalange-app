package com.microchallenge.core.engine

import com.microchallenge.core.model.ChallengeType
import com.microchallenge.core.model.Skill
import com.microchallenge.core.store.KeyValueStore
import kotlin.random.Random

/** One kind of daily mission. [skill] is set only for [Kind.SKILL_SILVER]. */
data class Mission(val kind: Kind, val skill: Skill? = null) {
    enum class Kind { NEW_GAME, SKILL_SILVER, HOT_RUN, BEAT_BEST, UNTIMED, ROUNDS, DAILY, GOLD }

    val text: String get() = when (kind) {
        Kind.NEW_GAME -> "Play a game you've never played"
        Kind.SKILL_SILVER -> "Get silver or better in a ${skillName(skill)} game"
        Kind.HOT_RUN -> "Score 700+ twice in a row"
        Kind.BEAT_BEST -> "Beat one of your best scores"
        Kind.UNTIMED -> "Solve a no-time-limit puzzle"
        Kind.ROUNDS -> "Play ${DailyMissions.ROUNDS_GOAL} rounds"
        Kind.DAILY -> "Play today's Daily"
        Kind.GOLD -> "Get gold in any game"
    }

    /** Stored form: "SKILL_SILVER.MEMORY", "DAILY". */
    fun encode(): String = if (skill == null) kind.name else "${kind.name}.${skill.name}"

    companion object {
        fun decode(s: String): Mission? {
            val kind = Kind.entries.find { it.name == s.substringBefore('.') } ?: return null
            val skill = if ('.' in s) Skill.entries.find { it.name == s.substringAfter('.') } else null
            if (kind == Kind.SKILL_SILVER && skill == null) return null
            return Mission(kind, skill)
        }

        private fun skillName(skill: Skill?): String = skill?.name?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "any"
    }
}

/** What one finished play did, for checking missions. */
data class PlayFacts(
    val type: ChallengeType,
    val score: Int,
    /** First time this game was played. */
    val firstPlayOfGame: Boolean,
    /** Beat an earlier best (not a first play). */
    val beatBest: Boolean,
    /** Hot-run length after this play. */
    val combo: Int,
    /** Rounds played today, this one included. */
    val roundsToday: Int,
    /** Today's Daily, not a past one. */
    val todaysDaily: Boolean,
)

/** One mission on the board. */
data class MissionView(val mission: Mission, val done: Boolean) {
    val text: String get() = mission.text
}

/** Today's missions as the Play tab shows them. */
data class MissionBoard(
    val missions: List<MissionView>,
    /** One swap a day, for a mission that isn't done yet. */
    val canSwap: Boolean,
    /** Monday..Sunday of this week: true where all three missions were done. */
    val week: List<Boolean>,
) {
    val doneCount: Int get() = missions.count { it.done }
    val allDone: Boolean get() = missions.isNotEmpty() && missions.all { it.done }
}

/** Missions finished by one play, for the result screen. */
data class MissionUpdate(val completed: List<Mission>, val bonusXp: Int) {
    companion object { val NONE = MissionUpdate(emptyList(), 0) }
}

/**
 * Three small missions a day, picked once per day from a seed of the epoch day (so they
 * work offline) and saved, so a later change in progress cannot reshuffle them. Only plays
 * made that day count. All three done gives [BONUS_XP] and a dot in the week's track.
 * Nothing is lost for skipping them.
 */
class DailyMissions(private val store: KeyValueStore) {
    companion object {
        const val COUNT = 3
        const val BONUS_XP = 50
        const val ROUNDS_GOAL = 3
        /** Days kept in the "all done" list: enough for this week and last. */
        private const val PERFECT_DAYS_KEPT = 14
        private const val K_DAY = "missions_day"
        private const val K_LIST = "missions_list"
        private const val K_DONE = "missions_done"
        private const val K_SWAPPED = "missions_swapped"
        private const val K_PERFECT = "missions_perfect_days"
        private const val K_PERFECT_TOTAL = "missions_perfect_total"
        private const val K_PERFECT_WEEKS = "missions_perfect_weeks"

        /** Picks [count] distinct missions for [day]; a different [salt] gives other picks (used by a swap). */
        fun pick(day: Long, allGamesPlayed: Boolean, exclude: Set<Mission> = emptySet(), count: Int = COUNT, salt: Int = 0): List<Mission> {
            val pool = buildList {
                if (!allGamesPlayed) add(Mission(Mission.Kind.NEW_GAME))
                Skill.entries.forEach { add(Mission(Mission.Kind.SKILL_SILVER, it)) }
                add(Mission(Mission.Kind.HOT_RUN))
                add(Mission(Mission.Kind.BEAT_BEST))
                add(Mission(Mission.Kind.UNTIMED))
                add(Mission(Mission.Kind.ROUNDS))
                add(Mission(Mission.Kind.DAILY))
                add(Mission(Mission.Kind.GOLD))
            }
            val rnd = Random(day * 7_919L + 104_729L * salt)
            val picked = mutableListOf<Mission>()
            // At most one skill mission a day, so the three feel different.
            for (m in pool.shuffled(rnd)) {
                if (m in exclude || m in picked) continue
                if (m.kind == Mission.Kind.SKILL_SILVER && picked.any { it.kind == Mission.Kind.SKILL_SILVER }) continue
                picked += m
                if (picked.size == count) break
            }
            return picked
        }

        fun isMet(m: Mission, p: PlayFacts): Boolean = when (m.kind) {
            Mission.Kind.NEW_GAME -> p.firstPlayOfGame
            Mission.Kind.SKILL_SILVER -> p.type.skill == m.skill && p.score >= 600
            Mission.Kind.HOT_RUN -> p.combo >= 2
            Mission.Kind.BEAT_BEST -> p.beatBest
            Mission.Kind.UNTIMED -> p.type.isUntimed && p.score > 0
            Mission.Kind.ROUNDS -> p.roundsToday >= ROUNDS_GOAL
            Mission.Kind.DAILY -> p.todaysDaily
            Mission.Kind.GOLD -> p.score >= 850
        }
    }

    private fun saved(): List<Mission> = store.getString(K_LIST).split(',').mapNotNull { Mission.decode(it) }

    /** Today's missions, picked and saved on the first look of the day. */
    private fun ensure(today: Long, allGamesPlayed: Boolean): List<Mission> {
        val list = saved()
        if (store.getLong(K_DAY, Long.MIN_VALUE) == today && list.size == COUNT) return list
        val fresh = pick(today, allGamesPlayed)
        store.putLong(K_DAY, today)
        store.putString(K_LIST, fresh.joinToString(",") { it.encode() })
        store.putInt(K_DONE, 0)
        store.putInt(K_SWAPPED, 0)
        return fresh
    }

    private fun perfectDays(): List<Long> = store.getString(K_PERFECT).split(',').mapNotNull { it.toLongOrNull() }

    /** Days with all three missions done, ever. */
    fun perfectDaysTotal(): Int = store.getInt(K_PERFECT_TOTAL)

    /** Monday-to-Sunday weeks with all missions done every day. */
    fun perfectWeeks(): Int = store.getInt(K_PERFECT_WEEKS)

    /** Days on which all three missions were done (the last [PERFECT_DAYS_KEPT]). */
    fun perfectDaySet(): Set<Long> = perfectDays().toSet()

    fun board(today: Long, allGamesPlayed: Boolean): MissionBoard {
        val list = ensure(today, allGamesPlayed)
        val done = store.getInt(K_DONE)
        val monday = today - LocalDays.mondayIndex(today)
        val perfect = perfectDaySet()
        return MissionBoard(
            missions = list.mapIndexed { i, m -> MissionView(m, done and (1 shl i) != 0) },
            canSwap = store.getInt(K_SWAPPED) == 0 && done != (1 shl COUNT) - 1,
            week = (0 until 7).map { (monday + it) in perfect },
        )
    }

    /** Replaces the mission at [index] once a day, if it isn't done yet. */
    fun swap(today: Long, index: Int, allGamesPlayed: Boolean): Boolean {
        val list = ensure(today, allGamesPlayed)
        val done = store.getInt(K_DONE)
        if (index !in list.indices || store.getInt(K_SWAPPED) != 0 || done and (1 shl index) != 0) return false
        val replacement = pick(today, allGamesPlayed, exclude = list.toSet(), count = 1, salt = 1).firstOrNull() ?: return false
        val next = list.toMutableList().also { it[index] = replacement }
        store.putString(K_LIST, next.joinToString(",") { it.encode() })
        store.putInt(K_SWAPPED, 1)
        return true
    }

    /**
     * Checks today's missions against a finished play. Returns what it completed and the
     * bonus XP earned (the caller adds it to the player's XP).
     */
    fun onPlay(today: Long, allGamesPlayedBefore: Boolean, facts: PlayFacts): MissionUpdate {
        val list = ensure(today, allGamesPlayedBefore)
        var done = store.getInt(K_DONE)
        val completed = mutableListOf<Mission>()
        list.forEachIndexed { i, m ->
            if (done and (1 shl i) == 0 && isMet(m, facts)) {
                done = done or (1 shl i)
                completed += m
            }
        }
        if (completed.isEmpty()) return MissionUpdate.NONE
        store.putInt(K_DONE, done)
        val allDone = done == (1 shl COUNT) - 1
        if (allDone) {
            val days = (perfectDays() + today).distinct().takeLast(PERFECT_DAYS_KEPT)
            store.putString(K_PERFECT, days.joinToString(","))
            store.putInt(K_PERFECT_TOTAL, perfectDaysTotal() + 1)
            val monday = today - LocalDays.mondayIndex(today)
            if ((0 until 7).all { (monday + it) in days }) store.putInt(K_PERFECT_WEEKS, perfectWeeks() + 1)
        }
        return MissionUpdate(completed, if (allDone) BONUS_XP else 0)
    }
}
