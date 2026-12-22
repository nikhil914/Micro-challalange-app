package com.microchallenge.app.platform

/**
 * The opt-in daily reminder (rules in core's DailyReminder). Android schedules an alarm whose
 * receiver decides at fire time whether to notify; other platforms don't support it yet,
 * and the setting is hidden there.
 */
interface ReminderScheduler {
    /** False hides the setting and the result-screen offer. */
    val supported: Boolean

    /** Schedules the next reminder at [minutesOfDay] local time, or cancels it when [on] is false. */
    fun sync(on: Boolean, minutesOfDay: Int)

    /** Asks the OS for permission to notify; [onResult] gets true when notifications can be shown. */
    fun requestPermission(onResult: (Boolean) -> Unit)

    object None : ReminderScheduler {
        override val supported = false
        override fun sync(on: Boolean, minutesOfDay: Int) = Unit
        override fun requestPermission(onResult: (Boolean) -> Unit) = onResult(false)
    }
}
