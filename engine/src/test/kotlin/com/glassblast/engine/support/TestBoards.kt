package com.glassblast.engine.support

import com.glassblast.engine.core.Board
import com.glassblast.engine.core.Cell
import com.glassblast.engine.core.Coord
import com.glassblast.engine.core.PresetCell
import com.glassblast.engine.glass.GlassColor
import com.glassblast.engine.glass.GlassMaterial

/**
 * Board fixtures for tests.
 *
 * Boards are built with the public API only, so a fixture cannot accidentally rely on an
 * internal shortcut that production code does not have.
 */
object TestBoards {

    /** Builds a board from rows of '.' (empty) and '1'..'6' (glass colour id). */
    fun grid(vararg rows: String): Board {
        require(rows.isNotEmpty()) { "A grid needs at least one row" }
        val height = rows.size
        val width = rows.first().length
        require(rows.all { it.length == width }) { "Grid rows must be the same length" }
        val cells = IntArray(width * height)
        rows.forEachIndexed { y, row ->
            row.forEachIndexed { x, ch ->
                cells[y * width + x] = when (ch) {
                    '.' -> 0
                    in '1'..'6' -> {
                        val color = GlassColor.byId(ch.digitToInt()) ?: GlassColor.RUBY
                        Cell.of(color).raw
                    }
                    else -> throw IllegalArgumentException("Unsupported fixture character '$ch'")
                }
            }
        }
        return Board.of(width, height, cells)
    }

    fun empty(size: Int = Board.DEFAULT_SIZE): Board = Board.empty(size)

    /** An [size]×[size] board with every cell occupied by [color]. */
    fun solid(size: Int = Board.DEFAULT_SIZE, color: GlassColor = GlassColor.CYAN): Board {
        val cells = (0 until size * size).map { Cell.of(color) }
        var board = Board.empty(size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                board = board.with(x, y, cells[y * size + x])
            }
        }
        return board
    }

    fun paint(
        board: Board,
        x: Int,
        y: Int,
        color: GlassColor,
        material: GlassMaterial = GlassMaterial.NORMAL,
        cracks: Int = 0,
    ): Board = board.with(x, y, Cell.of(color, material, cracks))

    fun paintRow(
        board: Board,
        y: Int,
        color: GlassColor,
        material: GlassMaterial = GlassMaterial.NORMAL,
    ): Board {
        var result = board
        for (x in 0 until board.width) {
            result = result.with(x, y, Cell.of(color, material))
        }
        return result
    }

    fun paintColumn(
        board: Board,
        x: Int,
        color: GlassColor,
        material: GlassMaterial = GlassMaterial.NORMAL,
    ): Board {
        var result = board
        for (y in 0 until board.height) {
            result = result.with(x, y, Cell.of(color, material))
        }
        return result
    }

    fun withHole(board: Board, x: Int, y: Int): Board = board.with(x, y, Cell.Empty)

    fun presets(cells: List<Triple<Coord, GlassColor, GlassMaterial>>): List<PresetCell> =
        cells.map { (coord, color, material) ->
            PresetCell(coord.x, coord.y, color, material)
        }
}
