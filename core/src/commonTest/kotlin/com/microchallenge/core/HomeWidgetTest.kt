package com.microchallenge.core

import com.microchallenge.core.engine.ChallengePicker
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.engine.HomeWidget
import com.microchallenge.core.shell.AppController
import com.microchallenge.core.store.InMemoryStore
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HomeWidgetTest {
    private val day = 20_810L

    @Test fun freshInstallShowsTodaysDailyReady() {
        val s = HomeWidget.snapshot(InMemoryStore(), day)
        assertEquals(0, s.streak)
        assertEquals(ChallengePicker.dailyType(day).title, s.dailyTitle)
        assertFalse(s.dailyDone)
        assertTrue(s.status.startsWith("Ready"))
        assertEquals("Play", s.action)
    }

    @Test fun afterTheDailyItShowsTheScore() {
        val store = InMemoryStore()
        val clock = FakeClock(mono = 1_000L, wall = 1_700_000_000_000L)
        val c = AppController(store, clock, today = { day }, random = Random(1))
        c.openDaily(); c.start(); clock.advance(120_000); c.finish()
        val s = HomeWidget.snapshot(store, day)
        assertTrue(s.dailyDone)
        assertEquals(1, s.streak)
        assertTrue(s.status.startsWith("Done"))
        assertEquals("Play more", s.action)
        // The next day the Daily is ready again and the streak still shows.
        val tomorrow = HomeWidget.snapshot(store, day + 1)
        assertFalse(tomorrow.dailyDone)
        assertEquals(1, tomorrow.streak)
    }

    @Test fun starTiers() {
        assertEquals("☆☆☆", HomeWidget.stars(299))
        assertEquals("★☆☆", HomeWidget.stars(300))
        assertEquals("★★☆", HomeWidget.stars(600))
        assertEquals("★★★", HomeWidget.stars(1000))
    }
}
