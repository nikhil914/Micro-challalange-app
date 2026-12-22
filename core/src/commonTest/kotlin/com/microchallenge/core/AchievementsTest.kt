package com.microchallenge.core

import com.microchallenge.core.engine.Achievements
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.ChallengeType
import com.microchallenge.core.shell.AppController
import com.microchallenge.core.shell.Screen
import com.microchallenge.core.store.InMemoryStore
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class AchievementsTest {
    private val clock = FakeClock(mono = 1_000L, wall = 1_700_000_000_000L)
    private var day = 20_820L

    @Test fun idsAreUnique() {
        assertEquals(Achievements.ALL.size, Achievements.ALL.map { it.id }.toSet().size)
        assertTrue(Achievements.ALL.size >= 30)
    }

    @Test fun firstRoundIsAnnounced() {
        val c = AppController(InMemoryStore(), clock, today = { day }, random = Random(2))
        c.openGame(ChallengeType.MATH_SPRINT); c.start(); clock.advance(10_000); c.finish()
        val r = assertIs<Screen.Result>(c.state.value.screen)
        assertTrue(r.badgesUnlocked.any { it.endsWith("First round") })
        assertTrue(c.badges().first { it.badge.id == "first_play" }.earned)
        // Not announced again.
        c.openGame(ChallengeType.MATH_SPRINT); c.start(); clock.advance(10_000); c.finish()
        assertFalse(assertIs<Screen.Result>(c.state.value.screen).badgesUnlocked.any { it.endsWith("First round") })
    }

    @Test fun existingProgressUnlocksQuietly() {
        val store = InMemoryStore()
        // Progress from before badges existed: 120 plays, a 9-day best streak.
        store.putInt("total_plays", 120)
        store.putInt("streak_best", 9)
        val c = AppController(store, clock, today = { day }, random = Random(2))
        c.openGame(ChallengeType.MATH_SPRINT); c.start(); clock.advance(10_000); c.finish()
        val r = assertIs<Screen.Result>(c.state.value.screen)
        assertFalse(r.badgesUnlocked.any { it.endsWith("Regular") })
        assertFalse(r.badgesUnlocked.any { it.endsWith("One week") })
        val views = c.badges().associateBy { it.badge.id }
        assertTrue(views.getValue("rounds_100").earned)
        assertTrue(views.getValue("streak_7").earned)
        assertFalse(views.getValue("streak_30").earned)
        assertEquals(9, views.getValue("streak_30").current)
    }

    @Test fun bestComboIsKept() {
        val store = InMemoryStore()
        val c = AppController(store, clock, today = { day }, random = Random(2))
        store.putInt("hot_combo", 4)
        assertEquals(4, c.repo.bestCombo())
    }
}
