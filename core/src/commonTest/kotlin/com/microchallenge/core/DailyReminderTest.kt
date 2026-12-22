package com.microchallenge.core

import com.microchallenge.core.engine.ChallengePicker
import com.microchallenge.core.engine.DailyReminder
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.model.ChallengeType
import com.microchallenge.core.shell.AppController
import com.microchallenge.core.shell.Screen
import com.microchallenge.core.store.InMemoryStore
import kotlinx.datetime.TimeZone
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DailyReminderTest {
    private val day = 20_800L

    @Test fun silentOncePlayedToday() {
        assertNull(DailyReminder.message(day, lastPlayDay = day, streak = 4))
    }

    @Test fun quietAfterThreeDaysAway() {
        assertNotNull(DailyReminder.message(day, lastPlayDay = day - 3, streak = 0))
        assertNull(DailyReminder.message(day, lastPlayDay = day - 4, streak = 0))
    }

    @Test fun newPlayerGetsTheDailyName() {
        val m = assertNotNull(DailyReminder.message(day, lastPlayDay = null, streak = 0))
        assertEquals("Today's Daily: ${ChallengePicker.dailyType(day).title}", m.title)
    }

    @Test fun streakShowsFromTwoDays() {
        val m = assertNotNull(DailyReminder.message(day, lastPlayDay = day - 1, streak = 5))
        assertEquals("Keep your 5-day streak going", m.title)
        assertTrue(m.body.startsWith("Today's Daily is ${ChallengePicker.dailyType(day).title}."))
        val one = assertNotNull(DailyReminder.message(day, lastPlayDay = day - 1, streak = 1))
        assertTrue(one.title.startsWith("Today's Daily"))
    }

    @Test fun messageForNeedsTheSettingOn() {
        val store = InMemoryStore()
        assertNull(DailyReminder.messageFor(store, day))
        store.putBoolean(DailyReminder.K_ON, true)
        assertNotNull(DailyReminder.messageFor(store, day))
    }

    @Test fun nextFireIsLaterToday() {
        val zone = TimeZone.UTC
        val midnight = day * 86_400_000L
        val at = DailyReminder.nextFireMs(midnight + 8 * 3_600_000L, 19 * 60, zone)
        assertEquals(midnight + 19 * 3_600_000L, at)
    }

    @Test fun nextFireRollsToTomorrow() {
        val zone = TimeZone.UTC
        val midnight = day * 86_400_000L
        val sevenPm = midnight + 19 * 3_600_000L
        assertEquals(sevenPm + 86_400_000L, DailyReminder.nextFireMs(sevenPm, 19 * 60, zone))
        assertEquals(sevenPm + 86_400_000L, DailyReminder.nextFireMs(sevenPm + 60_000L, 19 * 60, zone))
    }

    @Test fun timeLabels() {
        assertEquals("7:00 PM", DailyReminder.timeLabel(19 * 60))
        assertEquals("12:00 AM", DailyReminder.timeLabel(0))
        assertEquals("12:30 PM", DailyReminder.timeLabel(12 * 60 + 30))
        assertEquals("8:05 AM", DailyReminder.timeLabel(8 * 60 + 5))
    }

    // Through the app shell.

    private val clock = FakeClock(mono = 1_000L, wall = 1_700_000_000_000L)
    private val store = InMemoryStore()
    private fun controller(supported: Boolean = true) =
        AppController(store, clock, today = { day }, random = Random(3), remindersSupported = supported)

    private fun AppController.playDaily(): Screen.Result {
        openDaily(); start(); clock.advance(120_000); finish()
        return assertIs<Screen.Result>(state.value.screen)
    }

    @Test fun offeredOnceAfterFirstDaily() {
        val c = controller()
        assertTrue(c.playDaily().offerReminder)
        c.openGame(ChallengeType.MATH_SPRINT); c.start(); clock.advance(10_000); c.finish()
        assertFalse(assertIs<Screen.Result>(c.state.value.screen).offerReminder)
    }

    @Test fun notOfferedWithoutPlatformSupportOrWhenOn() {
        assertFalse(controller(supported = false).playDaily().offerReminder)
        val store2 = InMemoryStore().apply { putBoolean(DailyReminder.K_ON, true) }
        val c = AppController(store2, clock, today = { day }, random = Random(3), remindersSupported = true)
        c.openDaily(); c.start(); clock.advance(120_000); c.finish()
        assertFalse(assertIs<Screen.Result>(c.state.value.screen).offerReminder)
    }

    @Test fun normalPlayDoesNotOfferOnDayOne() {
        val c = controller()
        c.openGame(ChallengeType.MATH_SPRINT); c.start(); clock.advance(10_000); c.finish()
        assertFalse(assertIs<Screen.Result>(c.state.value.screen).offerReminder)
    }

    @Test fun settingsPersistAndSurviveReset() {
        val c = controller()
        c.setReminder(true)
        c.setReminderTime(8 * 60 + 30)
        c.playDaily()
        c.resetProgress()
        val again = controller()
        assertTrue(again.state.value.settings.reminderOn)
        assertEquals(8 * 60 + 30, again.state.value.settings.reminderMinutes)
    }
}
