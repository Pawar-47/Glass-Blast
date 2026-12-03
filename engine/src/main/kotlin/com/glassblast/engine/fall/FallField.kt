package com.glassblast.engine.fall

import com.glassblast.engine.core.Board
import com.glassblast.engine.core.Cell
import com.glassblast.engine.core.Coord

/**
 * What occupies a field cell that is not playable glass.
 *
 * The black hole is a separate kind rather than "an obstacle you cannot see", because the two
 * behave differently in one rule that matters: an obstacle counts towards a line and is
 * destroyed when that line clears, while the black hole never does either.
 */
enum class BlockKind(val id: Int, val displayName: String) {
    FREE(0, "Open"),
    OBSTACLE(1, "Sealed pane"),
    BLACK_HOLE(2, "Black hole"),
    ;

    val isBlocked: Boolean get() = this != FREE

    companion object {
        fun byId(id: Int): BlockKind = entries.firstOrNull { it.id == id } ?: FREE
    }
}

/** One authored field cell: an obstacle pane, or part of the black hole. */
data class BlockCell(val x: Int, val y: Int, val kind: BlockKind = BlockKind.OBSTACLE)

/**
 * The field of the falling mode: locked glass, plus the cells that are not playable.
 *
 * Obstacles and the black hole live *inside* the field rather than beside the board. That is
 * the same decision the board itself makes for cracks: one structure means a save, a snapshot
 * and a line clear can never leave the glass and the obstacles disagreeing about what is
 * where.
 *
 * Nothing here knows how a cell is drawn. Rendering reads [glassAt] and [blockAt] and owns
 * every visual concern.
 */
class FallField private constructor(
    val board: Board,
    private val blocks: IntArray,
) {

    val width: Int get() = board.width

    val height: Int get() = board.height

    fun inBounds(x: Int, y: Int): Boolean = board.inBounds(x, y)

    fun blockAt(x: Int, y: Int): BlockKind =
        if (inBounds(x, y)) BlockKind.byId(blocks[y * width + x]) else BlockKind.FREE

    fun glassAt(x: Int, y: Int): Cell = board.cellAt(x, y)

    fun isBlackHole(x: Int, y: Int): Boolean = blockAt(x, y) == BlockKind.BLACK_HOLE

    /** True when a falling piece may occupy this cell. Out of bounds is never vacant. */
    fun isVacant(x: Int, y: Int): Boolean =
        inBounds(x, y) &&
            board.cellAt(x, y).isEmpty &&
            blockAt(x, y) == BlockKind.FREE

    fun vacantCount(): Int {
        var count = 0
        for (y in 0 until height) {
            for (x in 0 until width) if (isVacant(x, y)) count++
        }
        return count
    }

    fun occupiedCount(): Int = board.occupiedCount()

    fun occupiedCoords(): List<Coord> {
        val result = ArrayList<Coord>()
        for (y in 0 until height) {
            for (x in 0 until width) if (board.cellAt(x, y).isOccupied) result.add(Coord(x, y))
        }
        return result
    }

    fun blackHoleCoords(): List<Coord> {
        val result = ArrayList<Coord>()
        for (y in 0 until height) {
            for (x in 0 until width) if (isBlackHole(x, y)) result.add(Coord(x, y))
        }
        return result
    }

    fun obstacleCoords(): List<Coord> {
        val result = ArrayList<Coord>()
        for (y in 0 until height) {
            for (x in 0 until width) if (blockAt(x, y) == BlockKind.OBSTACLE) result.add(Coord(x, y))
        }
        return result
    }

    fun withGlass(updates: Map<Coord, Cell>): FallField =
        if (updates.isEmpty()) this else FallField(board.withAll(updates), blocks)

    fun withBlocks(cells: List<BlockCell>): FallField {
        if (cells.isEmpty()) return this
        val copy = blocks.copyOf()
        for (cell in cells) {
            if (inBounds(cell.x, cell.y)) copy[cell.y * width + cell.x] = cell.kind.id
        }
        return FallField(board, copy)
    }

    /**
     * True when every cell of the row is filled glass or an obstacle pane.
     *
     * Both count: a row of sealed panes is a removable row, which is what keeps a level with
     * obstacles solvable instead of walled shut. A row that crosses the black hole can never
     * be complete — that is the whole cost of playing around the void.
     */
    fun isRowFull(y: Int): Boolean {
        if (y !in 0 until height) return false
        for (x in 0 until width) {
            when (blockAt(x, y)) {
                BlockKind.BLACK_HOLE -> return false
                BlockKind.OBSTACLE -> Unit
                BlockKind.FREE -> if (board.cellAt(x, y).isEmpty) return false
            }
        }
        return true
    }

    fun fullRows(): List<Int> = (0 until height).filter { isRowFull(it) }

    /** Every glass cell and obstacle pane in the given rows, as they were before the clear. */
    fun cellsInRows(rows: List<Int>): FieldRowContent {
        val glass = ArrayList<Pair<Coord, Cell>>()
        val panes = ArrayList<Coord>()
        for (y in rows) {
            if (y !in 0 until height) continue
            for (x in 0 until width) {
                val cell = board.cellAt(x, y)
                if (cell.isOccupied) glass.add(Coord(x, y) to cell)
                if (blockAt(x, y) == BlockKind.OBSTACLE) panes.add(Coord(x, y))
            }
        }
        return FieldRowContent(glass, panes)
    }

    /**
     * Removes the glass and the obstacle panes from the given rows.
     *
     * Rows clear *in place*: the field does not collapse and nothing above a cleared row
     * moves down. That is deliberate — the black hole and the authored obstacle layout are
     * fixed board features, and a collapsing board would drag them around under the player.
     * The black hole is never removed.
     */
    fun clearedRows(rows: List<Int>): FallField {
        if (rows.isEmpty()) return this
        val cells = board.rawCells()
        val copy = blocks.copyOf()
        var changed = false
        for (y in rows) {
            if (y !in 0 until height) continue
            for (x in 0 until width) {
                val index = y * width + x
                if (cells[index] != 0) {
                    cells[index] = 0
                    changed = true
                }
                if (copy[index] == BlockKind.OBSTACLE.id) {
                    copy[index] = 0
                    changed = true
                }
            }
        }
        return if (changed) FallField(Board.of(width, height, cells), copy) else this
    }

    fun rawBlocks(): IntArray = blocks.copyOf()

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FallField) return false
        return board == other.board && blocks.contentEquals(other.blocks)
    }

    override fun hashCode(): Int = 31 * board.hashCode() + blocks.contentHashCode()

    override fun toString(): String = "FallField(${board.width}x${board.height})"

    companion object {
        fun empty(width: Int = Board.DEFAULT_SIZE, height: Int = width): FallField =
            FallField(Board.empty(width, height), IntArray(width * height))

        fun of(width: Int, height: Int, cells: IntArray, blocks: IntArray): FallField {
            require(cells.size == width * height) {
                "Expected ${width * height} glass cells, got ${cells.size}"
            }
            require(blocks.size == width * height) {
                "Expected ${width * height} block cells, got ${blocks.size}"
            }
            return FallField(Board.of(width, height, cells), blocks.copyOf())
        }

        fun ofBoard(board: Board, cells: List<BlockCell> = emptyList()): FallField =
            empty(board.width, board.height).withBlocks(cells)
    }
}

/** The glass and panes found in a set of rows, captured before they are cleared. */
data class FieldRowContent(
    val glass: List<Pair<Coord, Cell>>,
    val panes: List<Coord>,
)
