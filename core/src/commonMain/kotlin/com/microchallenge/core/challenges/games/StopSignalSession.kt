package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.ChallengeSession
import com.microchallenge.core.challenges.MAX_DIFFICULTY
import com.microchallenge.core.challenges.MIN_DIFFICULTY
import com.microchallenge.core.challenges.Scoring
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.CHALLENGE_DURATION_MS
import com.microchallenge.core.model.ChallengeResult
import com.microchallenge.core.model.ChallengeType
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * One trial. A GO target appears at [onsetMs]. On a stop trial it turns into a STOP sign
 * at [stopAtMs] and must not be tapped at all. A tap counts for the trial until [responseEndMs].
 */
data class StopTrial(
    val index: Int,
    val onsetMs: Long,
    val hideMs: Long,
    val responseEndMs: Long,
    /** When the stop sign shows, or -1 for a plain GO trial. */
    val stopAtMs: Long,
) {
    val isStop: Boolean get() = stopAtMs >= 0
}

enum class StopTapOutcome { HIT, FAILED_STOP, STRAY, IGNORED }

/**
 * Stop Signal: a harder cousin of Go / No-Go. Every target starts out the same, so the
 * player has to tap fast, but now and then it flips to a STOP sign a moment after it
 * appears and the tap has to be held back.
 *
 * Difficulty: targets come faster, and the stop sign comes later (170 ms after onset at
 * level 1, up to 350 ms at level 10), which makes stopping harder.
 */
class StopSignalSession(
    difficulty: Int,
    random: Random,
    private val clock: Clock,
) : ChallengeSession {

    override val type: ChallengeType = ChallengeType.STOP_SIGNAL
    override val difficulty: Int = difficulty.coerceIn(MIN_DIFFICULTY, MAX_DIFFICULTY)

    private val startMs: Long = clock.monotonicMs()

    /** Nominal gap between onsets, ms. */
    val intervalMs: Long = 1000L - this.difficulty * 35L

    /** Delay from onset to the stop sign, ms. */
    val stopDelayMs: Long = 150L + this.difficulty * 20L

    val trials: List<StopTrial> = buildTrials(random)

    val goCount: Int = trials.count { !it.isStop }
    val stopCount: Int = trials.size - goCount

    private val responded = BooleanArray(trials.size)
    private val reactionTimes = mutableListOf<Long>()

    var hits: Int = 0
        private set
    var failedStops: Int = 0
        private set
    var strayTaps: Int = 0
        private set

    var lastOutcome: StopTapOutcome? = null
        private set
    var lastOutcomeIndex: Int = -1
        private set

    val meanReactionMs: Long?
        get() = if (reactionTimes.isEmpty()) null else reactionTimes.average().roundToInt().toLong()

    fun elapsedMs(): Long = (clock.monotonicMs() - startMs).coerceIn(0L, CHALLENGE_DURATION_MS)

    override val isComplete: Boolean
        get() = trials.isEmpty() || elapsedMs() >= trials.last().responseEndMs

    /** The trial on screen now, or null between trials. */
    fun visible(): StopTrial? {
        val t = elapsedMs()
        return trials.firstOrNull { t >= it.onsetMs && t < it.hideMs }
    }

    /** True when [trial] is showing its stop sign right now. */
    fun isStopShowing(trial: StopTrial): Boolean = trial.isStop && elapsedMs() >= trial.stopAtMs

    fun wasResponded(index: Int): Boolean = index in responded.indices && responded[index]

    /** Stop trials whose window closed with no tap. */
    val successfulStops: Int
        get() {
            val t = elapsedMs()
            return trials.count { it.isStop && !responded[it.index] && t >= it.responseEndMs }
        }

    /** GO trials whose window closed with no tap. */
    val misses: Int
        get() {
            val t = elapsedMs()
            return trials.count { !it.isStop && !responded[it.index] && t >= it.responseEndMs }
        }

    /** Register a tap (call on touch-down). */
    fun tap(): StopTapOutcome {
        val t = elapsedMs()
        if (t >= CHALLENGE_DURATION_MS) return record(StopTapOutcome.IGNORED, -1)
        val trial = trials.firstOrNull { t >= it.onsetMs && t < it.responseEndMs }
        if (trial == null || responded[trial.index]) {
            strayTaps++
            return record(StopTapOutcome.STRAY, trial?.index ?: -1)
        }
        responded[trial.index] = true
        return if (trial.isStop) {
            failedStops++
            record(StopTapOutcome.FAILED_STOP, trial.index)
        } else {
            hits++
            reactionTimes += t - trial.onsetMs
            record(StopTapOutcome.HIT, trial.index)
        }
    }

    private fun record(o: StopTapOutcome, index: Int): StopTapOutcome {
        lastOutcome = o
        lastOutcomeIndex = index
        return o
    }

    override fun finish(): ChallengeResult {
        val hitRate = if (goCount == 0) 0.0 else hits.toDouble() / goCount
        val stopRate = if (stopCount == 0) 1.0 else 1.0 - failedStops.toDouble() / stopCount
        val rtFactor = meanReactionMs?.let { ((RT_SLOW - it) / (RT_SLOW - RT_FAST)).coerceIn(0.0, 1.0) } ?: 0.0
        val raw = (hitRate * 450 + hitRate * rtFactor * 250 + hitRate * stopRate * 200 -
            failedStops * 40 - strayTaps * 15) * Scoring.difficultyBonus(difficulty)
        val performance = (hitRate * (0.4 + 0.6 * stopRate) * (0.6 + 0.4 * rtFactor) - strayTaps * 0.02)
            .coerceIn(0.0, 1.0)
        val detail = if (hits + failedStops == 0) "No hits" else buildString {
            append("$hits/$goCount hits")
            meanReactionMs?.let { append(" · avg $it ms") }
            append(" · stopped ${stopCount - failedStops}/$stopCount")
        }
        return ChallengeResult(
            type = type,
            score = if (hits == 0) 0 else Scoring.clampScore(raw),
            performance = if (hits == 0) 0.0 else performance,
            difficulty = difficulty,
            correct = hits,
            mistakes = failedStops + misses,
            durationMs = elapsedMs(),
            detail = detail,
            timestampMs = clock.wallMs(),
        )
    }

    private fun buildTrials(random: Random): List<StopTrial> {
        val onsets = mutableListOf<Long>()
        var t = LEAD_IN_MS
        while (true) {
            val gap = (intervalMs * (0.85 + random.nextDouble() * 0.30)).toLong()
            if (t + gap > CHALLENGE_DURATION_MS) break
            onsets += t
            t += gap
        }
        val n = onsets.size
        val stops = (n * STOP_SHARE).roundToInt()
        // The first two trials are always GO so the rhythm is learned before any stop.
        val kinds = List(2.coerceAtMost(n)) { false } +
            (List(stops) { true } + List((n - 2 - stops).coerceAtLeast(0)) { false }).shuffled(random)
        val display = (intervalMs * DISPLAY_FRACTION).toLong()
        return onsets.mapIndexed { i, onset ->
            val end = if (i + 1 < n) onsets[i + 1] else minOf(onset + intervalMs, CHALLENGE_DURATION_MS)
            StopTrial(
                index = i,
                onsetMs = onset,
                hideMs = onset + minOf(display, end - onset),
                responseEndMs = end,
                stopAtMs = if (kinds.getOrElse(i) { false }) onset + stopDelayMs else -1L,
            )
        }
    }

    companion object {
        const val LEAD_IN_MS = 600L
        const val STOP_SHARE = 0.25
        const val DISPLAY_FRACTION = 0.7
        const val RT_FAST = 250.0
        const val RT_SLOW = 600.0
    }
}
