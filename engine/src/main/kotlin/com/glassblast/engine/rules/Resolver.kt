package com.glassblast.engine.rules

import com.glassblast.engine.core.Board
import com.glassblast.engine.core.Cell
import com.glassblast.engine.core.Coord
import com.glassblast.engine.glass.GlassColor
import com.glassblast.engine.glass.GlassMaterial

/** What a step of a resolution represents. The UI animates and scores by this. */
enum class ResolveKind {
    /** One or more full rows/columns were identified. */
    LINE,

    /** A prism block was destroyed and pulled its colour with it. */
    PRISM,

    /** An explosive block was destroyed and took its 3×3 neighbourhood. */
    EXPLOSIVE,

    /** Reinforced glass survived a clear and its frame stripped. */
    REINFORCED_HELD,

    /** Frosted glass thawed because a piece was placed beside it. */
    THAWED,

    /** Neighbouring glass cracked from a resonance quake. */
    RESONANCE_CRACK,

    /** Cells left the board. */
    SHATTER,
}

/** One ordered step in a resolution, for animation, audio and telemetry. */
data class ResolveStep(
    val kind: ResolveKind,
    val cells: List<Coord>,
    val wave: Int,
    val color: GlassColor? = null,
)

/** A cell that left the board, captured with the exact glass it was. */
data class ShatteredCell(val coord: Coord, val cell: Cell)

/**
 * Everything that happened when a placement was resolved.
 *
 * The result is fully described by data: the board afterwards, the ordered steps, and the
 * tallies scoring needs. Nothing here depends on the Android framework, so the same object
 * drives the Compose animation and the unit tests.
 */
data class Resolution(
    val board: Board,
    val steps: List<ResolveStep>,
    val shattered: List<ShatteredCell>,
    val rowsCleared: List<Int>,
    val columnsCleared: List<Int>,
    val waves: Int,
    val prismActivations: Int,
    val explosiveActivations: Int,
    val reinforcedHolds: Int,
    val resonanceBreaks: Int,
) {
    val totalLines: Int get() = rowsCleared.size + columnsCleared.size

    val shatteredCount: Int get() = shattered.size

    val didClear: Boolean get() = shattered.isNotEmpty() || totalLines > 0

    companion object {
        val None: Resolution = Resolution(
            board = Board.empty(),
            steps = emptyList(),
            shattered = emptyList(),
            rowsCleared = emptyList(),
            columnsCleared = emptyList(),
            waves = 0,
            prismActivations = 0,
            explosiveActivations = 0,
            reinforcedHolds = 0,
            resonanceBreaks = 0,
        )
    }
}

/**
 * Tunables for the destructive mechanics. Every value is data, so difficulty can be
 * adjusted without touching the algorithm, and tests can pin a rule explicitly.
 */
data class ResolveRules(
    /** Hard stop for chain reactions. Guarantees termination. */
    val maxWaves: Int = 12,

    /** Shattered cells in one wave needed before neighbouring glass cracks. */
    val resonanceCellThreshold: Int = 4,

    /** Orthogonal neighbours only — diagonal contact reads as ambiguous on a touch board. */
    val resonanceIncludesDiagonals: Boolean = false,

    /** Prism glass shatters every block of its own colour on the board. */
    val prismMatchesWholeBoard: Boolean = true,

    /** Chebyshev radius of the explosive blast (1 = the 3×3 block). */
    val explosiveRadius: Int = 1,

    /** Explosive glass is not stopped by reinforced frames — it strips them instead. */
    val explosiveStripsReinforced: Boolean = true,
)

/**
 * The clearing engine.
 *
 * Order is fixed and documented so the outcome never depends on iteration luck:
 *
 * 1. Lines completed by the placement are identified before the board is touched.
 * 2. Reinforced cells inside those lines hold this wave: they lose their frame.
 * 3. Remaining cells are expanded to a fixpoint: prism pulls its colour, explosive pulls
 *    its 3×3 neighbourhood, and anything those pull can trigger further specials.
 * 4. Expanded cells shatter.
 * 5. If the wave shattered enough glass, surviving neighbours crack; a cell that reaches
 *    [Cell.MAX_CRACK_LEVEL] shatters in the next wave, which can quake again. Waves are
 *    capped by [ResolveRules.maxWaves], which is what makes infinite chains impossible.
 */
object Resolver {

    private val orthogonal: List<Coord> = listOf(
        Coord(0, -1),
        Coord(-1, 0),
        Coord(1, 0),
        Coord(0, 1),
    )

    private val diagonal: List<Coord> = listOf(
        Coord(-1, -1),
        Coord(1, -1),
        Coord(-1, 1),
        Coord(1, 1),
    )

    fun resolve(afterPlacement: Board, rules: ResolveRules = ResolveRules()): Resolution {
        var board = afterPlacement
        val steps = ArrayList<ResolveStep>()
        val shattered = ArrayList<ShatteredCell>()
        val rowsCleared = ArrayList<Int>()
        val colsCleared = ArrayList<Int>()

        val fullRows = board.fullRows()
        val fullCols = board.fullColumns()
        if (fullRows.isEmpty() && fullCols.isEmpty()) {
            return Resolution(
                board = board,
                steps = emptyList(),
                shattered = emptyList(),
                rowsCleared = emptyList(),
                columnsCleared = emptyList(),
                waves = 0,
                prismActivations = 0,
                explosiveActivations = 0,
                reinforcedHolds = 0,
                resonanceBreaks = 0,
            )
        }

        rowsCleared.addAll(fullRows)
        colsCleared.addAll(fullCols)

        var pending: LinkedHashSet<Coord> = LinkedHashSet()
        for (y in fullRows) pending.addAll(board.rowCoords(y))
        for (x in fullCols) pending.addAll(board.columnCoords(x))
        steps.add(ResolveStep(ResolveKind.LINE, pending.toList(), wave = 0))

        val strippedOnce = HashSet<Int>()
        val triggeredSpecials = HashSet<Int>()
        var wave = 0
        var prismCount = 0
        var explosiveCount = 0
        var reinforcedHolds = 0
        var resonanceBreaks = 0

        while (pending.isNotEmpty() && wave < rules.maxWaves) {
            wave++

            // --- 1. Reinforced glass holds its first clear ---------------------------
            val held = ArrayList<Coord>()
            for (coord in pending) {
                val cell = board.cellAt(coord)
                if (!cell.isOccupied) continue
                if (cell.material != GlassMaterial.REINFORCED) continue
                val index = board.indexOf(coord.x, coord.y)
                if (!strippedOnce.add(index)) continue
                board = board.with(coord, cell.withMaterial(GlassMaterial.NORMAL).withCrackLevel(0))
                held.add(coord)
                reinforcedHolds++
            }
            if (held.isNotEmpty()) {
                steps.add(ResolveStep(ResolveKind.REINFORCED_HELD, held, wave = wave))
            }

            // --- 2. Expand specials to a fixpoint ------------------------------------
            val toShatter = LinkedHashSet<Coord>()
            val queue = ArrayDeque<Coord>()
            for (coord in pending) if (!held.contains(coord)) queue.addLast(coord)

            while (queue.isNotEmpty()) {
                val coord = queue.removeFirst()
                if (toShatter.contains(coord)) continue
                val cell = board.cellAt(coord)
                if (cell.isEmpty) continue
                toShatter.add(coord)

                val index = board.indexOf(coord.x, coord.y)
                if (!triggeredSpecials.add(index)) continue

                when (cell.material) {
                    GlassMaterial.PRISM -> {
                        prismCount++
                        val targets = if (rules.prismMatchesWholeBoard) {
                            colourMatches(board, cell.color, toShatter)
                        } else {
                            board.rowCoords(coord.y) + board.columnCoords(coord.x)
                        }
                        val fresh = targets.filter { !toShatter.contains(it) }
                        steps.add(
                            ResolveStep(
                                kind = ResolveKind.PRISM,
                                cells = listOf(coord) + fresh,
                                wave = wave,
                                color = cell.color,
                            ),
                        )
                        for (target in fresh) queue.addLast(target)
                    }

                    GlassMaterial.EXPLOSIVE -> {
                        explosiveCount++
                        val radius = rules.explosiveRadius
                        val blast = ArrayList<Coord>()
                        for (dy in -radius..radius) {
                            for (dx in -radius..radius) {
                                if (dx == 0 && dy == 0) continue
                                val target = Coord(coord.x + dx, coord.y + dy)
                                if (!board.inBounds(target.x, target.y)) continue
                                val targetCell = board.cellAt(target)
                                if (targetCell.isEmpty) continue
                                if (targetCell.material == GlassMaterial.REINFORCED &&
                                    rules.explosiveStripsReinforced
                                ) {
                                    // Reinforced glass absorbs one blast before it breaks.
                                    board = board.with(
                                        target,
                                        targetCell.withMaterial(GlassMaterial.NORMAL).withCrackLevel(0),
                                    )
                                    continue
                                }
                                blast.add(target)
                            }
                        }
                        steps.add(
                            ResolveStep(
                                kind = ResolveKind.EXPLOSIVE,
                                cells = listOf(coord) + blast,
                                wave = wave,
                            ),
                        )
                        for (target in blast) queue.addLast(target)
                    }

                    else -> Unit
                }
            }

            if (toShatter.isEmpty()) break

            // --- 3. Shatter ----------------------------------------------------------
            val cleared = ArrayList<Coord>(toShatter.size)
            for (coord in toShatter) {
                val cell = board.cellAt(coord)
                if (cell.isEmpty) continue
                shattered.add(ShatteredCell(coord, cell))
                cleared.add(coord)
            }
            if (cleared.isEmpty()) break
            board = board.clearedAt(cleared)
            steps.add(ResolveStep(ResolveKind.SHATTER, cleared, wave = wave))

            // --- 4. Resonance quake --------------------------------------------------
            val next = LinkedHashSet<Coord>()
            if (cleared.size >= rules.resonanceCellThreshold) {
                val neighbourOffsets = if (rules.resonanceIncludesDiagonals) {
                    orthogonal + diagonal
                } else {
                    orthogonal
                }
                val updates = LinkedHashMap<Coord, Cell>()
                val cracked = ArrayList<Coord>()
                for (origin in cleared) {
                    for (offset in neighbourOffsets) {
                        val coord = Coord(origin.x + offset.dx, origin.y + offset.dy)
                        if (!board.inBounds(coord.x, coord.y)) continue
                        val cell = board.cellAt(coord)
                        if (cell.isEmpty) continue
                        val level = (cell.crackLevel + 1).coerceAtMost(Cell.MAX_CRACK_LEVEL)
                        updates[coord] = cell.withCrackLevel(level)
                        cracked.add(coord)
                        if (level >= Cell.MAX_CRACK_LEVEL) {
                            next.add(coord)
                            resonanceBreaks++
                        }
                    }
                }
                if (updates.isNotEmpty()) {
                    board = board.withAll(updates)
                    steps.add(ResolveStep(ResolveKind.RESONANCE_CRACK, cracked, wave = wave))
                }
            }

            pending = next
        }

        return Resolution(
            board = board,
            steps = steps,
            shattered = shattered,
            rowsCleared = rowsCleared,
            columnsCleared = colsCleared,
            waves = wave,
            prismActivations = prismCount,
            explosiveActivations = explosiveCount,
            reinforcedHolds = reinforcedHolds,
            resonanceBreaks = resonanceBreaks,
        )
    }

    /** Every occupied cell on the board of [color], excluding those already claimed. */
    private fun colourMatches(
        board: Board,
        color: GlassColor,
        exclude: Set<Coord>,
    ): List<Coord> {
        val matches = ArrayList<Coord>()
        for (y in 0 until board.height) {
            for (x in 0 until board.width) {
                val cell = board.cellAt(x, y)
                if (cell.isEmpty) continue
                if (cell.color != color) continue
                val coord = Coord(x, y)
                if (exclude.contains(coord)) continue
                matches.add(coord)
            }
        }
        return matches
    }
}
