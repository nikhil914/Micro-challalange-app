package com.microchallenge.core.challenges.games

import com.microchallenge.core.challenges.PuzzleSession
import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * Code Crack: find a hidden code of [length] symbols chosen from [symbolCount]. After each
 * guess, gold pegs count symbols in the right spot and silver pegs count right symbols in
 * the wrong spot.
 *
 * Length 3 at levels 1-3, 4 at 4-7, 5 at 8-10; 5, 6 or 7 symbols; from level 6 a symbol may
 * appear more than once. Each submitted guess is a move; par is length + 2. A hint reveals
 * one spot of the code and locks it in the guess row.
 */
class CodeCrackSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : PuzzleSession(ChallengeType.CODE_CRACK, difficulty, clock) {

    /** One submitted guess and its pegs. */
    data class Guess(val symbols: List<Int>, val exact: Int, val partial: Int)

    val length: Int = when {
        this.difficulty <= 3 -> 3
        this.difficulty <= 7 -> 4
        else -> 5
    }

    val symbolCount: Int = when {
        this.difficulty <= 2 -> 5
        this.difficulty <= 6 -> 6
        else -> 7
    }

    val repeatsAllowed: Boolean = this.difficulty >= 6

    private val code: IntArray =
        if (repeatsAllowed) IntArray(length) { random.nextInt(symbolCount) }
        else (0 until symbolCount).shuffled(random).take(length).toIntArray()

    override val par: Int = length + 2

    private val slots = IntArray(length) { -1 }
    private val revealed = BooleanArray(length)
    private val history = mutableListOf<Guess>()

    val guesses: List<Guess> get() = history

    /** Symbol in guess slot [i], or -1. */
    fun slot(i: Int): Int = slots.getOrElse(i) { -1 }

    /** True when a hint fixed slot [i] to the code's symbol. */
    fun isRevealed(i: Int): Boolean = revealed.getOrElse(i) { false }

    fun codeAt(i: Int): Int = code[i]

    val isGuessFull: Boolean get() = slots.all { it >= 0 }

    /** Puts [symbol] in the first empty slot. */
    fun put(symbol: Int): Boolean {
        if (!isActive || symbol !in 0 until symbolCount) return false
        val i = slots.indexOfFirst { it < 0 }
        if (i < 0) return false
        slots[i] = symbol
        return true
    }

    /** Empties slot [i] (not a revealed one). */
    fun clear(i: Int): Boolean {
        if (!isActive || i !in 0 until length || revealed[i] || slots[i] < 0) return false
        slots[i] = -1
        return true
    }

    /** Empties the last filled, unrevealed slot. */
    fun backspace(): Boolean {
        val i = (length - 1 downTo 0).firstOrNull { slots[it] >= 0 && !revealed[it] } ?: return false
        return clear(i)
    }

    /** Scores the full guess row. Returns the guess, or null when the row isn't full. */
    fun submit(): Guess? {
        if (!isActive || !isGuessFull) return null
        val g = score(slots.toList())
        history.add(g)
        countMove()
        if (g.exact == length) {
            markSolved()
        } else {
            for (i in 0 until length) if (!revealed[i]) slots[i] = -1
        }
        return g
    }

    /** Pegs for [guess] against the code. */
    fun score(guess: List<Int>): Guess {
        var exact = 0
        val codeLeft = IntArray(symbolCount)
        val guessLeft = IntArray(symbolCount)
        for (i in 0 until length) {
            if (guess[i] == code[i]) exact++ else { codeLeft[code[i]]++; guessLeft[guess[i]]++ }
        }
        var partial = 0
        for (s in 0 until symbolCount) partial += minOf(codeLeft[s], guessLeft[s])
        return Guess(guess, exact, partial)
    }

    override val canHint: Boolean get() = isActive && revealed.count { !it } > 1

    override fun hint(): Boolean {
        if (!canHint) return false
        val i = (0 until length).firstOrNull { !revealed[it] && slots[it] != code[it] }
            ?: (0 until length).first { !revealed[it] }
        revealed[i] = true
        slots[i] = code[i]
        countHint()
        return true
    }

    override fun detailExtra(): String = "$length-symbol code"
}
