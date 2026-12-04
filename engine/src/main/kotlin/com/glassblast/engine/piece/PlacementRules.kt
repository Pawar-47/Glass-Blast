package com.glassblast.engine.piece

import com.glassblast.engine.core.Board
import com.glassblast.engine.core.Cell
import com.glassblast.engine.core.Coord
import kotlin.math.abs

/**
 * Where the player dropped a piece: which dock slot, and the top-left cell of the piece's
 * bounding box.
 */
data class Placement(val slot: Int, val x: Int, val y: Int)

/**
 * Placement rules. Pure functions on [Board] and [PieceShape] with no Android dependency,
 * which is what lets the solver, the generator's fairness check, the UI preview and the
 * automated agents all share exactly one definition of "legal".
 *
 * This single definition is the guard against the worst failure mode a game like this has:
 * the preview showing one set of cells while the placement writes another.
 */
object PlacementRules {

    /** True when every cell of [shape] lands on an in-bounds, empty board cell. */
    fun canPlace(board: Board, shape: PieceShape, x: Int, y: Int): Boolean {
        if (shape.width > board.width || shape.height > board.height) return false
        for (offset in shape.offsets) {
            val cx = x + offset.dx
            val cy = y + offset.dy
            if (cx < 0 || cy < 0 || cx >= board.width || cy >= board.height) return false
            if (board.cellAt(cx, cy).isOccupied) return false
        }
        return true
    }

    fun canPlace(board: Board, piece: Piece, placement: Placement): Boolean =
        canPlace(board, piece.shape, placement.x, placement.y)

    /** The exact board cells a placement would occupy. */
    fun absoluteCells(shape: PieceShape, x: Int, y: Int): List<Coord> =
        shape.offsets.map { Coord(x + it.dx, y + it.dy) }

    /** True when at least one legal origin exists. Stops at the first hit. */
    fun hasPlacement(board: Board, shape: PieceShape): Boolean {
        if (shape.cellCount > board.emptyCount()) return false
        if (shape.width > board.width || shape.height > board.height) return false
        for (y in 0..board.height - shape.height) {
            for (x in 0..board.width - shape.width) {
                if (canPlace(board, shape, x, y)) return true
            }
        }
        return false
    }

    fun hasPlacement(board: Board, piece: Piece): Boolean = hasPlacement(board, piece.shape)

    /** Every legal origin, in a stable row-major order. */
    fun legalOrigins(board: Board, shape: PieceShape): List<Coord> {
        if (shape.cellCount > board.emptyCount()) return emptyList()
        if (shape.width > board.width || shape.height > board.height) return emptyList()
        val result = ArrayList<Coord>()
        for (y in 0..board.height - shape.height) {
            for (x in 0..board.width - shape.width) {
                if (canPlace(board, shape, x, y)) result.add(Coord(x, y))
            }
        }
        return result
    }

    fun legalPlacements(board: Board, piece: Piece, slot: Int): List<Placement> =
        legalOrigins(board, piece.shape).map { Placement(slot, it.x, it.y) }

    /**
     * The legal origin closest to [x],[y], searched within [radius] cells of it.
     *
     * A drop is a touch, and a touch is never exact. Without this, a release one cell off a
     * genuinely legal position would be refused even though the player is looking straight at
     * it — the exact failure where a piece "will not land although there is room". The
     * search only ever returns an origin [canPlace] accepts, and it is bounded, so it
     * cannot move a piece across the board to somewhere the player did not mean.
     *
     * Distance is Chebyshev (the larger of the two axes), which matches how a finger
     * misses a cell diagonally as easily as sideways. Ties keep the row-major order of
     * [legalOrigins], so the same touch always snaps to the same place.
     */
    fun nearestOrigin(
        board: Board,
        shape: PieceShape,
        x: Int,
        y: Int,
        radius: Int = 1,
    ): Coord? {
        if (radius < 0) return null
        var best: Coord? = null
        var bestDistance = Int.MAX_VALUE
        for (origin in legalOrigins(board, shape)) {
            val distance = maxOf(abs(origin.x - x), abs(origin.y - y))
            if (distance > radius) continue
            if (distance < bestDistance) {
                bestDistance = distance
                best = origin
            }
        }
        return best
    }

    fun firstPlacement(board: Board, piece: Piece, slot: Int): Placement? {
        if (shapeTooLarge(board, piece.shape)) return null
        for (y in 0..board.height - piece.shape.height) {
            for (x in 0..board.width - piece.shape.width) {
                if (canPlace(board, piece.shape, x, y)) return Placement(slot, x, y)
            }
        }
        return null
    }

    /** Number of distinct legal origins. Used by fairness scoring and the solver. */
    fun placementCount(board: Board, shape: PieceShape): Int {
        if (shapeTooLarge(board, shape)) return 0
        var count = 0
        for (y in 0..board.height - shape.height) {
            for (x in 0..board.width - shape.width) {
                if (canPlace(board, shape, x, y)) count++
            }
        }
        return count
    }

    /**
     * Writes a piece onto a board, returning a new board. The caller is responsible for
     * having checked [canPlace] first; a placement onto an occupied cell would overwrite
     * it and is rejected here rather than silently corrupting the position.
     */
    fun apply(board: Board, piece: Piece, placement: Placement): Board {
        require(canPlace(board, piece.shape, placement.x, placement.y)) {
            "Illegal placement of ${piece.shape.id} at (${placement.x}, ${placement.y})"
        }
        val cell: Cell = piece.toCell()
        val copy = board.rawCells()
        for (offset in piece.shape.offsets) {
            val cx = placement.x + offset.dx
            val cy = placement.y + offset.dy
            copy[cy * board.width + cx] = cell.raw
        }
        return Board.of(board.width, board.height, copy)
    }

    private fun shapeTooLarge(board: Board, shape: PieceShape): Boolean =
        shape.width > board.width ||
            shape.height > board.height ||
            shape.cellCount > board.emptyCount()
}
