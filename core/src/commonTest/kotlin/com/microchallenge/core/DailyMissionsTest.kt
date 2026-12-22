package com.microchallenge.core

import com.microchallenge.core.engine.DailyMissions
import com.microchallenge.core.engine.FakeClock
import com.microchallenge.core.engine.Mission
import com.microchallenge.core.engine.PlayFacts
import com.microchallenge.core.model.ChallengeType
import com.microchallenge.core.model.Skill
import com.microchallenge.core.shell.AppController
import com.microchallenge.core.shell.Screen
import com.microchallenge.core.store.InMemoryStore
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class DailyMissionsTest {
    private val day = 20_811L // a Monday? doesn't matter for most tests

    @Test fun threeDistinctMissionsAtMostOneSkill() {
        for (d in day until day + 60) {
            val picks = DailyMissions.pick(d, allGamesPlayed = false)
            assertEquals(3, picks.size)
            assertEquals(3, picks.toSet().size)
            assertTrue(picks.count { it.kind == Mission.Kind.SKILL_SILVER } <= 1)
        }
    }

    @Test fun sameDaySamePicks() {
        assertEquals(DailyMissions.pick(day, false), DailyMissions.pick(day, false))
    }

    @Test fun noNewGameMissionOnceEveryGameIsPlayed() {
        for (d in day until day + 60) {
            assertTrue(DailyMissions.pick(d, allGamesPlayed = true).none { it.kind == Mission.Kind.NEW_GAME })
        }
    }

    @Test fun encodeDecode() {
        val m = Mission(Mission.Kind.SKILL_SILVER, Skill.MATH)
        assertEquals(m, Mission.decode(m.encode()))
        assertEquals(Mission(Mission.Kind.DAILY), Mission.decode("DAILY"))
        assertEquals(null, Mission.decode("SKILL_SILVER"))
        assertEquals("Get silver or better in a Math game", m.text)
    }

    private fun facts(
        type: ChallengeType = ChallengeType.MATH_SPRINT, score: Int = 100, first: Boolean = false,
        beat: Boolean = false, combo: Int = 0, rounds: Int = 1, daily: Boolean = false,
    ) = PlayFacts(type, score, first, beat, combo, rounds, daily)

    @Test fun rules() {
        assertTrue(DailyMissions.isMet(Mission(Mission.Kind.SKILL_SILVER, Skill.MATH), facts(score = 600)))
        assertFalse(DailyMissions.isMet(Mission(Mission.Kind.SKILL_SILVER, Skill.MEMORY), facts(score = 900)))
        assertTrue(DailyMissions.isMet(Mission(Mission.Kind.HOT_RUN), facts(combo = 2)))
        assertTrue(DailyMissions.isMet(Mission(Mission.Kind.ROUNDS), facts(rounds = 3)))
        assertFalse(DailyMissions.isMet(Mission(Mission.Kind.ROUNDS), facts(rounds = 2)))
        assertTrue(DailyMissions.isMet(Mission(Mission.Kind.GOLD), facts(score = 850)))
        assertTrue(DailyMissions.isMet(Mission(Mission.Kind.UNTIMED), facts(type = ChallengeType.untimed.first(), score = 300)))
        assertFalse(DailyMissions.isMet(Mission(Mission.Kind.UNTIMED), facts(score = 300)))
    }

    @Test fun completingAllGivesBonusOnceAndADot() {
        val store = InMemoryStore()
        store.putLong("missions_day", day)
        store.putString("missions_list", "DAILY,GOLD,HOT_RUN")
        val m = DailyMissions(store)
        val first = m.onPlay(day, false, facts(score = 900, daily = true))
        assertEquals(listOf(Mission(Mission.Kind.DAILY), Mission(Mission.Kind.GOLD)), first.completed)
        assertEquals(0, first.bonusXp)
        val second = m.onPlay(day, false, facts(score = 900, combo = 2))
        assertEquals(listOf(Mission(Mission.Kind.HOT_RUN)), second.completed)
        assertEquals(DailyMissions.BONUS_XP, second.bonusXp)
        val board = m.board(day, false)
        assertTrue(board.allDone)
        assertFalse(board.canSwap)
        assertTrue(board.week[com.microchallenge.core.engine.LocalDays.mondayIndex(day)])
        assertEquals(1, m.perfectDaysTotal())
        assertEquals(com.microchallenge.core.engine.MissionUpdate.NONE, m.onPlay(day, false, facts(score = 900, combo = 3)))
    }

    @Test fun newDayResetsProgress() {
        val store = InMemoryStore()
        val m = DailyMissions(store)
        m.board(day, false)
        m.onPlay(day, false, facts(score = 1000, first = true, beat = true, combo = 5, rounds = 5, daily = true))
        assertTrue(m.board(day, false).doneCount > 0)
        assertEquals(0, m.board(day + 1, false).doneCount)
    }

    @Test fun swapOncePerDayOnlyUnfinished() {
        val store = InMemoryStore()
        val m = DailyMissions(store)
        val before = m.board(day, false)
        assertTrue(before.canSwap)
        assertTrue(m.swap(day, 0, false))
        val after = m.board(day, false)
        assertNotEquals(before.missions[0].mission, after.missions[0].mission)
        assertEquals(before.missions[1], after.missions[1])
        assertFalse(after.canSwap)
        assertFalse(m.swap(day, 1, false))
    }

    @Test fun controllerReportsMissionsOnResult() {
        val store = InMemoryStore()
        val clock = FakeClock(mono = 1_000L, wall = 1_700_000_000_000L)
        val c = AppController(store, clock, today = { day }, random = Random(5))
        val board = c.missionBoard()
        val xpBefore = c.repo.xp()
        // The first play of any game meets "play a game you've never played" when it is on the board.
        c.openGame(ChallengeType.MATH_SPRINT); c.start(); clock.advance(10_000); c.finish()
        val r = assertIs<Screen.Result>(c.state.value.screen)
        if (board.missions.any { it.mission.kind == Mission.Kind.NEW_GAME }) {
            assertTrue("Play a game you've never played" in r.missionsDone)
        }
        assertEquals(xpBefore + r.xpGain.total + r.missionBonusXp, c.repo.xp())
        val rev = c.state.value.revision
        c.swapMission(c.missionBoard().missions.indexOfFirst { !it.done })
        assertEquals(rev + 1, c.state.value.revision)
    }
}
