package com.microchallenge.core.engine

import com.microchallenge.core.model.ChallengeType
import com.microchallenge.core.model.Skill
import com.microchallenge.core.store.KeyValueStore
import com.microchallenge.core.store.ProgressRepository

/** Numbers the badges are measured on, read from saved progress. */
data class BadgeStats(
    val totalPlays: Int,
    val gamesPlayed: Int,
    val golds: Int,
    val bestScore: Int,
    val bestStreak: Int,
    val bestCombo: Int,
    val dailies: Int,
    val untimedPlays: Int,
    val perfectMissionDays: Int,
    val perfectMissionWeeks: Int,
    val rank: Rank,
    /** Skills whose every game has been played. */
    val skillsComplete: Set<Skill>,
)

/** One badge: [progress] counts toward [goal]; it is earned at goal. */
data class Badge(
    val id: String,
    val title: String,
    val description: String,
    val icon: String,
    val goal: Int,
    val progress: (BadgeStats) -> Int,
)

/** A badge as the Progress tab shows it. */
data class BadgeView(val badge: Badge, val current: Int, val earned: Boolean) {
    val title: String get() = badge.title
    val description: String get() = badge.description
    val icon: String get() = badge.icon
    val goal: Int get() = badge.goal
}

/**
 * About 30 badges measured on saved progress, so existing players get what they already
 * earned. The first check after an update unlocks those quietly; after that, a play that
 * earns a badge lists it on the result screen.
 */
class Achievements(private val store: KeyValueStore) {
    companion object {
        const val GOLD_SCORE = 850
        private const val K_UNLOCKED = "badges_unlocked"
        private const val K_SEEDED = "badges_seeded"

        private fun skillName(s: Skill) = s.name.lowercase().replaceFirstChar { it.uppercase() }

        val ALL: List<Badge> = buildList {
            add(Badge("first_play", "First round", "Finish your first round", "🎯", 1) { it.totalPlays })
            add(Badge("first_daily", "Daily starter", "Play your first Daily", "📅", 1) { it.dailies })
            add(Badge("first_gold", "Struck gold", "Get gold ($GOLD_SCORE+) in any game", "🥇", 1) { it.golds })
            add(Badge("gold_10", "Gold collector", "Gold in 10 games", "🏅", 10) { it.golds })
            add(Badge("gold_50", "Gold hoard", "Gold in 50 games", "👑", 50) { it.golds })
            add(Badge("gold_100", "Midas touch", "Gold in 100 games", "💰", 100) { it.golds })
            add(Badge("games_25", "Explorer", "Play 25 different games", "🧭", 25) { it.gamesPlayed })
            add(Badge("games_75", "Globetrotter", "Play 75 different games", "🗺️", 75) { it.gamesPlayed })
            add(Badge("games_all", "Seen it all", "Play every game in MicroMind", "🌍", ChallengeType.entries.size) { it.gamesPlayed })
            Skill.entries.forEach { s ->
                add(Badge("skill_${s.name.lowercase()}", "${skillName(s)} tour", "Play every ${skillName(s)} game", "🧩", 1) {
                    if (s in it.skillsComplete) 1 else 0
                })
            }
            add(Badge("streak_3", "Warmed up", "Reach a 3-day streak", "🔥", 3) { it.bestStreak })
            add(Badge("streak_7", "One week", "Reach a 7-day streak", "📆", 7) { it.bestStreak })
            add(Badge("streak_30", "One month", "Reach a 30-day streak", "🌙", 30) { it.bestStreak })
            add(Badge("streak_100", "Unstoppable", "Reach a 100-day streak", "💯", 100) { it.bestStreak })
            add(Badge("score_900", "Unreal", "Score 900 or more", "⚡", 900) { it.bestScore })
            add(Badge("score_1000", "Flawless", "Score a perfect 1000", "💎", 1000) { it.bestScore })
            add(Badge("hot_3", "On fire", "Score 700+ three rounds in a row", "🌶️", 3) { it.bestCombo })
            add(Badge("hot_5", "Blazing", "Score 700+ five rounds in a row", "☄️", 5) { it.bestCombo })
            add(Badge("rounds_100", "Regular", "Play 100 rounds", "🎮", 100) { it.totalPlays })
            add(Badge("rounds_500", "Devoted", "Play 500 rounds", "🕹️", 500) { it.totalPlays })
            add(Badge("rounds_1000", "Lifer", "Play 1,000 rounds", "🏆", 1000) { it.totalPlays })
            add(Badge("daily_7", "Daily habit", "Play 7 Dailies", "🗓️", 7) { it.dailies })
            add(Badge("daily_30", "Daily devotee", "Play 30 Dailies", "📰", 30) { it.dailies })
            add(Badge("untimed_10", "Patient mind", "Play 10 no-time-limit puzzles", "🐢", 10) { it.untimedPlays })
            add(Badge("untimed_50", "Puzzle sage", "Play 50 no-time-limit puzzles", "🦉", 50) { it.untimedPlays })
            add(Badge("missions_day", "Mission clear", "Finish all of a day's missions", "✅", 1) { it.perfectMissionDays })
            add(Badge("missions_week", "Perfect week", "Finish every mission, Monday to Sunday", "🌟", 1) { it.perfectMissionWeeks })
            add(Badge("rank_elite", "Elite", "Reach the Elite rank", "🎖️", 1) { if (it.rank >= Rank.ELITE) 1 else 0 })
            add(Badge("rank_legend", "Legend", "Reach the Legend rank", "🐉", 1) { if (it.rank >= Rank.LEGEND) 1 else 0 })
        }

        fun views(stats: BadgeStats): List<BadgeView> = ALL.map { b ->
            val p = b.progress(stats)
            BadgeView(b, p.coerceAtMost(b.goal), p >= b.goal)
        }
    }

    fun stats(repo: ProgressRepository, missions: DailyMissions): BadgeStats {
        val plays = repo.playCounts()
        val bests = ChallengeType.entries.associateWith { repo.best(it) }
        return BadgeStats(
            totalPlays = repo.totalPlays(),
            gamesPlayed = plays.count { it.value > 0 },
            golds = bests.count { it.value >= GOLD_SCORE },
            bestScore = bests.values.maxOrNull() ?: 0,
            bestStreak = repo.streak().best,
            bestCombo = repo.bestCombo(),
            dailies = repo.dailyScores().size,
            untimedPlays = ChallengeType.untimed.sumOf { plays[it] ?: 0 },
            perfectMissionDays = missions.perfectDaysTotal(),
            perfectMissionWeeks = missions.perfectWeeks(),
            rank = Progression.rankFor(repo.xp()),
            skillsComplete = Skill.entries.filter { s ->
                ChallengeType.entries.filter { it.skill == s }.all { (plays[it] ?: 0) > 0 }
            }.toSet(),
        )
    }

    private fun unlocked(): Set<String> = store.getString(K_UNLOCKED).split(',').filter { it.isNotEmpty() }.toSet()

    /**
     * Saves newly earned badges and returns them, for the result screen. The first call on a
     * device (a fresh install or the update that added badges) saves what is already earned
     * and returns nothing, so a long-time player isn't shown 20 badges at once.
     */
    fun unlockNew(stats: BadgeStats): List<Badge> {
        val earned = views(stats).filter { it.earned }.map { it.badge }
        val have = unlocked()
        val fresh = earned.filter { it.id !in have }
        if (fresh.isNotEmpty()) store.putString(K_UNLOCKED, (have + fresh.map { it.id }).joinToString(","))
        if (!store.getBoolean(K_SEEDED, false)) {
            store.putBoolean(K_SEEDED, true)
            return emptyList()
        }
        return fresh
    }

    /** Marks what is already earned as seen, without announcing it (call before a play is saved). */
    fun seed(stats: BadgeStats) {
        if (store.getBoolean(K_SEEDED, false)) return
        unlockNew(stats)
    }
}
