package com.microchallenge.core.shell

import com.microchallenge.core.challenges.ChallengeSession
import com.microchallenge.core.engine.Countdown
import com.microchallenge.core.engine.DailyReminder
import com.microchallenge.core.engine.Rank
import com.microchallenge.core.engine.XpGain
import com.microchallenge.core.model.ChallengeResult
import com.microchallenge.core.model.ChallengeType
import com.microchallenge.core.model.Skill

/** The three bottom-bar destinations. */
enum class Tab { PLAY, GAMES, PROGRESS }

/** What the app shell is showing. */
sealed interface Screen {
    /** Play tab: daily challenge, quick play, daily goal and game rows. */
    data object Home : Screen
    /** Games tab: every game in a grid, filterable by skill. */
    data object Library : Screen
    data class Intro(
        val type: ChallengeType,
        val difficulty: Int,
        val isDaily: Boolean,
        /** Skip the PLAY button and go straight to 3-2-1 (used by Retry). */
        val autoStart: Boolean = false,
        /** Picked at random by Quick Play, so the intro offers "Try another". */
        val random: Boolean = false,
        /** A past Daily opened from the archive (its epoch day); null for today's or a normal play. */
        val archiveDay: Long? = null,
        /** Epoch day of today's Daily when it was opened, so a round that crosses midnight keeps its own day. */
        val dailyDay: Long? = null,
    ) : Screen
    data class Playing(
        val session: ChallengeSession,
        val countdown: Countdown,
        val isDaily: Boolean,
        val archiveDay: Long? = null,
        val dailyDay: Long? = null,
    ) : Screen
    data class Result(
        val result: ChallengeResult,
        val isBest: Boolean,
        val previousBest: Int,
        val streak: Int,
        val isDaily: Boolean,
        val xpGain: XpGain,
        val xpTotal: Int,
        val rank: Rank,
        val rankedUp: Boolean,
        val combo: Int,
        /** Streak length just reached if it is a milestone (3, 7, 14...), else 0. */
        val streakMilestone: Int = 0,
        /** Ask the OS for its store review card once the results are shown (once per install). */
        val askReview: Boolean = false,
        val archiveDay: Long? = null,
        /** Offer the daily reminder under the results (once per install, see DailyReminder.shouldOffer). */
        val offerReminder: Boolean = false,
        /** Daily missions this play completed, as shown on the Play tab. */
        val missionsDone: List<String> = emptyList(),
        /** XP for finishing all of today's missions with this play, else 0. */
        val missionBonusXp: Int = 0,
        /** Badges this play earned, as "icon title". */
        val badgesUnlocked: List<String> = emptyList(),
    ) : Screen
    /** Past Dailies of the last [com.microchallenge.core.shell.AppController.ARCHIVE_DAYS] days. */
    data object Archive : Screen
    /** Progress tab. */
    data object Stats : Screen
    data object Settings : Screen
}

/** One past Daily in the archive. [score] is null while it is still unplayed. */
data class ArchiveEntry(val day: Long, val type: ChallengeType, val score: Int?)

/** User settings, persisted in the key/value store. */
data class AppSettings(
    val hapticsOn: Boolean = true,
    val reduceMotion: Boolean = false,
    /** Start a random challenge straight away when the app opens (the original one-tap loop). */
    val autoStartOnOpen: Boolean = false,
    /** Sound effects; off by default (roadmap). */
    val soundOn: Boolean = false,
    /** One local notification a day; off until the player opts in. */
    val reminderOn: Boolean = false,
    /** Reminder time as minutes after local midnight. */
    val reminderMinutes: Int = DailyReminder.DEFAULT_MINUTES,
)

/** Everything the shell UI renders from, as one immutable snapshot. */
data class AppState(
    val screen: Screen = Screen.Home,
    /** Bottom-bar tab the user is on; leaving a game returns here. */
    val tab: Tab = Tab.PLAY,
    /** Skill filter on the Games tab; null shows every game. */
    val libraryFilter: Skill? = null,
    val settings: AppSettings = AppSettings(),
    /** The "End this game?" prompt is open over a game; the round timer is paused meanwhile. */
    val confirmingEnd: Boolean = false,
    /** Bumped when saved data that a screen shows changes without a navigation (a mission swap). */
    val revision: Int = 0,
)
