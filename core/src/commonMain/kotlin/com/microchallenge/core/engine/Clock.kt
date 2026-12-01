package com.microchallenge.core.engine

/**
 * Time source abstraction. Each platform supplies a monotonic source (Android:
 * SystemClock.elapsedRealtimeNanos(), not affected by wall-clock changes); tests use [FakeClock].
 */
interface Clock {
    /** Monotonic time in milliseconds, for measuring durations. */
    fun monotonicMs(): Long

    /** Wall-clock epoch millis, for dates (streaks, daily challenge). */
    fun wallMs(): Long
}

class FakeClock(var mono: Long = 0L, var wall: Long = 0L) : Clock {
    override fun monotonicMs() = mono
    override fun wallMs() = wall
    fun advance(ms: Long) { mono += ms; wall += ms }
}
