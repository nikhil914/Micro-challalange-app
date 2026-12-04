package com.microchallenge.core.challenges.games

import com.microchallenge.core.engine.Clock
import com.microchallenge.core.model.ChallengeType
import kotlin.random.Random

/**
 * One maze of [ArrowMazeSession]: a [size] x [size] grid of arrows (0 up, 1 right, 2 down,
 * 3 left; no arrow points off the grid). Start on [start], step [steps] times in the direction
 * of the arrow you stand on, and tap the cell you end on.
 */
data class ArrowMaze(
    val size: Int,
    val arrows: List<Int>,
    val start: Int,
    val steps: Int,
) : QuizQuestion {
    /** Cells visited, from [start] to the end (size steps + 1). */
    val path: List<Int> get() = (1..steps).runningFold(start) { cell, _ -> move(cell, arrows[cell]) }
    val end: Int get() = path.last()
    override val answerIndex: Int get() = end
    override val options: List<String> get() = List(size * size) { "${it / size + 1}-${it % size + 1}" }

    private fun move(cell: Int, dir: Int): Int = when (dir) {
        0 -> cell - size
        1 -> cell + 1
        2 -> cell + size
        else -> cell - 1
    }
}

/**
 * Arrow Maze: every square holds an arrow. From the start square, hop the given number of times,
 * each hop following the arrow you are on. Tap where you land.
 *
 * Difficulty: a 4 x 4 grid on levels 1-4, 5 x 5 from level 5; hops grow from 3 to 8.
 */
class ArrowMazeSession(
    difficulty: Int,
    random: Random,
    clock: Clock,
) : QuizSession<ArrowMaze>(difficulty, random, clock) {

    override val type: ChallengeType = ChallengeType.ARROW_MAZE
    override val pointsPerCorrect: Double = 120.0
    override val targetCorrect: Double = 5.0

    val size: Int = if (this.difficulty >= 5) 5 else 4
    val steps: Int = 3 + (this.difficulty - 1) * 5 / 9

    override fun generate(): ArrowMaze {
        var maze: ArrowMaze
        var tries = 0
        do {
            val n = size
            val arrows = List(n * n) { cell ->
                val r = cell / n
                val c = cell % n
                // Plain list, not buildList: inside buildList `size` would mean the list's size.
                val dirs = ArrayList<Int>(4)
                if (r > 0) dirs += 0
                if (c < n - 1) dirs += 1
                if (r < n - 1) dirs += 2
                if (c > 0) dirs += 3
                dirs[random.nextInt(dirs.size)]
            }
            maze = ArrowMaze(size, arrows, random.nextInt(size * size), steps)
            tries++
            // Bouncing between two cells, or ending at the start, makes the answer guessable.
        } while (tries < 50 && (maze.end == maze.start || maze.path.toSet().size < minOf(steps, 4)))
        return maze
    }

    override fun detail(accuracy: Double): String =
        if (correct + mistakes == 0) "No answers" else "$correct mazes · ${(accuracy * 100).toInt()}% accurate"
}
