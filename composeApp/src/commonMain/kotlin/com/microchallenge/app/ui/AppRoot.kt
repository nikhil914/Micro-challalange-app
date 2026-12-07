package com.microchallenge.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.unit.dp
import com.microchallenge.app.ui.design.GlowBackground
import com.microchallenge.app.ui.design.Palette
import com.microchallenge.app.ui.design.starsFor
import com.microchallenge.app.ui.design.style
import com.microchallenge.core.engine.DailyShare
import com.microchallenge.core.engine.Progression
import com.microchallenge.core.model.ChallengeType
import com.microchallenge.core.shell.AppController
import com.microchallenge.core.shell.AppState
import com.microchallenge.core.shell.Screen

/**
 * The whole app UI, drawn from one [AppState] snapshot. Every screen that can be left
 * has a visible back control; the system back (Android back, iOS edge swipe where the
 * platform reports it, desktop Esc) is a shortcut for it and is off during play, so a
 * stray swipe never ends a run.
 */
// BackHandler is deprecated in favour of NavigationEventHandler; it still works on every target in CMP 1.12.
@Suppress("DEPRECATION")
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppRoot(state: AppState, vm: AppController) {
    val screen = state.screen
    BackHandler(enabled = screen !is Screen.Home && screen !is Screen.Playing) { vm.goBack() }
    val accent = when (screen) {
        is Screen.Intro -> screen.type.skill.style().start
        is Screen.Playing -> screen.session.type.skill.style().start
        is Screen.Result -> screen.result.type.skill.style().start
        else -> Palette.Primary
    }
    val onTab = screen is Screen.Home || screen is Screen.Library || screen is Screen.Stats
    val settings = state.settings

    Box(Modifier.fillMaxSize()) {
        GlowBackground(accent = accent, still = screen is Screen.Playing)
        // Tablets, foldables and landscape windows: keep the phone-width column, centred,
        // so boards and buttons keep the proportions every game was designed for.
        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.fillMaxHeight().widthIn(max = MaxContentWidth).fillMaxWidth()) {
                AnimatedContent(
                    targetState = screen,
                    contentKey = { it::class },
                    transitionSpec = { (fadeIn(tween(240)) + scaleIn(tween(240), initialScale = 0.96f)) togetherWith fadeOut(tween(140)) },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    label = "screen",
                ) { s ->
                    when (s) {
                        Screen.Home -> HomeScreen(
                            homeState(vm), onDaily = vm::openDaily, onQuickPlay = vm::newChallenge,
                            onGame = vm::openGame, onSeeAll = vm::showLibrary, onArchive = vm::openArchive,
                        )
                        Screen.Archive -> ArchiveScreen(vm.archive(), onPlay = vm::openArchiveDaily, onBack = vm::goBack)
                        Screen.Library -> LibraryScreen(
                            bests = ChallengeType.entries.associateWith { vm.repo.best(it) },
                            plays = vm.repo.playCounts(),
                            filter = state.libraryFilter, onFilter = vm::pickLibraryFilter, onGame = vm::openGame,
                        )
                        is Screen.Intro -> IntroScreen(
                            s, best = vm.repo.best(s.type), plays = vm.repo.plays(s.type),
                            onStart = vm::start, onBack = vm::goBack, onShuffle = vm::newChallenge,
                        )
                        is Screen.Playing -> Box(Modifier.padding(16.dp)) {
                            ChallengeHost(s, onFinished = vm::finish)
                        }
                        is Screen.Result -> Box(Modifier.padding(16.dp)) {
                            ResultScreen(
                                s, onAgain = vm::newChallenge, onRetry = vm::retry, onHome = vm::goBack,
                                dailyShare = if (s.isDaily) dailyShare(vm, s.result.score) else null,
                            )
                        }
                        Screen.Stats -> StatsScreen(vm.repo, vm.streakNow(), vm.today(), onSettings = vm::showSettings)
                        Screen.Settings -> SettingsScreen(
                            hapticsOn = settings.hapticsOn, onHaptics = vm::setHaptics,
                            soundOn = settings.soundOn, onSound = vm::setSound,
                            reduceMotion = settings.reduceMotion, onReduceMotion = vm::setMotionReduced,
                            autoStart = settings.autoStartOnOpen, onAutoStart = vm::setAutoStart,
                            onReset = vm::resetProgress, onBack = vm::goBack,
                        )
                    }
                }
                AnimatedVisibility(
                    visible = onTab,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                ) {
                    BottomBar(state.tab, vm::showTab)
                }
            }
        }
    }
}

/** Widest the app column gets: a large phone. Wider windows show the background on both sides. */
private val MaxContentWidth = 480.dp

private fun homeState(vm: AppController): HomeState {
    val xp = vm.repo.xp()
    val today = vm.today()
    return HomeState(
        rankTitle = vm.rankTitle(),
        rankProgress = Progression.rankProgress(xp),
        xp = xp,
        xpToNext = Progression.nextRank(xp)?.let { it.minXp - xp },
        streak = vm.streakNow(),
        playsToday = vm.playsToday(),
        dailyGoal = AppController.DAILY_GOAL,
        dailyType = vm.dailyType(),
        dailyScore = vm.repo.dailyScore(today),
        dailyShare = vm.repo.dailyScore(today)?.let { dailyShare(vm, it) },
        recent = vm.recentGames(),
        bests = ChallengeType.entries.associateWith { vm.repo.best(it) },
    )
}

private fun dailyShare(vm: AppController, score: Int): String =
    DailyShare.text(vm.today(), score, starsFor(score), vm.streakNow())
