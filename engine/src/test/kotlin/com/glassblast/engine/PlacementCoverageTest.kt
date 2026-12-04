package com.glassblast.engine

import com.glassblast.engine.core.Board
import com.glassblast.engine.core.Coord
import com.glassblast.engine.glass.GlassColor
import com.glassblast.engine.piece.PieceShape
import com.glassblast.engine.piece.PlacementRules
import com.glassblast.engine.piece.ShapeLibrary
import com.glassblast.engine.support.TestBoards
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Placement coverage, against an independent reference implementation.
 *
 * The bug this pins is a validator that refuses a legal placement: a piece "will not land
 * although there is room", most visibly with the larger rectangles (2×2, 2×3, 3×3). The
 * reference below deliberately does not call [PlacementRules.canPlace]: it builds its own
 * boolean grid of empty cells and walks the shape's cells against it. If production and the
 * reference disagree on any shape or board, one of them is wrong, and the failure names
 * the shape and the board.
 */
class PlacementCoverageTest {

    /** Empty cells as a flat boolean grid, walked without any Board or PlacementRules query. */
    private fun referenceOrigins(board: Board, shape: PieceShape): Set<Coord> {
        val empty = BooleanArray(board.cellCount)
        for (index in empty.indices) {
            empty[index] = board.cellAt(index % board.width, index / board.width).isEmpty
        }
        val result = LinkedHashSet<Coord>()
        if (shape.width > board.width || shape.height > board.height) return result
        for (y in 0..board.height - shape.height) {
            for (x in 0..board.width - shape.width) {
                var fits = true
                for (offset in shape.offsets) {
                    val px = x + offset.dx
                    val py = y + offset.dy
                    if (px !in 0 until board.width || py !in 0 until board.height) {
                        fits = false
                        break
                    }
                    if (!empty[py * board.width + px]) {
                        fits = false
                        break
                    }
                }
                if (fits) result.add(Coord(x, y))
            }
        }
        return result
    }

    private fun hole(board: Board, x: Int, y: Int): Board =
        board.with(x, y, com.glassblast.engine.core.Cell.Empty)

    private fun clearRegion(board: Board, x: Int, y: Int, w: Int, h: Int): Board {
        var result = board
        for (dy in 0 until h) {
            for (dx in 0 until w) {
                result = hole(result, x + dx, y + dy)
            }
        }
        return result
    }

    /** Every board this test compares on: full, scattered, connected, and several regions. */
    private fun boards(): List<Pair<String, Board>> {
        val full = TestBoards.solid(8, GlassColor.CYAN)
        val scattered = Board.of(
            8,
            8,
            IntArray(64) { index ->
                val x = index % 8
                val y = index / 8
                if ((x + y) % 2 == 0) 0 else com.glassblast.engine.core.Cell.of(GlassColor.RUBY).raw
            },
        )
        val oneSquare = clearRegion(full, 2, 2, 3, 3)
        val threeSquares = clearRegion(
            clearRegion(clearRegion(full, 0, 0, 3, 3), 5, 5, 3, 3),
            1,
            5,
            3,
            3,
        )
        val thinBand = clearRegion(full, 0, 3, 8, 2)
        val twoByThree = clearRegion(full, 1, 1, 2, 3)
        val threeByTwo = clearRegion(full, 1, 1, 3, 2)
        val wideHole = clearRegion(full, 4, 0, 4, 2)
        val empty = Board.empty(8)
        val alt = clearRegion(TestBoards.solid(9, GlassColor.SAPPHIRE), 3, 4, 3, 3)
        return listOf(
            "empty" to empty,
            "solid" to full,
            "scattered" to scattered,
            "one 3x3 hole" to oneSquare,
            "three 3x3 holes" to threeSquares,
            "thin band" to thinBand,
            "2x3 hole" to twoByThree,
            "3x2 hole" to threeByTwo,
            "wide hole" to wideHole,
            "9x9 with a 3x3 hole" to alt,
        )
    }

    @Test
    fun `every shape agrees with the reference on every board`() {
        for ((name, board) in boards()) {
            for (shape in ShapeLibrary.all) {
                val expected = referenceOrigins(board, shape)
                val actual = PlacementRules.legalOrigins(board, shape).toSet()
                assertEquals(
                    "origins differ for ${shape.id} on $name",
                    expected,
                    actual,
                )
                assertEquals(
                    "placement count differs for ${shape.id} on $name",
                    expected.size,
                    PlacementRules.placementCount(board, shape),
                )
                assertEquals(
                    "hasPlacement differs for ${shape.id} on $name",
                    expected.isNotEmpty(),
                    PlacementRules.hasPlacement(board, shape),
                )
            }
        }
    }

    @Test
    fun `the four, six and nine cell rectangles land wherever the reference says`() {
        val ids = listOf("o2", "r3x2", "r2x3", "o3")
        for ((name, board) in boards()) {
            for (id in ids) {
                val shape = ShapeLibrary.requireShape(id)
                assertEquals(
                    "six cells are not the same shape as nine",
                    referenceOrigins(board, shape).isNotEmpty(),
                    PlacementRules.hasPlacement(board, shape),
                )
                PlacementRules.legalOrigins(board, shape).forEach { origin ->
                    assertTrue(
                        "$id must be placeable at ${origin.x},${origin.y} on $name",
                        PlacementRules.canPlace(board, shape, origin.x, origin.y),
                    )
                }
            }
        }
    }

    @Test
    fun `every shape fits everywhere on an empty board`() {
        val board = Board.empty(8)
        for (shape in ShapeLibrary.all) {
            for (y in 0..8 - shape.height) {
                for (x in 0..8 - shape.width) {
                    assertTrue(
                        "${shape.id} must fit at $x,$y on an empty board",
                        PlacementRules.canPlace(board, shape, x, y),
                    )
                }
            }
        }
    }

    @Test
    fun `enough empty cells is not enough room`() {
        // A checkerboard has 32 empty cells and no two adjacent, so no shape of four or
        // more cells can fit anywhere: an empty count alone cannot decide placement.
        val board = boards().first { it.first == "scattered" }.second
        assertTrue("the fixture must have plenty of empty cells", board.emptyCount() >= 9)
        for (id in listOf("o2", "r3x2", "r2x3", "o3")) {
            assertFalse(
                "$id cannot fit in isolated cells",
                PlacementRules.hasPlacement(board, ShapeLibrary.requireShape(id)),
            )
        }
        assertTrue(
            "a single cell still fits",
            PlacementRules.hasPlacement(board, ShapeLibrary.requireShape("dot")),
        )
    }

    @Test
    fun `a shape fits its own hole and not a rotated one`() {
        val twoByThree = boards().first { it.first == "2x3 hole" }.second
        val r2x3 = ShapeLibrary.requireShape("r2x3")
        val r3x2 = ShapeLibrary.requireShape("r3x2")
        assertTrue(PlacementRules.hasPlacement(twoByThree, r2x3))
        assertFalse("a 3x2 does not fit a 2x3 hole", PlacementRules.hasPlacement(twoByThree, r3x2))
        assertNotNull(PlacementRules.nearestOrigin(twoByThree, r2x3, 1, 1, radius = 0))
    }

    @Test
    fun `a near miss snaps to the nearest legal origin within one cell`() {
        val board = boards().first { it.first == "one 3x3 hole" }.second
        val shape = ShapeLibrary.requireShape("o3")

        assertEquals(Coord(2, 2), PlacementRules.nearestOrigin(board, shape, 2, 2, radius = 1))
        assertEquals(Coord(2, 2), PlacementRules.nearestOrigin(board, shape, 3, 3, radius = 1))
        assertEquals(Coord(2, 2), PlacementRules.nearestOrigin(board, shape, 2, 3, radius = 1))
        assertNull(
            "a touch two cells away is a different intention",
            PlacementRules.nearestOrigin(board, shape, 4, 4, radius = 1),
        )
        assertNull(PlacementRules.nearestOrigin(board, shape, 2, 2, radius = -1))
    }

    @Test
    fun `a near miss is still exact when the touch is on the piece`() {
        val board = boards().first { it.first == "three 3x3 holes" }.second
        val shape = ShapeLibrary.requireShape("o3")
        assertEquals(Coord(1, 5), PlacementRules.nearestOrigin(board, shape, 1, 5, radius = 0))
        assertEquals(Coord(5, 5), PlacementRules.nearestOrigin(board, shape, 4, 4, radius = 1))
    }
}
