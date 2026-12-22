package com.microchallenge.core.engine

import com.microchallenge.core.store.KeyValueStore
import com.microchallenge.core.store.ProgressRepository
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * The opt-in daily reminder: one local notification a day at a time the player picks.
 * Pure rules; each platform only schedules the alarm and shows what [messageFor] returns.
 *
 * - Nothing is sent once the player has played today.
 * - After [QUIET_AFTER_DAYS] days without a play it goes quiet, and comes back once they play again.
 * - The text names today's Daily and, from 2 days on, the streak. No guilt, no loss wording.
 */
object DailyReminder {
    /** Settings keys, shared by the app shell and the platform alarm code. */
    const val K_ON = "setting_reminder"
    const val K_MINUTES = "setting_reminder_minutes"
    /** Once per install: the result-screen offer was shown. Survives a progress reset. */
    const val K_OFFERED = "reminder_offered"

    /** 7:00 PM. */
    const val DEFAULT_MINUTES = 19 * 60
    const val QUIET_AFTER_DAYS = 3
    /** Streak length that makes the result screen offer the reminder. */
    const val OFFER_STREAK = 2

    data class Message(val title: String, val body: String)

    /** What to show today, or null to stay silent. */
    fun message(today: Long, lastPlayDay: Long?, streak: Int): Message? {
        if (lastPlayDay != null && lastPlayDay >= today) return null
        if (lastPlayDay != null && today - lastPlayDay > QUIET_AFTER_DAYS) return null
        val daily = ChallengePicker.dailyType(today)
        val length = if (daily.isUntimed) "No timer, play at your own pace." else "One ${daily.durationSeconds}-second round."
        return if (streak >= OFFER_STREAK) {
            Message("Keep your $streak-day streak going", "Today's Daily is ${daily.title}. $length")
        } else {
            Message("Today's Daily: ${daily.title}", length)
        }
    }

    /** [message] from saved progress, for code that runs with the app closed. */
    fun messageFor(store: KeyValueStore, today: Long): Message? {
        if (!store.getBoolean(K_ON, false)) return null
        val repo = ProgressRepository(store)
        val last = repo.history().maxOfOrNull { it.day }
        return message(today, last, StreakTracker.displayed(repo.streak(), today))
    }

    /** Offer the reminder on the result screen: once, after a first Daily or a 2-day streak. */
    fun shouldOffer(supported: Boolean, alreadyOffered: Boolean, reminderOn: Boolean, isDaily: Boolean, streak: Int): Boolean =
        supported && !alreadyOffered && !reminderOn && (isDaily || streak >= OFFER_STREAK)

    /** Next wall-clock time (epoch ms) strictly after [nowMs] at [minutesOfDay] local time in [zone]. */
    @OptIn(ExperimentalTime::class)
    fun nextFireMs(nowMs: Long, minutesOfDay: Int, zone: TimeZone = TimeZone.currentSystemDefault()): Long {
        val m = minutesOfDay.coerceIn(0, 24 * 60 - 1)
        val time = LocalTime(m / 60, m % 60)
        val now = Instant.fromEpochMilliseconds(nowMs)
        var date: LocalDate = now.toLocalDateTime(zone).date
        repeat(3) {
            val at = LocalDateTime(date, time).toInstant(zone)
            if (at > now) return at.toEpochMilliseconds()
            date = date.plus(1, DateTimeUnit.DAY)
        }
        return LocalDateTime(date, time).toInstant(zone).toEpochMilliseconds()
    }

    /** "7:00 PM", "8:30 AM". English only, like the rest of the app. */
    fun timeLabel(minutesOfDay: Int): String {
        val m = minutesOfDay.coerceIn(0, 24 * 60 - 1)
        val h = m / 60
        val hour12 = if (h % 12 == 0) 12 else h % 12
        return "$hour12:${(m % 60).toString().padStart(2, '0')} ${if (h < 12) "AM" else "PM"}"
    }
}
