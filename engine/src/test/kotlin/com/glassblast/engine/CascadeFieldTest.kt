package com.glassblast.engine

import com.glassblast.engine.core.Cell
import com.glassblast.engine.core.Coord
import com.glassblast.engine.fall.BlockCell
import com.glassblast.engine.fall.BlockKind
import com.glassblast.engine.fall.FallField
import com.glassblast.engine.glass.GlassColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The falling field: what counts as a row, what clears, and what the void costs.
 *
 * These rules are the ones a player argues with, so they are pinned exactly here: a pane
 * counts towards a row and is destroyed with it, the void never completes a row, and a
 * cleared row does not drag anything down.
 */
class CascadeFieldTest {

    private fun paint(
        field: FallField,
        x: Int,
        y: Int,
        color: GlassColor = GlassColor.RUBY,
    ): FallField = field.withGlass(mapOf(Coord(x, y) to Cell.of(color)))

    private fun paintRow(field: FallField, y: Int, except: Set<Int> = emptySet()): FallField {
        var result = field
        for (x in 0 until field.width) {
            if (x in except) continue
            result = paint(result, x, y)
        }
        return result
    }

    @Test
    fun `an empty field is entirely vacant`() {
        val field = FallField.empty(8)
        assertEquals(64, field.vacantCount())
        assertEquals(0, field.occupiedCount())
        assertTrue(field.fullRows().isEmpty())
        for (y in 0 until 8) {
            for (x in 0 until 8) {
                assertTrue(field.isVacant(x, y))
                assertEquals(BlockKind.FREE, field.blockAt(x, y))
            }
        }
    }

    @Test
    fun `a pane is blocked and is not glass`() {
        val field = FallField.empty(8).withBlocks(listOf(BlockCell(2, 5)))
        assertEquals(BlockKind.OBSTACLE, field.blockAt(2, 5))
        assertFalse(field.isVacant(2, 5))
        assertTrue(field.glassAt(2, 5).isEmpty)
        assertEquals(63, field.vacantCount())
    }

    @Test
    fun `a row of glass and panes is a full row`() {
        val field = paintRow(FallField.empty(8), 0, except = setOf(2, 5))
            .withBlocks(listOf(BlockCell(2, 0), BlockCell(5, 0)))
        assertTrue("panes fill a row", field.isRowFull(0))
        assertEquals(listOf(0), field.fullRows())
    }

    @Test
    fun `a row crossing the void can never be full`() {
        var field = FallField.empty(8).withBlocks(
            listOf(
                BlockCell(3, 3, BlockKind.BLACK_HOLE),
                BlockCell(4, 3, BlockKind.BLACK_HOLE),
                BlockCell(3, 4, BlockKind.BLACK_HOLE),
                BlockCell(4, 4, BlockKind.BLACK_HOLE),
            ),
        )
        field = paintRow(field, 3, except = setOf(3, 4))
        field = paintRow(field, 4, except = setOf(3, 4))
        assertFalse(field.isRowFull(3))
        assertFalse(field.isRowFull(4))

        // The same field, two rows higher, clears normally.
        assertTrue(paintRow(field, 2).isRowFull(2))
    }

    @Test
    fun `clearing a row removes its glass and its panes but never the void`() {
        var field = FallField.empty(8).withBlocks(
            listOf(BlockCell(2, 0), BlockCell(5, 0), BlockCell(3, 3, BlockKind.BLACK_HOLE)),
        )
        field = paintRow(field, 0, except = setOf(2, 5))
        assertTrue(field.isRowFull(0))

        val cleared = field.clearedRows(listOf(0))
        for (x in 0 until 8) {
            assertTrue(cleared.glassAt(x, 0).isEmpty)
            assertEquals(BlockKind.FREE, cleared.blockAt(x, 0))
        }
        assertEquals("the void is untouched", BlockKind.BLACK_HOLE, cleared.blockAt(3, 3))
    }

    @Test
    fun `a cleared row does not drag anything down`() {
        var field = paintRow(FallField.empty(8), 7)
        field = paint(field, 0, 3)
        val cleared = field.clearedRows(listOf(7))
        assertTrue(cleared.glassAt(0, 3).isOccupied)
        assertTrue(cleared.glassAt(0, 7).isEmpty)
    }

    @Test
    fun `the row contents captured before a clear name every cell`() {
        val field = paintRow(FallField.empty(8), 2).withBlocks(listOf(BlockCell(1, 2)))
        val contents = field.cellsInRows(listOf(2))
        assertEquals(8, contents.glass.size)
        assertEquals(listOf(Coord(1, 2)), contents.panes)
    }

    @Test
    fun `fields compare by content`() {
        val panes = listOf(BlockCell(1, 1), BlockCell(6, 6))
        val first = FallField.empty(8).withBlocks(panes)
        val second = FallField.empty(8).withBlocks(panes)
        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
        assertNotEquals(first, FallField.empty(8).withBlocks(listOf(BlockCell(1, 1))))
    }

    @Test
    fun `an out of bounds read is not vacant`() {
        val field = FallField.empty(8)
        assertFalse(field.isVacant(-1, 0))
        assertFalse(field.isVacant(0, 8))
        assertEquals(BlockKind.FREE, field.blockAt(8, 8))
    }
}
