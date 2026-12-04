package com.glassblast.app.ui.game

import androidx.compose.ui.geometry.Offset
import com.glassblast.app.ui.glass.BoardGeometry
import com.glassblast.engine.core.Board
import com.glassblast.engine.core.Cell
import com.glassblast.engine.game.GameConfig
import com.glassblast.engine.game.GameState
import com.glassblast.engine.glass.GlassColor
import com.glassblast.engine.piece.Piece
import com.glassblast.engine.piece.ShapeLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The drop resolver, at the exact pixels the board draws.
 *
 * The bug this pins was not in the rules: the engine's own validity was exhaustive and
 * correct. It was in how a touch became an origin. The board draws its cells inside a 2%
 * *board* padding, but the resolver subtracted 2% of a *cell*, and a tap was centred on the
 * piece while a drag used a half-size float. The result was a drop that could be refused
 * with a legal position one cell away — worst for the 3x3 and other even-sized pieces,
 * because they have the fewest legal origins.
 */
class PreviewPlacementTest {

    private val cell = 40f
    private val gap = 4f
    private val stride = cell + gap
    private val pad = 6f
    private val geometry = BoardGeometry(cellPx = cell, gapPx = gap, boardSize = 8)

    /** The centre of one cell, in the coordinates the resolver is given. */
    private fun centre(x: Int, y: Int): Offset =
        Offset(pad + x * stride + cell / 2f, pad + y * stride + cell / 2f)

    private fun piece(id: String, instance: Long = 1L): Piece =
        Piece(instanceId = instance, shape = ShapeLibrary.requireShape(id), color = GlassColor.RUBY)

    private fun boardWithRegion(x: Int, y: Int, w: Int, h: Int, size: Int = 8): Board {
        val cells = IntArray(size * size) { index ->
            val cx = index % size
            val cy = index / size
            val inside = cx in x until x + w && cy in y until y + h
            if (inside) 0 else Cell.of(GlassColor.CYAN).raw
        }
        return Board.of(size, size, cells)
    }

    private fun state(board: Board, piece: Piece): GameState = GameState(
        config = GameConfig.classic(seed = 3),
        board = board,
        slots = listOf(piece, null, null),
    )

    @Test
    fun `a tap on a hole places the nine piece exactly there`() {
        val board = boardWithRegion(2, 2, 3, 3)
        val preview = resolvePreview(
            state = state(board, piece("o3")),
            slot = 0,
            piece = piece("o3"),
            pointerLocal = centre(2, 2),
            geometry = geometry,
            padPx = pad,
            thumbOffsetPx = 0f,
            snapToCell = true,
        )
        assertTrue(preview.isValid)
        assertEquals(2, preview.originX)
        assertEquals(2, preview.originY)
    }

    @Test
    fun `a tap in the middle of a hole snaps into the hole`() {
        val board = boardWithRegion(2, 2, 3, 3)
        val preview = resolvePreview(
            state = state(board, piece("o3")),
            slot = 0,
            piece = piece("o3"),
            pointerLocal = centre(3, 3),
            geometry = geometry,
            padPx = pad,
            thumbOffsetPx = 0f,
            snapToCell = true,
        )
        assertTrue("a tap one cell inside the hole is a legal drop", preview.isValid)
        assertEquals(2, preview.originX)
        assertEquals(2, preview.originY)
    }

    @Test
    fun `a tap two cells away is not moved across the board`() {
        val board = boardWithRegion(2, 2, 3, 3)
        val preview = resolvePreview(
            state = state(board, piece("o3")),
            slot = 0,
            piece = piece("o3"),
            pointerLocal = centre(5, 5),
            geometry = geometry,
            padPx = pad,
            thumbOffsetPx = 0f,
            snapToCell = true,
        )
        assertFalse(preview.isValid)
    }

    @Test
    fun `the four and six piece rectangles reach their own holes`() {
        for ((id, w, h) in listOf(Triple("o2", 2, 2), Triple("r2x3", 2, 3), Triple("r3x2", 3, 2))) {
            val board = boardWithRegion(1, 4, w, h)
            val preview = resolvePreview(
                state = state(board, piece(id)),
                slot = 0,
                piece = piece(id),
                pointerLocal = centre(1, 4),
                geometry = geometry,
                padPx = pad,
                thumbOffsetPx = 0f,
                snapToCell = true,
            )
            assertTrue("$id must land in its own hole", preview.isValid)
            assertEquals(1, preview.originX)
            assertEquals(4, preview.originY)
        }
    }

    @Test
    fun `a drag centres the piece on the finger`() {
        val board = boardWithRegion(2, 2, 3, 3)
        val preview = resolvePreview(
            state = state(board, piece("o3")),
            slot = 0,
            piece = piece("o3"),
            pointerLocal = centre(3, 3),
            geometry = geometry,
            padPx = pad,
            thumbOffsetPx = 0f,
            snapToCell = false,
        )
        assertTrue(preview.isValid)
        assertEquals(2, preview.originX)
        assertEquals(2, preview.originY)
    }

    @Test
    fun `the cell is measured from the board's padding, not from a fraction of a cell`() {
        // 3.4975 cells across: the real padding puts this in cell 3, while the old
        // 2%-of-a-cell correction put it in cell 4 and placed the piece one cell off.
        val board = Board.empty(8)
        val dot = piece("dot")
        val preview = resolvePreview(
            state = state(board, dot),
            slot = 0,
            piece = dot,
            pointerLocal = Offset(pad + 3 * stride + stride * 0.4975f, pad + 3 * stride + 5f),
            geometry = geometry,
            padPx = pad,
            thumbOffsetPx = 0f,
            snapToCell = true,
        )
        assertTrue(preview.isValid)
        assertEquals(3, preview.originX)
        assertEquals(3, preview.originY)
    }

    @Test
    fun `a drop at the board's edge stays on the board`() {
        val board = boardWithRegion(0, 0, 2, 2)
        val preview = resolvePreview(
            state = state(board, piece("o2")),
            slot = 0,
            piece = piece("o2"),
            pointerLocal = Offset(2f, 2f),
            geometry = geometry,
            padPx = pad,
            thumbOffsetPx = 0f,
            snapToCell = true,
        )
        assertTrue(preview.isValid)
        assertEquals(0, preview.originX)
        assertEquals(0, preview.originY)
    }
}
