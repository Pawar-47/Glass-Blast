package com.glassblast.engine.fall

import com.glassblast.engine.core.Board
import com.glassblast.engine.game.Objective
import com.glassblast.engine.game.ObjectiveProgress

/**
 * The void at the centre of a field.
 *
 * Authored as a rectangle of cells, not as a radius, because the *rules* are cell-based: a
 * piece may not enter any of these cells, and a row that crosses the void can never be
 * completed. The renderer turns the same rectangle into a dark core with a swirling rim, so
 * what the player sees and what the rules forbid are the same region.
 */
data class BlackHole(
    val x: Int,
    val y: Int,
    val width: Int = 2,
    val height: Int = 2,
) {
    init {
        require(width >= 1 && height >= 1) { "A black hole needs at least one cell" }
        require(x >= 0 && y >= 0) { "A black hole must start on the board" }
    }

    fun cells(): List<BlockCell> = (y until y + height).flatMap { row ->
        (x until x + width).map { column -> BlockCell(column, row, BlockKind.BLACK_HOLE) }
    }

    /** Centre in cells, for rendering. */
    val centreX: Float get() = x + width / 2f

    val centreY: Float get() = y + height / 2f

    /** The rows this void crosses — the rows that can never be completed. */
    fun rows(): List<Int> = (y until y + height).toList()

    fun overlaps(other: BlockCell): Boolean =
        other.x in x until x + width && other.y in y until y + height
}

/**
 * Everything that distinguishes one falling game from another.
 *
 * A configuration is data: seed, starting gravity, the obstacle layout, the void and the
 * objective. That is why a level, a faster variant and a test fixture are all "the same
 * thing" to the engine, and why adding a level never touches the rules.
 */
data class CascadeConfig(
    val seed: Long,
    val columns: Int = DEFAULT_COLUMNS,
    val rows: Int = DEFAULT_ROWS,
    val startLevel: Int = 1,
    val linesPerLevel: Int = 10,
    val objective: Objective? = null,
    val obstacles: List<BlockCell> = emptyList(),
    val blackHole: BlackHole? = null,
    val levelId: Int? = null,
    val title: String = "",
    val subtitle: String = "",
) {
    init {
        require(columns in Board.MIN_SIZE..Board.MAX_SIZE) {
            "Field width $columns is outside the supported range"
        }
        require(rows in Board.MIN_SIZE..Board.MAX_SIZE) {
            "Field height $rows is outside the supported range"
        }
        require(startLevel >= 1) { "The starting level must be at least 1" }
        require(linesPerLevel >= 1) { "Lines per level must be at least 1" }
    }

    /** The field this configuration starts from. */
    fun field(): FallField {
        val blocks = ArrayList<BlockCell>(obstacles.size + 16)
        blocks.addAll(obstacles)
        blackHole?.let { blocks.addAll(it.cells()) }
        return FallField.empty(columns, rows).withBlocks(blocks)
    }

    companion object {
        /**
         * The falling field is 10 columns of 12 rows.
         *
         * The width is chosen for the phone it is played on, not for symmetry: a 10×12 grid
         * has almost exactly the aspect of the space a portrait screen leaves under the HUD
         * and above the controls, so the board fills that space instead of leaving a fifth
         * of its width empty. An 8-wide field is the same shape as the design's markup, but
         * it cannot fill a phone.
         */
        const val DEFAULT_COLUMNS: Int = 10

        const val DEFAULT_ROWS: Int = 12
    }
}

enum class FallStatus {
    PLAYING,
    PAUSED,
    WON,
    LOST,
}

/**
 * The complete logical position of a falling game.
 *
 * Immutable, like [com.glassblast.engine.game.GameState], but with the extra state the mode
 * needs: the piece in flight, the queue and its bag, the gravity accumulator and the level.
 * The accumulator is *in* the state rather than in a stopwatch, which is what makes a
 * restored game resume with the same speed and a test step gravity without any clock.
 */
data class CascadeState(
    val config: CascadeConfig,
    val field: FallField,
    val active: ActivePiece?,
    val queue: List<CascadePiece>,
    val bag: List<Int>,
    val score: Int = 0,
    val linesCleared: Int = 0,
    val level: Int = config.startLevel,
    val combo: Int = 0,
    val bestCombo: Int = 0,
    val locks: Int = 0,
    val dropAccumMs: Long = 0,
    val status: FallStatus = FallStatus.PLAYING,
    val rngState: Long = config.seed,
    val colorClears: Map<com.glassblast.engine.glass.GlassColor, Int> = emptyMap(),
    /** Glass cells that have shattered this run, for the results sheet and statistics. */
    val shatteredCells: Int = 0,
) {
    val isPlaying: Boolean get() = status == FallStatus.PLAYING

    /** Gravity interval at the current level, in milliseconds. */
    val intervalMs: Long get() = CascadeSpeed.intervalMs(level)

    /** How far the active piece has fallen towards its next cell, for smooth drawing. */
    val dropProgress: Float
        get() {
            val interval = intervalMs
            if (interval <= 0L) return 1f
            return (dropAccumMs.toFloat() / interval).coerceIn(0f, 1f)
        }

    /** The next shapes the player can see. */
    val upcoming: List<CascadePiece> get() = queue.take(PREVIEW)

    val objectiveProgress: ObjectiveProgress?
        get() {
            val objective = config.objective ?: return null
            val current = objective.progress(score, linesCleared, colorClears, locks)
            return ObjectiveProgress(
                title = objective.title(),
                detail = objective.describe(score, linesCleared, colorClears, locks),
                current = current,
                target = objective.target,
                isMet = current >= objective.target,
            )
        }

    fun withStatus(newStatus: FallStatus): CascadeState = copy(status = newStatus)

    companion object {
        const val PREVIEW: Int = 3
    }
}
