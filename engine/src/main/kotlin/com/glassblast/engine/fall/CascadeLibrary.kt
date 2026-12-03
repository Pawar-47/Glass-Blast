package com.glassblast.engine.fall

import com.glassblast.engine.game.Objective
import com.glassblast.engine.game.ObjectiveKind
import com.glassblast.engine.glass.GlassColor
import com.glassblast.engine.rng.mixSeed

/**
 * The gravity curve.
 *
 * The interval is a table, not a formula. A table is reviewable, exact, and trivially
 * testable for monotonicity; a `pow()` expression is none of those, and its rounding can
 * differ between platforms. Level 1 gives a whole second per row, and the curve tightens
 * smoothly until the last level, which gives the player under a fifth of a second.
 */
object CascadeSpeed {

    val intervalsMs: List<Long> = listOf(
        1000L, 920L, 845L, 775L, 710L, 650L, 595L, 545L, 500L, 455L,
        415L, 380L, 345L, 315L, 285L, 260L, 235L, 215L, 195L, 180L,
    )

    val maxLevel: Int get() = intervalsMs.size

    fun intervalMs(level: Int): Long =
        intervalsMs[(level - 1).coerceIn(0, intervalsMs.lastIndex)]

    /**
     * The speed the HUD shows, as the design's "Speed 1.4x" pill.
     *
     * The multiplier is the ratio of the slowest interval to the current one, so it is 1.0 at
     * the first level and rises as the level does. The value carries an explicit times sign
     * so a small "1.0x" can never be misread as "10x".
     */
    fun multiplier(level: Int): String {
        val base = intervalsMs.first().toFloat()
        val current = intervalMs(level).toFloat()
        val ratio = base / current
        val rounded = kotlin.math.round(ratio * 10f) / 10f
        return "×${rounded}"
    }

    fun label(level: Int): String = when {
        level <= 4 -> "Steady"
        level <= 8 -> "Quick"
        level <= 12 -> "Fast"
        level <= 16 -> "Rapid"
        else -> "Blinding"
    }
}

/**
 * One Falling Blocks level.
 *
 * A level is data: a starting speed, an obstacle layout, an optional void and an objective.
 * Adding level 13 never touches the engine — it is one more entry in
 * [CascadeLibrary.levels]. Difficulty is introduced in a fixed order — speed first, then
 * obstacles, then the void, then combinations — so the player always learns one mechanic
 * before meeting two at once.
 *
 * Obstacle panes are authored near the floor of the taller field on purpose. A pane creates
 * a well under any glass that rests on top of it, and a well two rows deep can never be
 * refilled; keeping every pane in the bottom rows bounds that cost to one row, which is the
 * recurring risk a falling game is allowed to have.
 */
data class CascadeLevel(
    val id: Int,
    val name: String,
    val blurb: String,
    val objective: Objective,
    val startLevel: Int = 1,
    val obstacles: List<BlockCell> = emptyList(),
    val blackHole: BlackHole? = null,
    val columns: Int = CascadeConfig.DEFAULT_COLUMNS,
    val rows: Int = CascadeConfig.DEFAULT_ROWS,
    /** Score thresholds for one, two and three stars. */
    val starThresholds: List<Int> = emptyList(),
) {
    fun toConfig(seed: Long = seedFor(id)): CascadeConfig = CascadeConfig(
        seed = seed,
        columns = columns,
        rows = rows,
        startLevel = startLevel,
        linesPerLevel = LINES_PER_LEVEL,
        objective = objective,
        obstacles = obstacles,
        blackHole = blackHole,
        levelId = id,
        title = name,
        subtitle = blurb,
    )

    fun starsFor(score: Int): Int = starThresholds.count { score >= it }

    /** The chapter this level belongs to, as the level introduction names it. */
    fun chapter(): String = when {
        id <= 2 -> "Chapter 1 · First Descent"
        id <= 5 -> "Chapter 2 · Obstacle Glass"
        id <= 9 -> "Chapter 3 · Void Singularity"
        else -> "Chapter 4 · Final Descent"
    }

    companion object {
        const val LINES_PER_LEVEL: Int = 10

        /** Levels are reproducible: the same level always deals the same pieces. */
        fun seedFor(levelId: Int): Long = mixSeed(LEVEL_SALT, levelId.toLong())

        private const val LEVEL_SALT = 0x43415343414445L
    }
}

/**
 * The launch set of Falling Blocks levels.
 *
 * The order is the teaching order, and it is the reason the mode is not simply "the same
 * field, faster": 1–2 are speed alone, 3 introduces obstacle panes, 4 introduces the black
 * hole, 5–8 make each of those harder on its own terms, and 9–12 combine them. No level
 * introduces two unfamiliar mechanics at once.
 */
object CascadeLibrary {

    private fun panes(column: Int, rows: IntProgression): List<BlockCell> =
        rows.map { BlockCell(column, it) }

    private fun paneRow(row: Int, columns: IntProgression): List<BlockCell> =
        columns.map { BlockCell(it, row) }

    val levels: List<CascadeLevel> = listOf(
        CascadeLevel(
            id = 1,
            name = "First Descent",
            blurb = "Blocks fall from above. Steer, turn, and clear lines.",
            objective = Objective(ObjectiveKind.CLEAR_LINES, 4),
            startLevel = 1,
            starThresholds = listOf(500, 1100, 1800),
        ),
        CascadeLevel(
            id = 2,
            name = "Falling Faster",
            blurb = "The same empty field, already falling faster.",
            objective = Objective(ObjectiveKind.CLEAR_LINES, 6),
            startLevel = 3,
            starThresholds = listOf(900, 1700, 2600),
        ),
        CascadeLevel(
            id = 3,
            name = "Pillars",
            blurb = "Two sealed pillars on the floor. Their rows break like glass.",
            objective = Objective(ObjectiveKind.CLEAR_LINES, 5),
            startLevel = 3,
            obstacles = panes(2, 9..11) + panes(5, 9..11),
            starThresholds = listOf(800, 1500, 2400),
        ),
        CascadeLevel(
            id = 4,
            name = "The Void",
            blurb = "A black hole sits at the centre. Build around it.",
            objective = Objective(ObjectiveKind.CLEAR_LINES, 4),
            startLevel = 4,
            blackHole = BlackHole(3, 5, 2, 2),
            starThresholds = listOf(900, 1600, 2500),
        ),
        CascadeLevel(
            id = 5,
            name = "Squeeze",
            blurb = "A sealed wall splits the floor in two.",
            objective = Objective(ObjectiveKind.CLEAR_LINES, 6),
            startLevel = 5,
            obstacles = panes(3, 9..11) + panes(4, 9..11),
            starThresholds = listOf(1200, 2000, 3000),
        ),
        CascadeLevel(
            id = 6,
            name = "Colour Rush",
            blurb = "Shatter twenty-four amber glass cells.",
            objective = Objective(ObjectiveKind.CLEAR_COLOR, 24, GlassColor.AMBER),
            startLevel = 5,
            obstacles = listOf(
                BlockCell(1, 10),
                BlockCell(6, 10),
                BlockCell(1, 11),
                BlockCell(6, 11),
            ),
            starThresholds = listOf(1500, 2400, 3400),
        ),
        CascadeLevel(
            id = 7,
            name = "Void Walls",
            blurb = "The void, and panes closing in from both sides.",
            objective = Objective(ObjectiveKind.CLEAR_LINES, 6),
            startLevel = 6,
            obstacles = panes(0, 10..11) + panes(7, 10..11),
            blackHole = BlackHole(3, 5, 2, 2),
            starThresholds = listOf(1600, 2500, 3600),
        ),
        CascadeLevel(
            id = 8,
            name = "Choke Point",
            blurb = "Two stepped pane rows on the floor. Thread the pieces through.",
            objective = Objective(ObjectiveKind.CLEAR_LINES, 7),
            startLevel = 7,
            obstacles = paneRow(10, 2..7) + paneRow(11, 0..5),
            starThresholds = listOf(1900, 2900, 4000),
        ),
        CascadeLevel(
            id = 9,
            name = "Speed Cut",
            blurb = "No obstacles. Nothing but the fall.",
            objective = Objective(ObjectiveKind.CLEAR_LINES, 8),
            startLevel = 9,
            starThresholds = listOf(2200, 3400, 4600),
        ),
        CascadeLevel(
            id = 10,
            name = "Hollow Core",
            blurb = "A three-by-three void. Nine clearable rows remain.",
            objective = Objective(ObjectiveKind.CLEAR_LINES, 8),
            startLevel = 9,
            obstacles = listOf(
                BlockCell(0, 10),
                BlockCell(7, 10),
                BlockCell(0, 11),
                BlockCell(7, 11),
            ),
            blackHole = BlackHole(3, 5, 3, 3),
            starThresholds = listOf(2400, 3600, 5000),
        ),
        CascadeLevel(
            id = 11,
            name = "Rush",
            blurb = "Fast from the first piece. Reach nine thousand points.",
            objective = Objective(ObjectiveKind.REACH_SCORE, 9000),
            startLevel = 12,
            obstacles = panes(1, 8..11) + panes(6, 8..11),
            starThresholds = listOf(9000, 12000, 16000),
        ),
        CascadeLevel(
            id = 12,
            name = "Final Descent",
            blurb = "A nine-wide field, a void, panes, and the fastest fall.",
            objective = Objective(ObjectiveKind.CLEAR_LINES, 12),
            startLevel = 14,
            columns = 9,
            obstacles = panes(1, 8..10) + panes(7, 8..10),
            blackHole = BlackHole(3, 5, 3, 3),
            starThresholds = listOf(4000, 6000, 8000),
        ),
    )

    val byId: Map<Int, CascadeLevel> = levels.associateBy { it.id }

    fun level(id: Int): CascadeLevel? = byId[id]

    val first: CascadeLevel get() = levels.first()

    val last: CascadeLevel get() = levels.last()

    /** Levels unlock in order; finishing level N unlocks N+1. */
    fun isUnlocked(levelId: Int, highestCompleted: Int): Boolean =
        levelId <= highestCompleted + 1

    /**
     * Structural checks, run by the tests: a level that is impossible to stand on is a bug
     * in its data, not a difficulty setting.
     *
     * The rules a level must obey, and why:
     *
     * - Nothing may sit in rows 0 and 1. A piece spawns there; an obstacle or a void in the
     *   spawn band would end the run on the first piece.
     * - A cell may not be painted twice, and the void may not overlap a pane.
     * - A row that crosses the void can never be completed, so at least three rows must be
     *   clearable, and every clearable row needs somewhere to put glass.
     * - Every falling shape must have somewhere to appear.
     * - The starting speed must be one the curve actually has.
     */
    fun validationProblems(): List<String> {
        val problems = ArrayList<String>()
        val seenIds = HashSet<Int>()
        var previousId = 0

        for (level in levels) {
            val label = "Level ${level.id}"
            if (level.id <= previousId) problems.add("$label: ids must ascend")
            previousId = level.id
            if (!seenIds.add(level.id)) problems.add("$label: duplicate id")
            if (level.name.isBlank()) problems.add("$label: name is empty")
            if (level.blurb.isBlank()) problems.add("$label: blurb is empty")
            if (level.columns < 4 || level.rows < 8) {
                problems.add("$label: a ${level.columns}×${level.rows} field is too small")
            }
            if (level.startLevel !in 1..CascadeSpeed.maxLevel) {
                problems.add("$label: starting level ${level.startLevel} is off the curve")
            }
            if (level.objective.target <= 0) {
                problems.add("$label: objective target must be positive")
            }
            if (level.objective.kind == ObjectiveKind.CLEAR_COLOR &&
                level.objective.color == null
            ) {
                problems.add("$label: a colour objective needs a colour")
            }
            if (level.starThresholds.isEmpty()) {
                problems.add("$label: no star thresholds")
            }
            if (level.starThresholds.zipWithNext().any { (low, high) -> high <= low }) {
                problems.add("$label: star thresholds must ascend")
            }

            val painted = HashMap<Pair<Int, Int>, BlockKind>()
            for (cell in level.obstacles) {
                if (cell.x !in 0 until level.columns || cell.y !in 0 until level.rows) {
                    problems.add("$label: pane (${cell.x},${cell.y}) is off-field")
                }
                if (cell.kind != BlockKind.OBSTACLE) {
                    problems.add("$label: a pane must have ${BlockKind.OBSTACLE} kind")
                }
                val key = cell.x to cell.y
                if (painted.put(key, cell.kind) != null) {
                    problems.add("$label: cell (${cell.x},${cell.y}) painted twice")
                }
            }

            val hole = level.blackHole
            if (hole != null) {
                if (hole.x + hole.width > level.columns || hole.y + hole.height > level.rows) {
                    problems.add("$label: the void runs off the field")
                }
                for (cell in hole.cells()) {
                    val key = cell.x to cell.y
                    if (painted.put(key, BlockKind.BLACK_HOLE) != null) {
                        problems.add("$label: the void overlaps a pane at (${cell.x},${cell.y})")
                    }
                }
            }

            val clearableRows = level.rows - (hole?.height ?: 0)
            if (clearableRows < MIN_CLEARABLE_ROWS) {
                problems.add("$label: only $clearableRows rows can ever clear")
            }

            val field = level.toConfig().field()
            for (y in 0 until SPAWN_ROWS) {
                for (x in 0 until level.columns) {
                    if (!field.isVacant(x, y)) {
                        problems.add("$label: the spawn band is blocked at ($x,$y)")
                    }
                }
            }

            val holeRows = hole?.rows()?.toSet() ?: emptySet()
            for (y in 0 until level.rows) {
                if (y in holeRows) continue
                var open = 0
                for (x in 0 until level.columns) {
                    if (field.blockAt(x, y) == BlockKind.FREE) open++
                }
                if (open < MIN_OPEN_CELLS_PER_ROW) {
                    problems.add("$label: row $y has only $open open cells")
                }
            }

            // Every falling shape must have somewhere to appear, or a run could end the
            // first time that shape is dealt — with the field still half empty.
            for (shape in CascadeShapes.all) {
                val form = shape.state(0)
                var somewhere = false
                var x = 0
                val highest = level.columns - form.width
                while (x <= highest && !somewhere) {
                    somewhere = form.offsets.all { field.isVacant(x + it.dx, it.dy) }
                    x++
                }
                if (!somewhere) {
                    problems.add("$label: shape ${shape.id} has nowhere to appear")
                }
            }

            if (level.objective.kind == ObjectiveKind.CLEAR_LINES &&
                level.objective.target > clearableRows * MAX_LINE_CLEARS_PER_ROW
            ) {
                problems.add("$label: the line target is not reachable on this field")
            }
        }

        return problems
    }

    /** A piece spawns in these rows; nothing may be sealed or void there. */
    private const val SPAWN_ROWS = 2

    private const val MIN_CLEARABLE_ROWS = 3

    private const val MIN_OPEN_CELLS_PER_ROW = 2

    /**
     * How many times one row may plausibly be cleared inside a single level's line target.
     * A loose bound: it only rejects a target that cannot be met even with the field
     * recycling from empty, which is a data error rather than a hard objective.
     */
    private const val MAX_LINE_CLEARS_PER_ROW = 4
}
