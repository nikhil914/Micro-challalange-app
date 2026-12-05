package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock

/**
 * Fixed-step clock for the motion games. The simulation always advances in steps of
 * [stepMs], no matter how often the screen asks, so a seed plus the same inputs at the same
 * times always gives the same run (and tests can step it with a [com.microchallenge.core.engine.FakeClock]).
 *
 * Call [advanceTo] before reading state or applying input; it runs [step] once per whole
 * step between the last simulated time and now, capped at [limitMs].
 */
class StepTicker(
    private val clock: Clock,
    private val limitMs: Long,
    val stepMs: Long = STEP_MS,
) {
    private val startMs: Long = clock.monotonicMs()

    /** Simulated time in ms since the start of the round. */
    var simMs: Long = 0L
        private set

    /** Seconds per step, for the physics formulas. */
    val dt: Double = stepMs / 1000.0

    /** Real time since the start, capped at the round length. */
    fun nowMs(): Long = (clock.monotonicMs() - startMs).coerceIn(0L, limitMs)

    val isTimeUp: Boolean get() = clock.monotonicMs() - startMs >= limitMs

    /** Runs [step] until the simulation has caught up with the clock. */
    inline fun advanceTo(step: () -> Unit) {
        val target = nowMs()
        var guard = MAX_STEPS_PER_CALL
        while (simMs + stepMs <= target && guard-- > 0) {
            step()
            bump()
        }
        // After a very long gap (for example a debugger pause) skip ahead instead of
        // replaying minutes of physics in one frame.
        if (guard <= 0 && simMs + stepMs <= target) skipTo(target)
    }

    @PublishedApi
    internal fun bump() { simMs += stepMs }

    @PublishedApi
    internal fun skipTo(target: Long) { simMs = target - target % stepMs }

    companion object {
        /** 125 steps a second: smooth on 60 and 120 Hz screens, cheap enough for a phone. */
        const val STEP_MS = 8L
        const val MAX_STEPS_PER_CALL = 600
    }
}

/**
 * A short visual effect the screen draws around a game event (a splash, a pop, a sparkle).
 * [atMs] is simulation time, [x] and [y] are world units, [kind] is game specific.
 */
data class MotionFx(val atMs: Long, val x: Double, val y: Double, val kind: Int, val value: Int = 0)

/** Keeps only the most recent effects, so long rounds do not grow memory. */
class MotionFxLog(private val keep: Int = 24) {
    private val items = ArrayDeque<MotionFx>()
    val all: List<MotionFx> get() = items.toList()
    fun add(fx: MotionFx) {
        items.addLast(fx)
        while (items.size > keep) items.removeFirst()
    }
}
