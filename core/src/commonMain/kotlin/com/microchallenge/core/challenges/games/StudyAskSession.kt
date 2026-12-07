package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.ChallengeSession
import com.microchallenge.core.challenges.MAX_DIFFICULTY
import com.microchallenge.core.challenges.MIN_DIFFICULTY
import com.microchallenge.core.challenges.Scoring
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeResult
import kotlin.random.Random

/**
 * Shared engine for "study, then answer from memory" games: a scene (a map, a price list, a
 * witness statement) is shown for [studyMs], then hidden while a few questions about it are
 * asked one by one. After the last question a new scene appears. The player can end the study
 * early with [ready].
 *
 * Subclasses build scenes and questions. Scores are paced to 10 s like [QuizSession].
 */
abstract class StudyAskSession<S, Q : QuizQuestion>(
    difficulty: Int,
    protected val random: Random,
    protected val clock: Clock,
) : ChallengeSession {

    enum class Phase { STUDY, ASK }

    final override val difficulty: Int = difficulty.coerceIn(MIN_DIFFICULTY, MAX_DIFFICULTY)

    private val startMs: Long = clock.monotonicMs()

    /** How long each new scene stays visible. */
    protected abstract val studyMs: Long

    /** Points per right answer before the difficulty bonus. */
    protected abstract val pointsPerCorrect: Double

    /** Right answers per 10 s that count as a full-performance run. */
    protected abstract val targetCorrect: Double

    protected open val pointsPerMistake: Double get() = pointsPerCorrect * 0.6

    /** Builds a new scene together with the questions asked about it (at least one). */
    protected abstract fun newScene(): Pair<S, List<Q>>

    private var sceneData: Pair<S, List<Q>>? = null
    private var sceneStartMs = 0L
    private var studyEnded = false
    private var askIndex = 0

    /** Scenes shown so far (1 after the first one is built). */
    var sceneNumber: Int = 0
        private set

    var correct: Int = 0
        private set
    var mistakes: Int = 0
        private set
    var streak: Int = 0
        private set
    var bestStreak: Int = 0
        private set
    var lastAnswerCorrect: Boolean? = null
        private set

    /** The question the last answer was given to, and the index picked, for a short reveal. */
    var lastQuestion: Q? = null
        private set
    var lastPicked: Int = -1
        private set

    /** Increments on every accepted answer; handy for de-duplicating taps. */
    var answeredCount: Int = 0
        private set

    override val isComplete: Boolean get() = false

    protected val roundMs: Long get() = type.durationMs

    fun elapsedMs(): Long = (clock.monotonicMs() - startMs).coerceIn(0L, roundMs)

    private fun data(): Pair<S, List<Q>> = sceneData ?: startScene()

    private fun startScene(): Pair<S, List<Q>> {
        val d = newScene()
        require(d.second.isNotEmpty())
        sceneData = d
        sceneStartMs = elapsedMs()
        studyEnded = false
        askIndex = 0
        sceneNumber++
        return d
    }

    /** What the player studies (still valid while the questions are asked). */
    val scene: S get() = data().first

    /** Questions about the current scene. */
    val questions: List<Q> get() = data().second

    val phase: Phase get() {
        data()
        return if (studyEnded || elapsedMs() - sceneStartMs >= studyMs) Phase.ASK else Phase.STUDY
    }

    /** 0..1 share of the study time left, for a shrinking bar. */
    val studyLeft: Float get() {
        data()
        if (phase != Phase.STUDY) return 0f
        return (1f - (elapsedMs() - sceneStartMs).toFloat() / studyMs).coerceIn(0f, 1f)
    }

    /** Index of the question on screen within [questions]. */
    val questionIndex: Int get() { data(); return askIndex }

    /** The question on screen now (also known during the study, so the UI can lay it out). */
    val current: Q get() = data().second[askIndex]

    /** Ends the study early. */
    fun ready() {
        data()
        if (elapsedMs() < roundMs) studyEnded = true
    }

    /**
     * Pick option [index] of [current]. Returns true when right. Ignored (false) while studying,
     * after the round ends, or for an index out of range.
     */
    fun answer(index: Int): Boolean {
        val q = current
        if (phase != Phase.ASK || elapsedMs() >= roundMs || index !in q.options.indices) return false
        val ok = index == q.answerIndex
        if (ok) {
            correct++
            streak++
            bestStreak = maxOf(bestStreak, streak)
        } else {
            mistakes++
            streak = 0
        }
        lastAnswerCorrect = ok
        lastQuestion = q
        lastPicked = index
        answeredCount++
        askIndex++
        if (askIndex >= data().second.size) startScene()
        return ok
    }

    protected open fun detail(accuracy: Double): String =
        if (correct + mistakes == 0) "No answers" else "$correct right · ${(accuracy * 100).toInt()}% accurate"

    override fun finish(): ChallengeResult {
        val pace = type.paceFactor
        val raw = (correct * pointsPerCorrect - mistakes * pointsPerMistake) * pace * Scoring.difficultyBonus(difficulty)
        val accuracy = Scoring.accuracy(correct, mistakes)
        val performance = ((correct * pace / targetCorrect) * accuracy * accuracy).coerceIn(0.0, 1.0)
        return ChallengeResult(
            type = type,
            score = Scoring.clampScore(raw),
            performance = performance,
            difficulty = difficulty,
            correct = correct,
            mistakes = mistakes,
            durationMs = elapsedMs(),
            detail = detail(accuracy),
            timestampMs = clock.wallMs(),
        )
    }
}
