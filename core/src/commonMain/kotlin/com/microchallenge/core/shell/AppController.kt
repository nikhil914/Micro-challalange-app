package com.microchallenge.core.shell

import com.microchallenge.core.challenges.ChallengeRegistry
import com.microchallenge.core.engine.ChallengePicker
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.engine.Achievements
import com.microchallenge.core.engine.BadgeView
import com.microchallenge.core.engine.Countdown
import com.microchallenge.core.engine.DailyStats
import com.microchallenge.core.engine.WeekRecap
import com.microchallenge.core.engine.WeeklyRecap
import com.microchallenge.core.engine.DailyMissions
import com.microchallenge.core.engine.MissionBoard
import com.microchallenge.core.engine.PlayFacts
import com.microchallenge.core.engine.DailyReminder
import com.microchallenge.core.engine.LocalDays
import com.microchallenge.core.engine.PausableClock
import com.microchallenge.core.engine.Progression
import com.microchallenge.core.engine.ReviewGate
import com.microchallenge.core.engine.StreakTracker
import com.microchallenge.core.model.ChallengeType
import com.microchallenge.core.model.Skill
import com.microchallenge.core.store.KeyValueStore
import com.microchallenge.core.store.ProgressRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.random.Random

/**
 * The app shell's state machine: navigation, starting and finishing plays, settings,
 * and pausing on background. Pure Kotlin, so it runs and is tested on every platform;
 * the multiplatform ViewModel in composeApp only owns one of these.
 *
 * @param clock platform monotonic + wall clock.
 * @param today epoch day in the user's time zone; injectable for tests.
 * @param random source for Quick Play picks and non-daily sessions.
 * @param remindersSupported the platform can show the daily reminder, so the result screen may offer it.
 */
class AppController(
    private val store: KeyValueStore,
    private val clock: Clock,
    private val today: () -> Long = { LocalDays.today() },
    private val random: Random = Random.Default,
    private val remindersSupported: Boolean = false,
) {
    val repo = ProgressRepository(store)
    val missions = DailyMissions(store)
    private val achievements = Achievements(store)
    private val weekly = WeeklyRecap(store)

    private var playClock = PausableClock(clock)
    private var backgroundedAtMs = -1L

    private val _state = MutableStateFlow(initialState())
    val state: StateFlow<AppState> = _state.asStateFlow()

    private val screen: Screen get() = _state.value.screen
    private val settings: AppSettings get() = _state.value.settings

    private fun initialState(): AppState {
        val s = AppSettings(
            hapticsOn = store.getBoolean(K_HAPTICS, true),
            reduceMotion = store.getBoolean(K_REDUCE_MOTION, false),
            autoStartOnOpen = store.getBoolean(K_AUTO_START, false),
            soundOn = store.getBoolean(K_SOUND, false),
            reminderOn = store.getBoolean(DailyReminder.K_ON, false),
            reminderMinutes = store.getInt(DailyReminder.K_MINUTES, DailyReminder.DEFAULT_MINUTES),
        )
        return AppState(screen = if (s.autoStartOnOpen) nextIntro() else Screen.Home, settings = s)
    }

    private fun setScreen(s: Screen) = _state.update { it.copy(screen = s, confirmingEnd = false) }

    // Read-only helpers for the UI.

    fun today(): Long = today.invoke()

    fun rankTitle(): String = Progression.rankFor(repo.xp()).title

    fun streakNow(): Int = StreakTracker.displayed(repo.streak(), today())

    fun playsToday(): Int {
        val day = today()
        return repo.history().count { it.day == day }
    }

    fun dailyType(): ChallengeType = ChallengePicker.dailyType(today())

    /** Past Dailies, newest first, from yesterday back [ARCHIVE_DAYS] days. */
    fun archive(): List<ArchiveEntry> {
        val day = today()
        val scores = repo.dailyScores()
        return (1..ARCHIVE_DAYS).map { back ->
            val d = day - back
            ArchiveEntry(d, ChallengePicker.dailyType(d), scores[d])
        }
    }

    private fun allGamesPlayed(): Boolean = repo.playCounts().values.all { it > 0 }

    /** Today's three missions and this week's track. */
    fun missionBoard(): MissionBoard = missions.board(today(), allGamesPlayed())

    /** Swap one unfinished mission for another (once a day). */
    fun swapMission(index: Int) {
        if (missions.swap(today(), index, allGamesPlayed())) _state.update { it.copy(revision = it.revision + 1) }
    }

    /** Daily challenge stats: played, average, stars, Daily streak. */
    fun dailyStats(): DailyStats = DailyStats.from(repo.dailyScores(), today())

    /** Last week's recap for the Play tab, until dismissed. */
    fun weekRecap(): WeekRecap? = weekly.recap(today())

    fun dismissWeekRecap() {
        weekly.dismiss(today())
        _state.update { it.copy(revision = it.revision + 1) }
    }

    /** Every badge with its progress, for the Progress tab. */
    fun badges(): List<BadgeView> = Achievements.views(achievements.stats(repo, missions))

    /** Last games played, newest first, without repeats. */
    fun recentGames(): List<ChallengeType> = repo.recentTypes().asReversed().distinct()

    // Navigation.

    private fun nextIntro(): Screen.Intro {
        val type = ChallengePicker.pick(repo.recentTypes(), repo.playCounts(), random)
        return Screen.Intro(type, repo.nextDifficulty(type), isDaily = false, random = true)
    }

    /** Quick Play: a random game picked for variety. */
    fun newChallenge() = setScreen(nextIntro())

    fun openGame(type: ChallengeType) =
        setScreen(Screen.Intro(type, repo.nextDifficulty(type), isDaily = false))

    fun showTab(t: Tab) = _state.update {
        it.copy(
            tab = t,
            confirmingEnd = false,
            screen = when (t) {
                Tab.PLAY -> Screen.Home
                Tab.GAMES -> Screen.Library
                Tab.PROGRESS -> Screen.Stats
            },
        )
    }

    fun showLibrary(filter: Skill?) {
        _state.update { it.copy(libraryFilter = filter) }
        showTab(Tab.GAMES)
    }

    fun pickLibraryFilter(filter: Skill?) = _state.update { it.copy(libraryFilter = filter) }

    /** True when a back gesture or button goes to another screen (not during play, not on Home). */
    fun canGoBack(): Boolean = screen !is Screen.Home && screen !is Screen.Playing

    /** Leave an intro or result and go back to the tab the user came from. */
    fun goBack() {
        when (val screen = screen) {
            Screen.Settings -> showTab(Tab.PROGRESS)
            Screen.Library, Screen.Stats, Screen.Archive -> showTab(Tab.PLAY)
            is Screen.Intro -> if (screen.archiveDay != null) openArchive() else showTab(_state.value.tab)
            is Screen.Result -> if (screen.archiveDay != null) openArchive() else showTab(_state.value.tab)
            is Screen.Playing, Screen.Home -> Unit
        }
    }

    /** Replay the game just finished, at its updated level. A daily retry is a normal (non-daily) play. */
    fun retry() {
        val type = (screen as? Screen.Result)?.result?.type ?: return
        setScreen(Screen.Intro(type, repo.nextDifficulty(type), isDaily = false, autoStart = true))
    }

    fun openDaily() {
        val day = today()
        if (repo.isDailyDone(day)) { showTab(Tab.PLAY); return }
        val type = ChallengePicker.dailyType(day)
        // Daily uses a fixed mid difficulty so scores are comparable between players.
        setScreen(Screen.Intro(type, DAILY_DIFFICULTY, isDaily = true, dailyDay = day))
    }

    fun openArchive() = setScreen(Screen.Archive)

    /** Play a missed Daily from the archive: same game, puzzle and level everyone had that day. */
    fun openArchiveDaily(day: Long) {
        val today = today()
        if (day >= today || day < today - ARCHIVE_DAYS || day in repo.dailyScores()) return
        setScreen(Screen.Intro(ChallengePicker.dailyType(day), DAILY_DIFFICULTY, isDaily = true, archiveDay = day))
    }

    fun showStats() = showTab(Tab.PROGRESS)

    fun showSettings() = setScreen(Screen.Settings)

    // Playing.

    fun start() {
        val intro = screen as? Screen.Intro ?: return
        playClock = PausableClock(clock)
        val sessionRandom = if (intro.isDaily) Random(ChallengePicker.dailySeed(intro.archiveDay ?: intro.dailyDay ?: today())) else random
        val session = ChallengeRegistry.create(intro.type, intro.difficulty, sessionRandom, playClock)
        val countdown = Countdown(playClock, session.type.durationMs).also { it.start() }
        setScreen(Screen.Playing(session, countdown, intro.isDaily, intro.archiveDay, intro.dailyDay))
    }

    /** Called by the host when time is up or the session completes early. */
    fun finish() {
        val playing = screen as? Screen.Playing ?: return
        val result = playing.session.finish().copy(timestampMs = clock.wallMs())
        val prevBest = repo.best(result.type)
        val firstPlayOfGame = repo.plays(result.type) == 0
        val allPlayedBefore = allGamesPlayed()
        // Badges already earned before this update are marked seen quietly, not announced now.
        achievements.seed(achievements.stats(repo, missions))
        val prevRank = Progression.rankFor(repo.xp())
        val streakBefore = streakNow()
        val day = today()
        // A Daily that ran past midnight counts for the day it was opened, like a past Daily from the archive,
        // so it does not use up the new day's Daily.
        val pastDay = playing.archiveDay ?: playing.dailyDay?.takeIf { it < day }
        val isBest = repo.record(result, day, playing.isDaily && pastDay == null, pastDay)
        val missionUpdate = missions.onPlay(
            day, allPlayedBefore,
            PlayFacts(
                type = result.type, score = result.score, firstPlayOfGame = firstPlayOfGame,
                beatBest = isBest && prevBest > 0, combo = repo.combo(), roundsToday = playsToday(),
                todaysDaily = playing.isDaily && pastDay == null,
            ),
        )
        repo.addXp(missionUpdate.bonusXp)
        val newBadges = achievements.unlockNew(achievements.stats(repo, missions))
        weekly.onPlay(day, result.type, result.score, prevBest, repo.lastXpGain.total + missionUpdate.bonusXp)
        val xp = repo.xp()
        val rank = Progression.rankFor(xp)
        val streakAfter = streakNow()
        val rankedUp = rank.ordinal > prevRank.ordinal
        val milestone = if (streakAfter > streakBefore && streakAfter in STREAK_MILESTONES) streakAfter else 0
        val askReview = ReviewGate.shouldAsk(
            alreadyAsked = store.getBoolean(K_REVIEW_ASKED, false), totalPlays = repo.totalPlays(),
            score = result.score, isBest = isBest, previousBest = prevBest,
            rankedUp = rankedUp, streakMilestone = milestone,
        )
        // The OS decides whether the card really shows, so the one chance is used up either way.
        if (askReview) store.putBoolean(K_REVIEW_ASKED, true)
        // One ask per results screen: the reminder offer waits if the review card is due.
        val offerReminder = !askReview && DailyReminder.shouldOffer(
            supported = remindersSupported, alreadyOffered = store.getBoolean(DailyReminder.K_OFFERED, false),
            reminderOn = settings.reminderOn, isDaily = playing.isDaily, streak = streakAfter,
        )
        if (offerReminder) store.putBoolean(DailyReminder.K_OFFERED, true)
        setScreen(
            Screen.Result(
                result, isBest, prevBest, streakAfter, playing.isDaily,
                xpGain = repo.lastXpGain, xpTotal = xp, rank = rank,
                rankedUp = rankedUp, combo = repo.combo(),
                streakMilestone = milestone, askReview = askReview,
                archiveDay = pastDay, offerReminder = offerReminder,
                missionsDone = missionUpdate.completed.map { it.text }, missionBonusXp = missionUpdate.bonusXp,
                badgesUnlocked = newBadges.map { "${it.icon} ${it.title}" },
            ),
        )
    }

    /** Back during a game: pause the round timer and ask whether to end the game. */
    fun requestEndGame() {
        if (screen !is Screen.Playing || _state.value.confirmingEnd) return
        playClock.pause()
        _state.update { it.copy(confirmingEnd = true) }
    }

    /** The player kept playing: close the prompt and let the timer run again. */
    fun cancelEndGame() {
        if (!_state.value.confirmingEnd) return
        _state.update { it.copy(confirmingEnd = false) }
        if (screen is Screen.Playing) playClock.resume()
    }

    /** The player chose to end the game: finish it now, as if time ran out, and show the results. */
    fun confirmEndGame() {
        if (!_state.value.confirmingEnd) return
        _state.update { it.copy(confirmingEnd = false) }
        finish()
    }

    // Settings.

    private fun updateSettings(key: String, value: Boolean, change: AppSettings.() -> AppSettings) {
        store.putBoolean(key, value)
        _state.update { it.copy(settings = it.settings.change()) }
    }

    fun setHaptics(on: Boolean) = updateSettings(K_HAPTICS, on) { copy(hapticsOn = on) }

    fun setMotionReduced(on: Boolean) = updateSettings(K_REDUCE_MOTION, on) { copy(reduceMotion = on) }

    fun setAutoStart(on: Boolean) = updateSettings(K_AUTO_START, on) { copy(autoStartOnOpen = on) }

    fun setSound(on: Boolean) = updateSettings(K_SOUND, on) { copy(soundOn = on) }

    /** Turn the daily reminder on or off. The platform asks for notification permission before turning it on. */
    fun setReminder(on: Boolean) = updateSettings(DailyReminder.K_ON, on) { copy(reminderOn = on) }

    /** Reminder time as minutes after local midnight. */
    fun setReminderTime(minutesOfDay: Int) {
        val m = minutesOfDay.coerceIn(0, 24 * 60 - 1)
        store.putInt(DailyReminder.K_MINUTES, m)
        _state.update { it.copy(settings = it.settings.copy(reminderMinutes = m)) }
    }

    /** Wipes progress but keeps the user's settings. */
    fun resetProgress() {
        val s = settings
        val reviewAsked = store.getBoolean(K_REVIEW_ASKED, false)
        val reminderOffered = store.getBoolean(DailyReminder.K_OFFERED, false)
        repo.reset()
        store.putBoolean(K_HAPTICS, s.hapticsOn)
        store.putBoolean(K_REDUCE_MOTION, s.reduceMotion)
        store.putBoolean(K_AUTO_START, s.autoStartOnOpen)
        store.putBoolean(K_SOUND, s.soundOn)
        store.putBoolean(DailyReminder.K_ON, s.reminderOn)
        store.putInt(DailyReminder.K_MINUTES, s.reminderMinutes)
        if (reviewAsked) store.putBoolean(K_REVIEW_ASKED, true)
        if (reminderOffered) store.putBoolean(DailyReminder.K_OFFERED, true)
        setScreen(Screen.Settings)
    }

    // Lifecycle.

    /** App left the foreground (Android onStop, iOS background): freeze challenge time. */
    fun onBackground() {
        playClock.pause()
        backgroundedAtMs = clock.monotonicMs()
    }

    /**
     * App came back to the foreground. After a real break (not a quick app switch under
     * [REOPEN_THRESHOLD_MS]) the app reopens on the Play tab, or straight into a
     * fresh challenge when "Start a challenge on open" is on.
     */
    fun onForeground() {
        val away = if (backgroundedAtMs < 0) 0 else clock.monotonicMs() - backgroundedAtMs
        backgroundedAtMs = -1L
        when (screen) {
            // Stay paused while the "End this game?" prompt is open.
            is Screen.Playing -> if (!_state.value.confirmingEnd) playClock.resume()
            is Screen.Result, Screen.Stats, Screen.Settings, Screen.Library, Screen.Home, Screen.Archive ->
                if (away >= REOPEN_THRESHOLD_MS) {
                    if (settings.autoStartOnOpen) newChallenge() else showTab(Tab.PLAY)
                }
            is Screen.Intro -> Unit
        }
    }

    companion object {
        const val DAILY_DIFFICULTY = 5
        const val REOPEN_THRESHOLD_MS = 30_000L
        /** Rounds per day that fill the daily goal ring on the Play tab. */
        const val DAILY_GOAL = 3
        /** How far back the Daily archive goes. */
        const val ARCHIVE_DAYS = 30
        val STREAK_MILESTONES = setOf(3, 7, 14, 30, 50, 100, 200, 365)
        private const val K_REVIEW_ASKED = "review_asked"
        private const val K_HAPTICS = "setting_haptics"
        private const val K_REDUCE_MOTION = "setting_reduce_motion"
        private const val K_AUTO_START = "setting_auto_start"
        private const val K_SOUND = "setting_sound"
    }
}
