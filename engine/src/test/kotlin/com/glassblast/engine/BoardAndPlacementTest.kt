package com.glassblast.engine

import com.glassblast.engine.core.Board
import com.glassblast.engine.core.Cell
import com.glassblast.engine.glass.GlassColor
import com.glassblast.engine.glass.GlassMaterial
import com.glassblast.engine.piece.Piece
import com.glassblast.engine.piece.PlacementRules
import com.glassblast.engine.piece.ShapeLibrary
import com.glassblast.engine.support.TestBoards
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Board model and placement rules. */
class BoardAndPlacementTest {

    @Test
    fun `empty board reports nothing occupied`() {
        val board = Board.empty(8)
        assertEquals(0, board.occupiedCount())
        assertEquals(64, board.emptyCount())
        assertTrue(board.cellAt(0, 0).isEmpty)
        assertTrue(board.fullRows().isEmpty())
        assertTrue(board.fullColumns().isEmpty())
    }

    @Test
    fun `cells outside the board read as empty`() {
        val board = Board.empty(8)
        assertTrue(board.cellAt(-1, 0).isEmpty)
        assertTrue(board.cellAt(0, 8).isEmpty)
        assertFalse(board.inBounds(8, 0))
        assertFalse(board.inBounds(0, -1))
    }

    @Test
    fun `painting a row makes it full and only that row`() {
        val board = TestBoards.paintRow(Board.empty(8), y = 3, color = GlassColor.RUBY)
        assertEquals(listOf(3), board.fullRows())
        assertTrue(board.fullColumns().isEmpty())
        assertEquals(8, board.occupiedCount())
    }

    @Test
    fun `painting a column makes it full`() {
        val board = TestBoards.paintColumn(Board.empty(8), x = 5, color = GlassColor.EMERALD)
        assertEquals(listOf(5), board.fullColumns())
        assertTrue(board.fullRows().isEmpty())
    }

    @Test
    fun `a board is immutable`() {
        val original = Board.empty(8)
        val mutated = original.with(2, 2, Cell.of(GlassColor.AMBER))
        assertTrue(original.isEmptyAt(2, 2))
        assertFalse(mutated.isEmptyAt(2, 2))
        assertTrue(original != mutated)
    }

    @Test
    fun `boards with equal content are equal`() {
        val first = TestBoards.paintRow(Board.empty(8), 1, GlassColor.CYAN)
        val second = TestBoards.paintRow(Board.empty(8), 1, GlassColor.CYAN)
        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
    }

    @Test
    fun `nine by nine boards work exactly like eight by eight`() {
        val board = Board.empty(Board.ALT_SIZE)
        assertEquals(81, board.cellCount)
        assertTrue(PlacementRules.canPlace(board, ShapeLibrary.requireShape("o3"), 6, 6))
        assertFalse(PlacementRules.canPlace(board, ShapeLibrary.requireShape("o3"), 7, 7))
        assertEquals(49, PlacementRules.legalOrigins(board, ShapeLibrary.requireShape("o3")).size)
    }

    @Test
    fun `placement is rejected on occupied or out of bounds origins`() {
        val board = TestBoards.paint(Board.empty(8), 0, 0, GlassColor.RUBY)
        val two = ShapeLibrary.requireShape("i2h")
        assertFalse("origin over the occupied cell", PlacementRules.canPlace(board, two, 0, 0))
        assertTrue("pushed clear of it", PlacementRules.canPlace(board, two, 1, 0))
        assertFalse("over the right edge", PlacementRules.canPlace(board, two, 7, 0))
        assertFalse("above the board", PlacementRules.canPlace(board, two, 0, -1))
    }

    @Test
    fun `legal origin count matches the hand-computed value`() {
        val board = Board.empty(8)
        // A 2x2 can start in columns 0..6 and rows 0..6: 49 origins.
        assertEquals(49, PlacementRules.legalOrigins(board, ShapeLibrary.requireShape("o2")).size)
        // A single cell: one origin per empty cell.
        assertEquals(64, PlacementRules.legalOrigins(board, ShapeLibrary.requireShape("dot")).size)
        // A five-long bar across: 4 horizontal origins per row, 8 rows.
        assertEquals(32, PlacementRules.legalOrigins(board, ShapeLibrary.requireShape("i5h")).size)
    }

    @Test
    fun `applying a placement writes exactly the previewed cells`() {
        val board = Board.empty(8)
        val piece = Piece(
            instanceId = 1,
            shape = ShapeLibrary.requireShape("lTL"),
            color = GlassColor.AMETHYST,
        )
        val placement = com.glassblast.engine.piece.Placement(slot = 0, x = 2, y = 3)
        val preview = PlacementRules.absoluteCells(piece.shape, placement.x, placement.y)
        val after = PlacementRules.apply(board, piece, placement)

        // lTL is "#.", "#.", "##" — three cells down the left column, then one to the right.
        assertEquals(
            listOf(2 to 3, 2 to 4, 2 to 5, 3 to 5),
            preview.map { it.x to it.y },
        )
        for (coord in preview) {
            val cell = after.cellAt(coord)
            assertFalse("${coord} should be occupied", cell.isEmpty)
            assertEquals(GlassColor.AMETHYST, cell.color)
            assertEquals(GlassMaterial.NORMAL, cell.material)
        }
        assertEquals(preview.size, after.occupiedCount())
    }

    @Test
    fun `a piece larger than the free space never reports a placement`() {
        val board = TestBoards.solid(8)
        val piece = Piece(1, ShapeLibrary.requireShape("dot"), GlassColor.RUBY)
        assertFalse(PlacementRules.hasPlacement(board, piece))
    }

    @Test
    fun `scattered single holes only accept a single cell`() {
        var board = TestBoards.solid(8, GlassColor.SAPPHIRE)
        board = TestBoards.withHole(board, 1, 1)
        board = TestBoards.withHole(board, 3, 3)
        board = TestBoards.withHole(board, 5, 5)

        assertTrue(PlacementRules.hasPlacement(board, ShapeLibrary.requireShape("dot")))
        assertFalse(PlacementRules.hasPlacement(board, ShapeLibrary.requireShape("i2h")))
        assertFalse(PlacementRules.hasPlacement(board, ShapeLibrary.requireShape("o2")))
    }

    @Test
    fun `every library shape is normalised and rectangular where it claims to be`() {
        for (shape in ShapeLibrary.all) {
            assertEquals("${shape.id} min dx", 0, shape.offsets.minOf { it.dx })
            assertEquals("${shape.id} min dy", 0, shape.offsets.minOf { it.dy })
            assertEquals("${shape.id} width", shape.offsets.maxOf { it.dx } + 1, shape.width)
            assertEquals("${shape.id} height", shape.offsets.maxOf { it.dy } + 1, shape.height)
            assertTrue("${shape.id} weight", shape.weight > 0)
        }
        val uniqueIds = ShapeLibrary.all.map { it.id }.toSet()
        assertEquals(ShapeLibrary.all.size, uniqueIds.size)
    }

    @Test
    fun `rotation produces a normalised quarter turn`() {
        val shape = ShapeLibrary.requireShape("i2h")
        val rotated = shape.rotateClockwise()
        assertEquals(1, rotated.width)
        assertEquals(2, rotated.height)
    }
}
