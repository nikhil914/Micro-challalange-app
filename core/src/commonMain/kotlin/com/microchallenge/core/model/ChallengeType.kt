package com.microchallenge.core.model

/** Cognitive skill a challenge mainly exercises. Used for stats grouping only (no medical claims). */
enum class Skill { MEMORY, SPEED, ATTENTION, LOGIC, MATH }

/**
 * Every micro-challenge in the app. Add a new type here, then register its
 * generator in [com.microchallenge.core.challenges.ChallengeRegistry].
 *
 * New games go inside their batch's region below and declare their round length, e.g.
 * `ORBIT_HOP("Orbit Hop", Skill.SPEED, "Tap to leap...", Timing.LONG),`.
 */
enum class ChallengeType(
    val title: String,
    val skill: Skill,
    val instructions: String,
    /** Round length tier. New games pass it here; null falls back to the list in [timing]. */
    private val tier: Timing? = null,
) {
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

    // region batch 01 (new games of batch 01 go between these two lines)
    GRID_FILL("Grid Fill", Skill.LOGIC, "Fill the grid so every row, column and box holds each number once.", Timing.UNTIMED),
    ZERO_ONE("Zero One", Skill.LOGIC, "Fill with suns and moons. No three alike in a line, and every row and column is half and half.", Timing.UNTIMED),
    CODE_CRACK("Code Crack", Skill.LOGIC, "Guess the hidden code. Gold pegs: right symbol, right spot. Silver pegs: right symbol, wrong spot.", Timing.UNTIMED),
    JUG_POUR("Jug Pour", Skill.MATH, "Fill, empty and pour between jugs until one holds exactly the target amount.", Timing.UNTIMED),
    KNIGHT_SWAP("Knight Swap", Skill.LOGIC, "Swap the light and dark knights. Knights move in an L: two squares one way, one square across.", Timing.UNTIMED),
    PAINT_SPILL("Paint Spill", Skill.LOGIC, "Pick a colour to flood the board from the top-left corner. Fill it all in as few spills as you can.", Timing.UNTIMED),
    NUMBER_SNAKE("Number Snake", Skill.LOGIC, "Fill the gaps so the numbers run 1, 2, 3... as one path of side-by-side squares.", Timing.UNTIMED),
    SKYLINE("Skyline", Skill.LOGIC, "Place towers so every row and column has each height once. Edge clues count the towers you can see from there.", Timing.UNTIMED),
    BOX_SPLIT("Box Split", Skill.LOGIC, "Split the grid into rectangles. Each one holds exactly one number, equal to its number of squares.", Timing.UNTIMED),
    CROWN_ROWS("Crown Rows", Skill.LOGIC, "Place one crown in every row, column and colour zone. Crowns can't touch, not even at the corners.", Timing.UNTIMED),
    // endregion batch 01

    // region batch 02 (new games of batch 02 go between these two lines)
    TWIN_FLASH("Twin Flash", Skill.SPEED, "Same or different? Turned shapes count as different.", Timing.QUICK),
    SWIPE_SORT("Swipe Sort", Skill.SPEED, "Sort each card by the rule on top. Watch out: the rule changes.", Timing.QUICK),
    TARGET_SEEK("Target Seek", Skill.ATTENTION, "Find the one tile that matches the target in shape and fill.", Timing.QUICK),
    EDGE_WATCH("Edge Watch", Skill.ATTENTION, "A letter and a dot flash at once. Name the letter and where the dot was.", Timing.QUICK),
    SHADOW_MATCH("Shadow Match", Skill.ATTENTION, "Pick the shadow that matches the shape exactly.", Timing.QUICK),
    BIG_OR_BOLD("Big or Bold", Skill.ATTENTION, "Tap the number worth more, not the one printed bigger.", Timing.QUICK),
    TRUE_LENGTH("True Length", Skill.LOGIC, "Which line is longer? Don't let the arrow ends fool you.", Timing.QUICK),
    MIDPOINT("Midpoint", Skill.SPEED, "Tap the mark that sits exactly halfway along the line.", Timing.QUICK),
    ANGLE_EYE("Angle Eye", Skill.LOGIC, "Pick the wider angle, or the one closer to a right angle when asked.", Timing.QUICK),
    BIGGER_SLICE("Bigger Slice", Skill.MATH, "Which shaded share is bigger?", Timing.QUICK),
    // endregion batch 02

    // region batch 03 (new games of batch 03 go between these two lines)
    CUBE_FOLD("Cube Fold", Skill.LOGIC, "Fold the flat net into a cube in your head. Which colour ends up opposite the marked face?", Timing.THINK),
    PAPER_PUNCH("Paper Punch", Skill.LOGIC, "The paper is folded, then punched once. Pick where the holes are when it opens.", Timing.THINK),
    GEAR_TURN("Gear Turn", Skill.LOGIC, "The first wheel turns clockwise. Which way does the last one turn? Crossed belts flip it, straight belts don't.", Timing.THINK),
    SEESAW("Seesaw", Skill.MATH, "Weight times distance must match on both sides. Pick the weight that balances the seesaw.", Timing.THINK),
    MATRIX_GAP("Matrix Gap", Skill.LOGIC, "Each row and column follows a pattern. Pick the piece that fills the gap.", Timing.THINK),
    SHELL_SWAP("Shell Swap", Skill.ATTENTION, "Watch the gem's cup as the cups swap. Tap where it ends up.", Timing.THINK),
    DAY_FINDER("Day Finder", Skill.MATH, "Work out the day of the week from a date you know.", Timing.THINK),
    PATH_RECALL("Path Recall", Skill.MEMORY, "Watch the path draw itself, then tap it again from start to end.", Timing.THINK),
    LINK_UP("Link Up", Skill.MEMORY, "Learn which colour goes with each icon, then recall them.", Timing.THINK),
    WHICH_FIRST("Which First", Skill.MEMORY, "Icons show one by one. Then tap the one of the two you saw first.", Timing.THINK),
    KEEP_TRACK("Keep Track", Skill.MEMORY, "Shapes flash one at a time. Keep count, then say how many of one shape you saw.", Timing.THINK),
    VENN_SORT("Venn Sort", Skill.LOGIC, "Which circles does the number belong in? Pick its region.", Timing.THINK),
    // endregion batch 03

    // region batch 04 (new games of batch 04 go between these two lines)
    NUMBER_FORGE("Number Forge", Skill.MATH, "Combine all four numbers with + − × ÷ to hit the target. Each solve deals a new hand.", Timing.LONG),
    EXACT_CHANGE("Exact Change", Skill.MATH, "Give the change with as few coins as possible.", Timing.LONG),
    VALUE_LINE("Value Line", Skill.MATH, "Tap the fractions, decimals and percents from smallest to largest.", Timing.LONG),
    SHORT_ROUTE("Short Route", Skill.LOGIC, "Visit every stop from the start. Tap them in the order of the shortest trip.", Timing.LONG),
    DOUBLE_BACK("Double Back", Skill.MEMORY, "Does the square, the letter, or both match the one shown steps back?", Timing.LONG),
    ROOM_RECALL("Room Recall", Skill.MEMORY, "Remember which room each object is in, then answer.", Timing.LONG),
    ORDER_UP("Order Up", Skill.MEMORY, "Remember each customer's order, then serve it from memory.", Timing.LONG),
    REBUILD("Rebuild", Skill.MEMORY, "A pattern shows briefly. Paint it back exactly.", Timing.LONG),
    BALLOON_BANK("Balloon Bank", Skill.LOGIC, "Each pump adds points, but the balloon may pop. Bank in time. Wilder colours pop sooner.", Timing.LONG),
    PEG_PLAN("Peg Plan", Skill.LOGIC, "Move the balls between pegs to match the goal in the fewest moves.", Timing.EXTENDED),
    TRUTH_TELLERS("Truth Tellers", Skill.LOGIC, "Honest islanders always tell the truth; liars never do. Mark who is honest.", Timing.EXTENDED),
    WHO_HAS_WHAT("Who Has What", Skill.LOGIC, "Use the clues to give each friend a pet and a colour.", Timing.EXTENDED),
    LOGIC_GATES("Logic Gates", Skill.LOGIC, "Flip the switches so the signal passes the gates and lights the bulb.", Timing.EXTENDED),
    // endregion batch 04

    // region batch 05 (new games of batch 05 go between these two lines)
    PIXEL_CLUES("Pixel Clues", Skill.LOGIC, "Number clues on each row and column give the runs of filled squares. Fill them in to reveal the picture.", Timing.UNTIMED),
    ISLAND_BRIDGES("Island Bridges", Skill.LOGIC, "Link islands with 1 or 2 straight bridges so each has as many as its number. Bridges never cross, and all islands join up.", Timing.UNTIMED),
    BEAM_BOUNCE("Beam Bounce", Skill.LOGIC, "Tap mirrors to turn them. Steer the light beam through every target.", Timing.UNTIMED),
    SUM_CAGES("Sum Cages", Skill.MATH, "Each row and column holds 1 to N once, and the numbers in each cage add up to its sum.", Timing.UNTIMED),
    GRIDLOCK_EXIT("Gridlock Exit", Skill.LOGIC, "Slide the blocks along their lanes to clear a path. Get the gold block out of the gap on the right.", Timing.UNTIMED),
    // endregion batch 05

    // region batch 06 (new games of batch 06 go between these two lines)
    LAMP_LIGHT("Lamp Light", Skill.LOGIC, "Place lamps that light their row and column up to a wall. Light every square, keep lamps out of each other's light, and match the wall numbers.", Timing.UNTIMED),
    CAMP_SITE("Camp Site", Skill.LOGIC, "Pitch one tent beside each tree. Tents never touch, even at corners, and each row and column holds the number of tents shown.", Timing.UNTIMED),
    FENCE_LOOP("Fence Loop", Skill.LOGIC, "Mark the squares inside one fenced field. Each number counts the fence sides around its square.", Timing.UNTIMED),
    KNIGHT_TRAIL("Knight Trail", Skill.LOGIC, "Hop like a chess knight and land on every open square exactly once.", Timing.UNTIMED),
    PEG_HOP("Peg Hop", Skill.LOGIC, "Jump pegs over each other into empty holes. Each jumped peg comes off. Leave only one.", Timing.UNTIMED),
    SHAPE_FIT("Shape Fit", Skill.LOGIC, "Turn and place every piece so they fill the frame exactly.", Timing.UNTIMED),
    SEA_AND_ISLES("Sea and Isles", Skill.LOGIC, "Shade the sea. Each island holds one number equal to its size, all sea joins up, and no 2x2 block is all sea.", Timing.UNTIMED),
    SHADE_OUT("Shade Out", Skill.LOGIC, "Shade squares so no number repeats in a row or column. Shaded squares never touch, and the rest stay joined.", Timing.UNTIMED),
    ICE_SLIDE("Ice Slide", Skill.LOGIC, "The puck slides until something stops it. Bring it to rest on the goal.", Timing.UNTIMED),
    FAIR_SPLIT("Fair Split", Skill.MATH, "Paint every square for a team. Each team joins up and all teams add up to the same total.", Timing.UNTIMED),
    // endregion batch 06

    // region batch 07 (new games of batch 07 go between these two lines)
    TRAIN_SWITCH("Train Switch", Skill.ATTENTION, "Coloured trains roll down the line. Flip the switches so each one reaches the station of its colour.", Timing.EXTENDED),
    SKY_CONTROL("Sky Control", Skill.ATTENTION, "Planes fly in to two runways. Tap to hold a plane or clear it, so no two land on one runway too close together.", Timing.EXTENDED),
    DOMINO_CHAIN("Domino Chain", Skill.LOGIC, "Lay every domino in one line so touching ends always match.", Timing.EXTENDED),
    BUSY_DAY("Busy Day", Skill.LOGIC, "Fit each plan into a time slot so every rule for the day holds.", Timing.EXTENDED),
    CITY_MAP("City Map", Skill.MEMORY, "Study the town map. Then follow the turns from memory and pick where you end up.", Timing.EXTENDED),
    CIPHER_SHIFT("Cipher Shift", Skill.LOGIC, "One word and its code show the key. Use it to decode the next word.", Timing.EXTENDED),
    PRICE_MEMORY("Price Memory", Skill.MATH, "Remember the shop's prices. Then add up each basket from memory.", Timing.LONG),
    RECIPE_SCALE("Recipe Scale", Skill.MATH, "Scale the recipe for a different number of people and pick the right amount.", Timing.LONG),
    SUM_PYRAMID("Sum Pyramid", Skill.MATH, "Each block is the sum of the two below it. Find the missing block.", Timing.LONG),
    SUSPECT_LINEUP("Suspect Lineup", Skill.MEMORY, "Remember the witness's description, then pick the matching face from the lineup.", Timing.LONG),
    // endregion batch 07

    // region batch 08 (new games of batch 08 go between these two lines)
    ORBIT_HOP("Orbit Hop", Skill.SPEED, "Tap to leap from one spinning planet to the next. Time the jump so you land, not drift into space.", Timing.LONG),
    COMET_WEAVE("Comet Weave", Skill.SPEED, "Hold to bend your comet toward the nearest gravity well. Grab stardust and keep off the wells.", Timing.LONG),
    PENDULUM_DROP("Pendulum Drop", Skill.SPEED, "Cargo swings from a crane. Let go to land it on the boats sailing past.", Timing.LONG),
    KEEP_UP("Keep Up", Skill.ATTENTION, "Tap the balls to bounce them back up. More balls join as you go.", Timing.LONG),
    RIPPLE_POND("Ripple Pond", Skill.LOGIC, "Tap the water to send ripples that push drifting leaves onto the lily pads.", Timing.LONG),
    MAGNET_RUN("Magnet Run", Skill.SPEED, "Flip the magnet between pull and push to steer the steel ball through each gap.", Timing.LONG),
    THERMAL_GLIDE("Thermal Glide", Skill.SPEED, "Hold to rise on warm air, let go to dive. Collect feathers and dodge the storm clouds.", Timing.LONG),
    SPIN_LOCK("Spin Lock", Skill.SPEED, "The lock's rings spin. Tap as each notch passes the pin to open it.", Timing.LONG),
    SPARK_CHAIN("Spark Chain", Skill.LOGIC, "One spark per field. Pick the place and moment that sets off the longest chain of orbs.", Timing.LONG),
    ROPE_SWING("Rope Swing", Skill.SPEED, "Tap to grab the nearest anchor and swing. Tap again to let go and fly to the next.", Timing.EXTENDED),
    // endregion batch 08

    // region batch 09 (new games of batch 09 go between these two lines)
    INK_FLOW("Ink Flow", Skill.LOGIC, "Draw lines so falling drops roll into the cup. Lines fade, so draw fast.", Timing.EXTENDED),
    MARBLE_TRACK("Marble Track", Skill.LOGIC, "The marble keeps rolling. Tap track pieces ahead to turn them and steer it to the gems.", Timing.EXTENDED),
    LANTERN_DRIFT("Lantern Drift", Skill.ATTENTION, "Swipe to blow wind and steer rising lanterns past the branches into the sky.", Timing.LONG),
    FISH_SCHOOL("Fish School", Skill.ATTENTION, "Drag to lead your school of fish to food. Keep them away from the shark.", Timing.EXTENDED),
    SHAPE_SHIFTER("Shape Shifter", Skill.SPEED, "Shapes fly toward your catcher. Switch it to the same shape before each one lands.", Timing.LONG),
    LIGHTHOUSE("Lighthouse", Skill.ATTENTION, "The beam sweeps the dark sea. Tap each ship it lights before it sails away.", Timing.LONG),
    FIREFLY_JAR("Firefly Jar", Skill.ATTENTION, "Drag your light to gather fireflies and lead them into the jar. Avoid the bats.", Timing.LONG),
    FLIP_RUNNER("Flip Runner", Skill.SPEED, "Tap to flip gravity. Run on the floor or the ceiling to dodge gaps and spikes.", Timing.LONG),
    SNOWBALL("Snowball", Skill.LOGIC, "Drag to steer downhill. Your snowball grows and speeds up, but big ones turn slowly.", Timing.LONG),
    HOOP_TOSS("Hoop Toss", Skill.SPEED, "Flick the ball up in an arc and drop it through the moving hoops.", Timing.LONG),
    // endregion batch 09

    // region batch 10 (new games of batch 10 go between these two lines)
    BALANCE_BEAM("Balance Beam", Skill.LOGIC, "Tap where to drop each weight on the beam. Keep it from tipping until the weights float away.", Timing.EXTENDED),
    PLANET_SLING("Planet Sling", Skill.LOGIC, "Tap to aim the probe. Planets' gravity bends its path: sling it into the target ring.", Timing.EXTENDED),
    BUBBLE_RISE("Bubble Rise", Skill.SPEED, "Tap beside the rising bubble to puff it the other way, through the gaps between the spikes.", Timing.LONG),
    KITE_FLYER("Kite Flyer", Skill.ATTENTION, "Hold to pull the line and climb, let go to ease off. Stay high without snapping the line in a gust.", Timing.LONG),
    PARTICLE_SORT("Particle Sort", Skill.ATTENTION, "Coloured sand pours down. Tap left or right to move the chute so each colour lands in its own jar.", Timing.LONG),
    ECLIPSE("Eclipse", Skill.LOGIC, "Moons orbit the sun at different speeds. Tap the moment all three line up.", Timing.LONG),
    WAVE_RIDER("Wave Rider", Skill.SPEED, "Hold to dip down the waves for speed, let go over the crests to fly. Land along the slope.", Timing.LONG),
    ECHO_BAT("Echo Bat", Skill.MEMORY, "Drag to fly the bat. The cave walls show only after each sonar pulse, so fly from memory.", Timing.EXTENDED),
    SOFT_LANDING("Soft Landing", Skill.LOGIC, "Hold to fire the engine and steer toward your finger. Touch down gently on the moving pad.", Timing.LONG),
    COLOR_MIX_SHOT("Color Mix Shot", Skill.LOGIC, "Load two paint colours, then tap to fire. They mix in flight: hit a target of the same colour.", Timing.LONG),
    // endregion batch 10

    ;

    /** How long a round runs. See [Timing]. New games declare it in their constructor call. */
    val timing: Timing
        get() = tier ?: when (this) {
            LIGHTS_OUT, SLIDE_SHIFT, SLIDING_TILE, PIPE_FLOW, WORD_SCRAMBLE, BANK_SHOT,
            NUMBER_SERIES, WEIGH_IN, CLOCK_READ, LADDER_PATH, COMPASS_TURN, ARROW_MAZE,
            TIME_JUMP, COIN_COUNT, BUBBLE_SUM, RUNNING_TOTAL,
            NUMBER_MEMORY, BACKWARD_DIGITS, SEQUENCE_MEMORY, REVERSE_RECALL, CHIMP_ORDER,
            PAIR_UP, GLOW_GRID, HIDE_SEEK, NEWCOMER,
            -> Timing.THINK
            else -> Timing.QUICK
        }

    /** True for puzzles with no countdown: the round ends when solved or given up. */
    val isUntimed: Boolean get() = timing == Timing.UNTIMED

    /**
     * How long one round of this game lasts: 10 s for speed and reflex games, 30 s for games
     * that need a moment of thought, 60 s or 90 s for long games. Untimed puzzles get a
     * generous safety cap ([UNTIMED_CAP_MS]) so a forgotten round still ends.
     */
    val durationMs: Long get() = timing.durationMs

    /** Whole seconds in one round, for labels like "30s". */
    val durationSeconds: Int get() = (durationMs / 1000).toInt()

    /** Short badge text: "10s", "30s", "60s", "90s", or "No limit" for untimed puzzles. */
    val timeLabel: String get() = if (isUntimed) "No limit" else "${durationSeconds}s"

    /**
     * Share of a quick round that one second of this game is worth: 1.0 for 10 s games,
     * 1/3 for 30 s games. Games that score "as many as you can" multiply their totals by
     * this, so a score is always points per 10 s. That keeps 10 s and 30 s scores on the
     * same 0..1000 scale and keeps best scores saved before round lengths changed fair.
     */
    val paceFactor: Double get() = if (isUntimed) 1.0 else CHALLENGE_DURATION_MS.toDouble() / durationMs

    companion object {
        /** Games with a countdown, in declaration order. Quick Play and the daily pick draw from these. */
        val timed: List<ChallengeType> get() = entries.filterNot { it.isUntimed }

        /** Puzzles with no time limit. */
        val untimed: List<ChallengeType> get() = entries.filter { it.isUntimed }
    }
}

/**
 * Round length tiers. Games in a tier share a timer length; [UNTIMED] puzzles show a
 * count-up clock and end when solved or given up.
 */
enum class Timing(val durationMs: Long, val label: String) {
    QUICK(CHALLENGE_DURATION_MS, "Quick"),
    THINK(LONG_CHALLENGE_DURATION_MS, "Thinking"),
    LONG(MINUTE_CHALLENGE_DURATION_MS, "Long"),
    EXTENDED(EXTENDED_CHALLENGE_DURATION_MS, "Long"),
    UNTIMED(UNTIMED_CAP_MS, "No time limit"),
}
