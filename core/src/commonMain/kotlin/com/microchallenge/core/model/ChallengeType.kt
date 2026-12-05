package com.microchallenge.core.model

/** Cognitive skill a challenge mainly exercises. Used for stats grouping only (no medical claims). */
enum class Skill { MEMORY, SPEED, ATTENTION, LOGIC, MATH }

/**
 * Every micro-challenge in the app. Add a new type here, then register its
 * generator in [com.microchallenge.core.challenges.ChallengeRegistry].
 */
enum class ChallengeType(val title: String, val skill: Skill, val instructions: String) {
    REACTION_TAP("Reaction Tap", Skill.SPEED, "Wait for green, then tap as fast as you can."),
    NUMBER_MEMORY("Number Memory", Skill.MEMORY, "Memorize the digits, then type them back."),
    SEQUENCE_MEMORY("Pattern Recall", Skill.MEMORY, "Watch the tiles light up, then repeat the order."),
    COLOR_WORD("Color Clash", Skill.ATTENTION, "Tap the INK color, not the word."),
    MATH_SPRINT("Math Sprint", Skill.MATH, "Solve as many sums as you can."),
    ODD_ONE_OUT("Odd One Out", Skill.ATTENTION, "Find the one tile that is different."),
    GO_NO_GO("Go / No-Go", Skill.SPEED, "Tap on green circles. Never tap red."),
    QUICK_COMPARE("Bigger Number", Skill.LOGIC, "Tap the side with the bigger value."),
    FLANKER("Arrow Focus", Skill.ATTENTION, "Which way does the MIDDLE arrow point? Ignore the rest."),
    CHIMP_ORDER("Chimp Order", Skill.MEMORY, "Memorize where the numbers are, then tap them 1, 2, 3..."),
    RULE_SWITCH("Rule Switch", Skill.LOGIC, "Follow the rule shown on top. It keeps changing."),
    LIGHTS_OUT("Lights Out", Skill.LOGIC, "Tapping a tile flips it and its neighbours. Turn every light off."),
    NUMBER_SERIES("Next in Line", Skill.LOGIC, "Find the number that comes next in the pattern."),
    DOT_COUNT("Dot Flash", Skill.ATTENTION, "Dots flash for a moment. How many were there?"),
    SPOT_CHANGE("Spot the Change", Skill.MEMORY, "The grid blinks and one tile changes. Tap it."),
    STOP_CLOCK("Stop the Clock", Skill.SPEED, "Stop the timer as close to the target as you can."),
    MIRROR_MATCH("Mirror Match", Skill.LOGIC, "Same shape rotated, or a mirror image?"),
    COLOR_RUSH("Color Rush", Skill.SPEED, "Pop only the bubbles that match the target color. The target keeps changing."),
    PAIR_UP("Pair Up", Skill.MEMORY, "Remember the cards, then flip them two at a time to find pairs."),
    BUBBLE_SUM("Bubble Sum", Skill.MATH, "Pop bubbles that add up exactly to the target."),
    STAR_CATCHER("Star Catcher", Skill.SPEED, "Tap stars before they vanish. Never tap a bomb."),
    SLIDE_SHIFT("Slide Shift", Skill.LOGIC, "Swipe rows and columns to match the target pattern."),
    WEIGH_IN("Weigh In", Skill.LOGIC, "Read the scales and tap the heaviest (or lightest) weight."),
    BANK_SHOT("Bank Shot", Skill.LOGIC, "Drag back from the ball and let go. Bounce it into the hole."),
    GLOW_GRID("Glow Grid", Skill.MEMORY, "Tiles glow for a moment. Tap every one that glowed."),
    WORD_SCRAMBLE("Word Scramble", Skill.LOGIC, "Tap the letters in order to unscramble the word."),
    PIPE_FLOW("Pipe Flow", Skill.LOGIC, "Tap pipes to turn them. Connect the water to the drain."),
    NEON_DASH("Neon Dash", Skill.SPEED, "Swipe or tap left/right to switch lanes. Dodge barriers, grab orbs."),
    MATH_BLITZ("Math Blitz", Skill.MATH, "Pop every falling equation that equals the target. Build combos!"),
    SLIDING_TILE("Slide Puzzle", Skill.LOGIC, "Tap a tile in line with the gap to slide it. Put the numbers back in order."),
    RHYTHM_TAP("Rhythm Tap", Skill.SPEED, "Tap the moment each shrinking ring lands on the circle."),
    STACK_TOWER("Stack Tower", Skill.SPEED, "Tap to drop each block onto the tower. Overhang gets sliced off."),
    TWIN_SCENES("Twin Scenes", Skill.ATTENTION, "Two scenes, one difference. Tap the sticker that changed."),
    MISSING_SIGN("Missing Sign", Skill.MATH, "A sign is missing from the sum. Tap the one that makes it true."),
    COIN_COUNT("Coin Count", Skill.MATH, "Add up the coins and tap the right total."),
    CLOCK_READ("Clock Reader", Skill.LOGIC, "Read the clock face and tap the time it shows."),
    MATCH_BACK("Match Back", Skill.MEMORY, "Does this symbol match the one a few steps back? Tap Match or New."),
    TRAIL_LINK("Trail Link", Skill.ATTENTION, "Tap the labels in order. On harder levels numbers and letters take turns: 1, A, 2, B..."),
    ARROW_SWIPE("Arrow Swipe", Skill.SPEED, "Swipe the way the arrow points. Flipped arrows: swipe the opposite way."),
    BACKWARD_DIGITS("Backward Digits", Skill.MEMORY, "Memorize the digits, then type them back in reverse order."),
    REVERSE_RECALL("Reverse Recall", Skill.MEMORY, "Watch the tiles light up, then tap them back from last to first."),
    STOP_SIGNAL("Stop Signal", Skill.SPEED, "Tap each target fast, but hold back if it turns into a STOP sign."),
    RIGHT_OR_WRONG("Right or Wrong", Skill.MATH, "Is the sum right? Check it and answer fast."),
    NUMBER_HUNT("Number Hunt", Skill.ATTENTION, "Find the target number on the grid and tap it. A new board appears every time."),
    SYMBOL_KEY("Symbol Key", Skill.SPEED, "Use the key: tap the digit that goes with the symbol shown."),
    RUNNING_TOTAL("Running Total", Skill.MATH, "A number flashes, then steps like +3 or -2. Keep the total in your head and tap it."),
    LADDER_PATH("Ladder Path", Skill.LOGIC, "Follow the marked rail down. Every rung you meet moves you across. Tap where you land."),
    CROWD_COUNT("Crowd Count", Skill.ATTENTION, "Circles or squares: which are there more of? Go with your gut, there's no time to count."),
    COMPASS_TURN("Compass Turns", Skill.LOGIC, "Start facing the direction shown, make every turn, then tap where you face now."),
    TIME_JUMP("Time Jump", Skill.MATH, "Move the clock by the time shown and tap the time it lands on."),
    HIDE_SEEK("Hide and Seek", Skill.MEMORY, "Remember where each icon sits. When they hide, tap the square of the icon named."),
    ARROW_MAZE("Arrow Maze", Skill.LOGIC, "From the start square, hop along the arrows the number of times shown. Tap where you land."),
    NEWCOMER("Newcomer", Skill.MEMORY, "Remember the cards. Each round one new card joins them: tap the newcomer."),
    ;

    /**
     * How long one round of this game lasts. Speed and reflex games keep the quick 10 s round;
     * games that need a moment of thought (puzzles, memory, multi-step logic and maths) get 30 s.
     */
    val durationMs: Long
        get() = when (this) {
            LIGHTS_OUT, SLIDE_SHIFT, SLIDING_TILE, PIPE_FLOW, WORD_SCRAMBLE, BANK_SHOT,
            NUMBER_SERIES, WEIGH_IN, CLOCK_READ, LADDER_PATH, COMPASS_TURN, ARROW_MAZE,
            TIME_JUMP, COIN_COUNT, BUBBLE_SUM, RUNNING_TOTAL,
            NUMBER_MEMORY, BACKWARD_DIGITS, SEQUENCE_MEMORY, REVERSE_RECALL, CHIMP_ORDER,
            PAIR_UP, GLOW_GRID, HIDE_SEEK, NEWCOMER,
            -> LONG_CHALLENGE_DURATION_MS
            else -> CHALLENGE_DURATION_MS
        }

    /** Whole seconds in one round, for labels like "30s". */
    val durationSeconds: Int get() = (durationMs / 1000).toInt()

    /**
     * Share of a quick round that one second of this game is worth: 1.0 for 10 s games,
     * 1/3 for 30 s games. Games that score "as many as you can" multiply their totals by
     * this, so a score is always points per 10 s. That keeps 10 s and 30 s scores on the
     * same 0..1000 scale and keeps best scores saved before round lengths changed fair.
     */
    val paceFactor: Double get() = CHALLENGE_DURATION_MS.toDouble() / durationMs
}
