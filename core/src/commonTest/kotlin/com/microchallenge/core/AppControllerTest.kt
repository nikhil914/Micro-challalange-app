package com.microchallenge.core

import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.engine.ReviewGate
import com.microchallenge.core.model.ChallengeType
import com.microchallenge.core.model.Skill
import com.microchallenge.core.shell.AppController
import com.microchallenge.core.shell.Screen
import com.microchallenge.core.shell.Tab
import com.microchallenge.core.store.InMemoryStore
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class AppControllerTest {
    private val clock = FakeClock(mono = 1_000L, wall = 1_700_000_000_000L)
    private val store = InMemoryStore()
    private var day = 20_000L
    private fun controller() = AppController(store, clock, today = { day }, random = Random(7))

    @Test fun startsOnHomeByDefault() {
        val c = controller()
        assertEquals(Screen.Home, c.state.value.screen)
        assertEquals(Tab.PLAY, c.state.value.tab)
    }

    @Test fun autoStartOpensAnIntro() {
        store.putBoolean("setting_auto_start", true)
        val intro = assertIs<Screen.Intro>(controller().state.value.screen)
        assertTrue(intro.random)
    }

    @Test fun tabsAndBackNavigation() {
        val c = controller()
        c.showTab(Tab.GAMES)
        assertEquals(Screen.Library, c.state.value.screen)
        assertTrue(c.canGoBack())
        c.goBack()
        assertEquals(Screen.Home, c.state.value.screen)
        assertFalse(c.canGoBack())

        c.showSettings()
        c.goBack()
        assertEquals(Screen.Stats, c.state.value.screen)
        assertEquals(Tab.PROGRESS, c.state.value.tab)

        c.showLibrary(Skill.MATH)
        assertEquals(Skill.MATH, c.state.value.libraryFilter)
        assertEquals(Screen.Library, c.state.value.screen)
    }

    @Test fun fullPlayRecordsAResult() {
        val c = controller()
        c.openGame(ChallengeType.MATH_SPRINT)
        c.start()
        val playing = assertIs<Screen.Playing>(c.state.value.screen)
        assertFalse(c.canGoBack())
        c.goBack()
        assertIs<Screen.Playing>(c.state.value.screen)

        clock.advance(10_000)
        assertTrue(playing.countdown.isFinished())
        c.finish()
        val result = assertIs<Screen.Result>(c.state.value.screen)
        assertEquals(ChallengeType.MATH_SPRINT, result.result.type)
        assertEquals(clock.wall, result.result.timestampMs)
        assertEquals(1, c.repo.totalPlays())
        assertEquals(1, c.playsToday())
        assertEquals(1, c.streakNow())

        c.retry()
        val retry = assertIs<Screen.Intro>(c.state.value.screen)
        assertTrue(retry.autoStart)
        assertFalse(retry.isDaily)
    }

    @Test fun dailyIsFixedDifficultyAndOncePerDay() {
        val c = controller()
        c.openDaily()
        val intro = assertIs<Screen.Intro>(c.state.value.screen)
        assertTrue(intro.isDaily)
        assertEquals(AppController.DAILY_DIFFICULTY, intro.difficulty)
        assertEquals(c.dailyType(), intro.type)
        c.start()
        clock.advance(10_000)
        c.finish()
        c.openDaily()
        assertEquals(Screen.Home, c.state.value.screen)
    }

    @Test fun backgroundPausesChallengeTime() {
        val c = controller()
        c.openGame(ChallengeType.REACTION_TAP)
        c.start()
        val playing = assertIs<Screen.Playing>(c.state.value.screen)
        clock.advance(2_000)
        c.onBackground()
        clock.advance(60_000)
        c.onForeground()
        assertEquals(2_000L, playing.countdown.elapsedMs())
        assertIs<Screen.Playing>(c.state.value.screen)
    }

    @Test fun endGamePromptPausesTimeAndResumesOnCancel() {
        val c = controller()
        c.openGame(ChallengeType.MATH_SPRINT)
        c.start()
        val playing = assertIs<Screen.Playing>(c.state.value.screen)
        clock.advance(3_000)
        c.requestEndGame()
        assertTrue(c.state.value.confirmingEnd)
        clock.advance(20_000)
        assertEquals(3_000L, playing.countdown.elapsedMs())

        // Leaving and returning to the app keeps the timer paused while the prompt is open.
        c.onBackground()
        clock.advance(5_000)
        c.onForeground()
        assertEquals(3_000L, playing.countdown.elapsedMs())

        c.cancelEndGame()
        assertFalse(c.state.value.confirmingEnd)
        clock.advance(1_000)
        assertEquals(4_000L, playing.countdown.elapsedMs())
        assertIs<Screen.Playing>(c.state.value.screen)
        assertEquals(0, c.repo.totalPlays())
    }

    @Test fun confirmingEndGameFinishesTheRound() {
        val c = controller()
        c.openGame(ChallengeType.MATH_SPRINT)
        c.start()
        clock.advance(2_000)
        c.requestEndGame()
        c.confirmEndGame()
        assertFalse(c.state.value.confirmingEnd)
        val result = assertIs<Screen.Result>(c.state.value.screen)
        assertEquals(ChallengeType.MATH_SPRINT, result.result.type)
        assertEquals(1, c.repo.totalPlays())
    }

    @Test fun endGamePromptOnlyDuringPlay() {
        val c = controller()
        c.requestEndGame()
        assertFalse(c.state.value.confirmingEnd)
        c.confirmEndGame()
        assertEquals(Screen.Home, c.state.value.screen)
    }

    @Test fun longBreakReturnsToPlayTab() {
        val c = controller()
        c.showTab(Tab.PROGRESS)
        c.onBackground()
        clock.advance(AppController.REOPEN_THRESHOLD_MS - 1)
        c.onForeground()
        assertEquals(Screen.Stats, c.state.value.screen)
        c.onBackground()
        clock.advance(AppController.REOPEN_THRESHOLD_MS)
        c.onForeground()
        assertEquals(Screen.Home, c.state.value.screen)
    }

    @Test fun settingsPersistAndSurviveReset() {
        val c = controller()
        c.setHaptics(false)
        c.setMotionReduced(true)
        c.setSound(true)
        c.openGame(ChallengeType.MATH_SPRINT); c.start(); clock.advance(10_000); c.finish()
        c.resetProgress()
        assertEquals(0, c.repo.totalPlays())
        val again = controller().state.value.settings
        assertFalse(again.hapticsOn)
        assertTrue(again.reduceMotion)
        assertTrue(again.soundOn)
        assertFalse(again.autoStartOnOpen)
    }

    @Test fun reviewIsNotAskedForAnIdleRoundAndSurvivesReset() {
        val c = controller()
        repeat(ReviewGate.MIN_PLAYS + 2) { c.openGame(ChallengeType.MATH_SPRINT); c.start(); clock.advance(10_000); c.finish() }
        assertFalse(assertIs<Screen.Result>(c.state.value.screen).askReview)

        store.putBoolean("review_asked", true)
        c.resetProgress()
        assertTrue(store.getBoolean("review_asked", false))
    }

    @Test fun archivePlaysAMissedDailyOnce() {
        val c = controller()
        val archive = c.archive()
        assertEquals(AppController.ARCHIVE_DAYS, archive.size)
        assertEquals(day - 1, archive.first().day)
        assertTrue(archive.all { it.score == null })

        val past = day - 3
        c.openArchiveDaily(past)
        val intro = assertIs<Screen.Intro>(c.state.value.screen)
        assertEquals(past, intro.archiveDay)
        assertEquals(c.archive().first { it.day == past }.type, intro.type)
        assertEquals(AppController.DAILY_DIFFICULTY, intro.difficulty)
        c.start(); clock.advance(90_000); c.finish()
        val result = assertIs<Screen.Result>(c.state.value.screen)
        assertEquals(past, result.archiveDay)

        // Today's Daily is still open, and the past one now has its score.
        assertFalse(c.repo.isDailyDone(day))
        assertEquals(result.result.score, c.archive().first { it.day == past }.score)
        c.goBack()
        assertEquals(Screen.Archive, c.state.value.screen)

        c.openArchiveDaily(past)
        assertEquals(Screen.Archive, c.state.value.screen)
        c.openArchiveDaily(day)
        c.openArchiveDaily(day - AppController.ARCHIVE_DAYS - 1)
        assertEquals(Screen.Archive, c.state.value.screen)
    }

    @Test fun todaysDailyLandsInTheArchiveTomorrow() {
        val c = controller()
        c.openDaily(); c.start(); clock.advance(90_000); c.finish()
        val score = assertIs<Screen.Result>(c.state.value.screen).result.score
        day += 1
        assertEquals(score, c.archive().first().score)
    }

    @Test fun dailyFinishedAfterMidnightCountsForTheDayItWasOpened() {
        val c = controller()
        val opened = day
        c.openDaily(); c.start(); clock.advance(30_000)
        day += 1
        clock.advance(60_000); c.finish()
        val result = assertIs<Screen.Result>(c.state.value.screen)
        assertEquals(opened, result.archiveDay)

        // The new day's Daily is still open; yesterday's has the score.
        assertFalse(c.repo.isDailyDone(day))
        assertEquals(result.result.score, c.archive().first { it.day == opened }.score)
        c.openDaily()
        assertEquals(day, assertIs<Screen.Intro>(c.state.value.screen).dailyDay)
    }

    @Test fun dailyStartedAfterMidnightKeepsThePuzzleItShowed() {
        val c = controller()
        c.openDaily()
        val intro = assertIs<Screen.Intro>(c.state.value.screen)
        day += 1
        c.start(); clock.advance(90_000); c.finish()
        val result = assertIs<Screen.Result>(c.state.value.screen)
        assertEquals(intro.type, result.result.type)
        assertEquals(day - 1, result.archiveDay)
        assertFalse(c.repo.isDailyDone(day))
    }
}
