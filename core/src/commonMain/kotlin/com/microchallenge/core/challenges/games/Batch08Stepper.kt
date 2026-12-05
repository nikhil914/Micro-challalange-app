package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.ChallengeSession
import com.microchallenge.core.challenges.MAX_DIFFICULTY
import com.microchallenge.core.challenges.MIN_DIFFICULTY
import com.microchallenge.core.challenges.Scoring
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeResult
import com.microchallenge.core.model.ChallengeType
import kotlin.math.min

/**
 * Shared base for the motion games of batch 08 (Orbit Hop, Comet Weave, Pendulum Drop, ...).
 *
 * Physics runs in fixed steps of [STEP_S] seconds. [advance] catches the simulation up with
 * [clock] whenever the screen reads state or the player acts, so a session stays a pure,
 * deterministic state machine: the same seed and the same clock readings replay the same run.
 *
 * Subclasses implement [tick] (one physics step) and call [burst] for events the screen
 * should celebrate with particles (a catch, a crash, a splash). The screen draws each burst
 * from its age alone, so effects need no state of their own.
 */
abstract class Batch08Stepper(
    difficulty: Int,
    private val clock: Clock,
    final override val type: ChallengeType,
) : ChallengeSession {

    /** Something worth a particle effect: where (world units), when (sim seconds), and what kind. */
    data class Burst(val x: Float, val y: Float, val timeS: Float, val kind: Int, val good: Boolean)

    final override val difficulty: Int = difficulty.coerceIn(MIN_DIFFICULTY, MAX_DIFFICULTY)

    private val startMs: Long = clock.monotonicMs()
    protected val roundMs: Long get() = type.durationMs

    /** Sim time reached so far, in seconds. */
    var simTimeS: Float = 0f
        private set

    /** Hits and misses so far; the screen watches them for haptics and edge flashes. */
    var good: Int = 0
        protected set
    var bad: Int = 0
        protected set

    private val recent = ArrayDeque<Burst>()

    /** Recent bursts, oldest first (at most [MAX_BURSTS]). */
    val bursts: List<Burst> get() { advance(); return recent.toList() }

    /** True once the run ended early (all lives lost). */
    protected var ended: Boolean = false

    private var finished = false

    fun elapsedMs(): Long = (clock.monotonicMs() - startMs).coerceIn(0L, roundMs)

    val isTimeUp: Boolean get() = clock.monotonicMs() - startMs >= roundMs

    /** True while the player can still act. */
    val isRunning: Boolean get() { advance(); return !ended && !finished && !isTimeUp }

    override val isComplete: Boolean get() { advance(); return ended }

    /** 0..1 share of the round that has passed, for difficulty ramps. */
    protected val progress: Float get() = simTimeS * 1000f / roundMs

    /** Runs physics up to the clock. Safe to call any number of times. */
    fun advance() {
        if (finished) return
        val target = min(elapsedMs(), roundMs) / 1000f
        while (!ended && simTimeS + STEP_S <= target) {
            simTimeS += STEP_S
            tick(STEP_S)
        }
    }

    /** One physics step of [dt] seconds. */
    protected abstract fun tick(dt: Float)

    protected fun burst(x: Float, y: Float, kind: Int, good: Boolean) {
        recent.addLast(Burst(x, y, simTimeS, kind, good))
        while (recent.size > MAX_BURSTS) recent.removeFirst()
    }

    /** Units of play earned so far, before pacing. One unit is about one catch. */
    protected abstract fun units(): Double

    /** Units in a 10 s slice that count as a good, appropriately hard run (performance 1.0). */
    protected abstract val goodUnitsPer10s: Double

    /** Points for one unit of play in a 10 s slice: a good run scores about 640 before the difficulty bonus. */
    protected open val pointsPerUnit: Double get() = 640.0 / goodUnitsPer10s

    protected abstract fun detail(): String

    override fun finish(): ChallengeResult {
        advance()
        finished = true
        val paced = units().coerceAtLeast(0.0) * type.paceFactor
        val raw = paced * pointsPerUnit * Scoring.difficultyBonus(difficulty)
        return ChallengeResult(
            type = type,
            score = Scoring.clampScore(raw),
            performance = (paced / goodUnitsPer10s).coerceIn(0.0, 1.0),
            difficulty = difficulty,
            correct = good,
            mistakes = bad,
            durationMs = elapsedMs(),
            detail = detail(),
        )
    }

    companion object {
        const val STEP_S = 1f / 120f
        const val MAX_BURSTS = 16

        /** Difficulty 1..10 mapped onto 0..1. */
        fun level(d: Int): Float = (d.coerceIn(MIN_DIFFICULTY, MAX_DIFFICULTY) - 1) / 9f
    }
}
