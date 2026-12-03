package com.glassblast.engine.core

import com.glassblast.engine.glass.GlassColor
import com.glassblast.engine.glass.GlassMaterial

/**
 * The logical puzzle board.
 *
 * The board is immutable: every mutation returns a new [Board] sharing nothing with the
 * old one. A board is at most a few dozen ints, so copying is cheaper than the bookkeeping
 * an in-place mutable board would need across undo, save/restore and preview rendering.
 *
 * Nothing here knows how a cell is drawn. Rendering reads [cellAt] and owns every visual
 * concern.
 */
class Board private constructor(
    val width: Int,
    val height: Int,
    private val cells: IntArray,
) {

    val cellCount: Int get() = width * height

    fun inBounds(x: Int, y: Int): Boolean = x in 0 until width && y in 0 until height

    fun indexOf(x: Int, y: Int): Int = y * width + x

    fun coordOf(index: Int): Coord = Coord(index % width, index / width)

    /** Reads a cell; out-of-bounds reads as empty so callers may probe freely. */
    fun cellAt(x: Int, y: Int): Cell =
        if (inBounds(x, y)) Cell(cells[y * width + x]) else Cell.Empty

    fun cellAt(coord: Coord): Cell = cellAt(coord.x, coord.y)

    fun isEmptyAt(x: Int, y: Int): Boolean = cellAt(x, y).isEmpty

    fun with(x: Int, y: Int, cell: Cell): Board {
        if (!inBounds(x, y)) return this
        val copy = cells.copyOf()
        copy[y * width + x] = cell.raw
        return Board(width, height, copy)
    }

    fun with(coord: Coord, cell: Cell): Board = with(coord.x, coord.y, cell)

    /** Applies many updates at once, copying the backing array only once. */
    fun withAll(updates: Map<Coord, Cell>): Board {
        if (updates.isEmpty()) return this
        val copy = cells.copyOf()
        for ((coord, cell) in updates) {
            if (inBounds(coord.x, coord.y)) copy[coord.y * width + coord.x] = cell.raw
        }
        return Board(width, height, copy)
    }

    fun clearedAt(coords: Iterable<Coord>): Board {
        val copy = cells.copyOf()
        for (coord in coords) {
            if (inBounds(coord.x, coord.y)) copy[coord.y * width + coord.x] = 0
        }
        return Board(width, height, copy)
    }

    fun occupiedCount(): Int = cells.count { it != 0 }

    fun emptyCount(): Int = cellCount - occupiedCount()

    fun isRowFull(y: Int): Boolean {
        if (y !in 0 until height) return false
        val base = y * width
        for (x in 0 until width) if (cells[base + x] == 0) return false
        return true
    }

    fun isColumnFull(x: Int): Boolean {
        if (x !in 0 until width) return false
        for (y in 0 until height) if (cells[y * width + x] == 0) return false
        return true
    }

    fun fullRows(): List<Int> = (0 until height).filter { isRowFull(it) }

    fun fullColumns(): List<Int> = (0 until width).filter { isColumnFull(it) }

    fun rowCoords(y: Int): List<Coord> = (0 until width).map { Coord(it, y) }

    fun columnCoords(x: Int): List<Coord> = (0 until height).map { Coord(x, it) }

    /** Snapshot of the raw cell encodings, in row-major order. */
    fun rawCells(): IntArray = cells.copyOf()

    fun copy(): Board = Board(width, height, cells.copyOf())

    fun withSize(width: Int, height: Int): Board {
        require(width in MIN_SIZE..MAX_SIZE && height in MIN_SIZE..MAX_SIZE) {
            "Board size ${width}x$height is outside the supported $MIN_SIZE..$MAX_SIZE range"
        }
        return if (width == this.width && height == this.height) copy() else empty(width, height)
    }

    override fun toString(): String = buildString {
        for (y in 0 until height) {
            for (x in 0 until width) {
                val cell = cellAt(x, y)
                append(if (cell.isEmpty) '.' else ('1' + cell.colorId - 1))
            }
            if (y != height - 1) append('\n')
        }
    }

    /**
     * Content equality. Two boards are the same position, not two objects that happen to
     * point at the same memory — which is what undo tests and save round-trips need.
     */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Board) return false
        return width == other.width && height == other.height && cells.contentEquals(other.cells)
    }

    override fun hashCode(): Int = 31 * (31 * width + height) + cells.contentHashCode()

    companion object {
        /** The launch board size. */
        const val DEFAULT_SIZE: Int = 8

        /** The alternative size the engine must keep working at. */
        const val ALT_SIZE: Int = 9

        const val MIN_SIZE: Int = 4
        const val MAX_SIZE: Int = 12

        fun empty(width: Int = DEFAULT_SIZE, height: Int = width): Board {
            require(width in MIN_SIZE..MAX_SIZE && height in MIN_SIZE..MAX_SIZE) {
                "Board size ${width}x$height is outside the supported $MIN_SIZE..$MAX_SIZE range"
            }
            return Board(width, height, IntArray(width * height))
        }

        fun of(width: Int, height: Int, cells: IntArray): Board {
            require(cells.size == width * height) {
                "Expected ${width * height} cells for a ${width}x$height board, got ${cells.size}"
            }
            return Board(width, height, cells.copyOf())
        }

        /** Rebuilds a board from an already-painted preset. */
        fun painted(
            width: Int = DEFAULT_SIZE,
            cells: List<PresetCell>,
        ): Board {
            var board = empty(width)
            val updates = LinkedHashMap<Coord, Cell>()
            for (preset in cells) {
                updates[Coord(preset.x, preset.y)] = Cell.of(
                    color = preset.color,
                    material = preset.material,
                    crackLevel = preset.cracks,
                )
            }
            board = board.withAll(updates)
            return board
        }
    }
}

/**
 * A pre-painted board cell used by Glass Journey presets.
 *
 * Presets are authored as data, never as drawing code, so a new level never touches the
 * engine.
 */
data class PresetCell(
    val x: Int,
    val y: Int,
    val color: GlassColor,
    val material: GlassMaterial = GlassMaterial.NORMAL,
    val cracks: Int = 0,
)
