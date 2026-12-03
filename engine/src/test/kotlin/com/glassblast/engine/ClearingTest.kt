package com.glassblast.engine

import com.glassblast.engine.core.Cell
import com.glassblast.engine.glass.GlassColor
import com.glassblast.engine.glass.GlassMaterial
import com.glassblast.engine.rules.ResolveRules
import com.glassblast.engine.rules.Resolver
import com.glassblast.engine.rules.Scoring
import com.glassblast.engine.rules.ScoringConfig
import com.glassblast.engine.support.TestBoards
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Clearing, specials and chain reactions.
 *
 * Every expectation here is a hand-worked result of the documented order in [Resolver], not
 * a recorded snapshot, so a deliberate rule change shows up as a readable failure.
 */
class ClearingTest {

    // --- line clearing -----------------------------------------------------------

    @Test
    fun `a single horizontal line clears exactly that row`() {
        val board = TestBoards.paintRow(TestBoards.empty(), y = 3, color = GlassColor.RUBY)
        val result = Resolver.resolve(board)

        assertEquals(listOf(3), result.rowsCleared)
        assertTrue(result.columnsCleared.isEmpty())
        assertEquals(8, result.shatteredCount)
        assertEquals(0, result.board.occupiedCount())
    }

    @Test
    fun `a single vertical line clears exactly that column`() {
        val board = TestBoards.paintColumn(TestBoards.empty(), x = 2, color = GlassColor.EMERALD)
        val result = Resolver.resolve(board)

        assertEquals(listOf(2), result.columnsCleared)
        assertTrue(result.rowsCleared.isEmpty())
        assertEquals(8, result.shatteredCount)
        assertEquals(0, result.board.occupiedCount())
    }

    @Test
    fun `two horizontal lines clear together`() {
        var board = TestBoards.paintRow(TestBoards.empty(), 2, GlassColor.SAPPHIRE)
        board = TestBoards.paintRow(board, 5, GlassColor.AMBER)
        val result = Resolver.resolve(board)

        assertEquals(listOf(2, 5), result.rowsCleared)
        assertEquals(2, result.totalLines)
        assertEquals(16, result.shatteredCount)
        assertEquals(0, result.board.occupiedCount())
    }

    @Test
    fun `simultaneous horizontal and vertical clears both count and share a cell`() {
        var board = TestBoards.empty()
        // Row 3 and column 3 are both full except the crossing cell at (3,3).
        for (x in 0 until 8) if (x != 3) board = TestBoards.paint(board, x, 3, GlassColor.CYAN)
        for (y in 0 until 8) if (y != 3) board = TestBoards.paint(board, 3, y, GlassColor.CYAN)
        board = TestBoards.paint(board, 3, 3, GlassColor.CYAN)

        val result = Resolver.resolve(board)
        assertEquals(2, result.totalLines)
        assertEquals("8 + 8 - 1 shared cell", 15, result.shatteredCount)
        assertEquals(0, result.board.occupiedCount())
    }

    @Test
    fun `lines that are not complete are left alone`() {
        var board = TestBoards.empty()
        for (x in 0 until 7) board = TestBoards.paint(board, x, 3, GlassColor.RUBY)
        val result = Resolver.resolve(board)

        assertFalse(result.didClear)
        assertEquals(7, result.board.occupiedCount())
    }

    // --- special materials -------------------------------------------------------

    @Test
    fun `reinforced glass holds the first clear and loses its frame`() {
        var board = TestBoards.paintRow(TestBoards.empty(), 3, GlassColor.SAPPHIRE)
        board = TestBoards.paint(board, 3, 3, GlassColor.SAPPHIRE, GlassMaterial.REINFORCED)

        val result = Resolver.resolve(board)

        val survivor = result.board.cellAt(3, 3)
        assertFalse("reinforced glass survives one clear", survivor.isEmpty)
        assertEquals(GlassMaterial.NORMAL, survivor.material)
        assertEquals(1, result.reinforcedHolds)
        assertEquals("only the other seven cells shattered", 7, result.shatteredCount)
    }

    @Test
    fun `a stripped cell breaks on the next clear through it`() {
        var board = TestBoards.paintRow(TestBoards.empty(), 3, GlassColor.SAPPHIRE)
        board = TestBoards.paint(board, 3, 3, GlassColor.SAPPHIRE, GlassMaterial.REINFORCED)
        val afterFirst = Resolver.resolve(board).board

        assertFalse("it must still be there after one clear", afterFirst.cellAt(3, 3).isEmpty)

        var second = afterFirst
        for (x in 0 until 8) {
            if (x != 3) second = TestBoards.paint(second, x, 3, GlassColor.SAPPHIRE)
        }
        val result = Resolver.resolve(second)

        assertTrue("the stripped cell breaks the second time", result.board.cellAt(3, 3).isEmpty)
        assertEquals(8, result.shatteredCount)
        assertEquals(0, result.reinforcedHolds)
    }

    @Test
    fun `prism glass shatters every block of its own colour`() {
        var board = TestBoards.empty()
        for (x in 0 until 8) board = TestBoards.paint(board, x, 3, GlassColor.SAPPHIRE)
        board = TestBoards.paint(board, 3, 3, GlassColor.RUBY, GlassMaterial.PRISM)
        board = TestBoards.paint(board, 0, 0, GlassColor.RUBY)
        board = TestBoards.paint(board, 7, 7, GlassColor.RUBY)

        val result = Resolver.resolve(board)

        assertEquals(1, result.prismActivations)
        assertTrue("ruby at the corner shatters with the prism", result.board.cellAt(0, 0).isEmpty)
        assertTrue("ruby at the far corner shatters too", result.board.cellAt(7, 7).isEmpty)
        assertEquals(0, result.board.occupiedCount())
    }

    @Test
    fun `prism glass leaves other colours alone when outside the cleared lines`() {
        var board = TestBoards.empty()
        for (x in 0 until 8) board = TestBoards.paint(board, x, 3, GlassColor.SAPPHIRE)
        board = TestBoards.paint(board, 3, 3, GlassColor.RUBY, GlassMaterial.PRISM)
        board = TestBoards.paint(board, 0, 0, GlassColor.EMERALD)

        val result = Resolver.resolve(board)
        assertFalse("emerald is untouched", result.board.cellAt(0, 0).isEmpty)
    }

    @Test
    fun `explosive glass takes its three by three neighbourhood`() {
        var board = TestBoards.empty()
        for (x in 0 until 8) board = TestBoards.paint(board, x, 3, GlassColor.SAPPHIRE)
        board = TestBoards.paint(board, 3, 3, GlassColor.AMBER, GlassMaterial.EXPLOSIVE)
        board = TestBoards.paint(board, 2, 2, GlassColor.EMERALD)

        val result = Resolver.resolve(board)

        assertEquals(1, result.explosiveActivations)
        assertTrue("the emerald inside the blast is gone", result.board.cellAt(2, 2).isEmpty)
        assertEquals(0, result.board.occupiedCount())
    }

    @Test
    fun `chain reactions always terminate and never lose a cell`() {
        var board = TestBoards.empty()
        for (y in 0 until 8) {
            for (x in 0 until 8) {
                if ((x + y) % 2 == 0) {
                    board = TestBoards.paint(board, x, y, GlassColor.EMERALD, GlassMaterial.NORMAL, cracks = 1)
                }
            }
        }
        board = TestBoards.paintRow(board, 0, GlassColor.SAPPHIRE)
        val occupiedBefore = board.occupiedCount()

        val result = Resolver.resolve(board, ResolveRules(maxWaves = 12))

        assertTrue("the wave cap must hold", result.waves <= 12)
        assertEquals(
            "shattered cells plus survivors must equal the starting position",
            occupiedBefore,
            result.shatteredCount + result.board.occupiedCount(),
        )
    }

    @Test
    fun `a fresh neighbour only cracks and survives the wave`() {
        var board = TestBoards.paintRow(TestBoards.empty(), 3, GlassColor.SAPPHIRE)
        board = TestBoards.paint(board, 0, 2, GlassColor.CYAN)

        val result = Resolver.resolve(board)

        val neighbour = result.board.cellAt(0, 2)
        assertFalse("an uncracked neighbour survives", neighbour.isEmpty)
        assertEquals("it gains one crack", 1, neighbour.crackLevel)
        assertEquals(0, result.resonanceBreaks)
    }

    @Test
    fun `a quake cracks neighbours and a cell at full crack shatters the next wave`() {
        var board = TestBoards.paintRow(TestBoards.empty(), 3, GlassColor.SAPPHIRE)
        board = TestBoards.paint(board, 0, 2, GlassColor.CYAN, GlassMaterial.NORMAL, cracks = 1)

        val result = Resolver.resolve(board)

        assertTrue("the pre-cracked neighbour quaked to pieces", result.board.cellAt(0, 2).isEmpty)
        assertEquals(1, result.resonanceBreaks)
        assertTrue("the chain ran for more than one wave", result.waves >= 2)
    }

    @Test
    fun `resonance can be switched off by raising the threshold`() {
        var board = TestBoards.paintRow(TestBoards.empty(), 3, GlassColor.SAPPHIRE)
        board = TestBoards.paint(board, 0, 2, GlassColor.CYAN, GlassMaterial.NORMAL, cracks = 1)

        val result = Resolver.resolve(board, ResolveRules(resonanceCellThreshold = 100))

        assertEquals(0, result.resonanceBreaks)
        assertEquals(1, result.waves)
        assertFalse(result.board.cellAt(0, 2).isEmpty)
    }

    // --- chain reactions ---------------------------------------------------------

    @Test
    fun `every cell that left the board is accounted for and nothing else changed`() {
        var board = TestBoards.empty()
        for (y in 0 until 8) {
            for (x in 0 until 8) {
                if ((x * 3 + y * 5) % 7 < 3) {
                    board = TestBoards.paint(board, x, y, GlassColor.all[(x + y) % GlassColor.all.size])
                }
            }
        }
        board = TestBoards.paintRow(board, 0, GlassColor.SAPPHIRE)
        val occupiedBefore = board.occupiedCount()

        val result = Resolver.resolve(board)

        assertEquals(
            "shattered cells + survivors must equal the position we started from",
            occupiedBefore,
            result.shatteredCount + result.board.occupiedCount(),
        )
        assertEquals(1, result.rowsCleared.size)
    }

    // --- scoring -----------------------------------------------------------------

    @Test
    fun `scoring for a single line is the documented formula`() {
        var board = TestBoards.empty()
        for (x in 1 until 8) board = TestBoards.paint(board, x, 3, GlassColor.RUBY)
        board = TestBoards.paint(board, 0, 3, GlassColor.RUBY)

        val resolution = Resolver.resolve(board)
        val breakdown = Scoring.evaluate(
            placedCells = 1,
            resolution = resolution,
            comboAfterClear = 1,
            boardEmptyAfter = resolution.board.occupiedCount() == 0,
        )

        // 1 placed cell (1) + 8 shattered cells (80) + one line (100) + board cleared (500)
        assertEquals(681, breakdown.total)
        assertEquals(500, breakdown.lines.first { it.label == "Board cleared" }.points)
    }

    @Test
    fun `multi line bonus grows super linearly`() {
        val config = ScoringConfig()
        assertEquals(0, Scoring.multiLineBonus(1, config))
        assertEquals(60, Scoring.multiLineBonus(2, config))
        assertEquals(180, Scoring.multiLineBonus(3, config))
        assertEquals(400, Scoring.multiLineBonus(4, config))
        assertTrue(Scoring.multiLineBonus(6, config) > Scoring.multiLineBonus(5, config))
    }

    @Test
    fun `combo bonus is capped`() {
        val resolution = Resolver.resolve(TestBoards.empty())
        val lowCombo = Scoring.evaluate(0, resolution, comboAfterClear = 3, boardEmptyAfter = false)
        val highCombo = Scoring.evaluate(0, resolution, comboAfterClear = 50, boardEmptyAfter = false)
        val capped = Scoring.evaluate(0, resolution, comboAfterClear = 60, boardEmptyAfter = false)
        assertTrue(lowCombo.total > 0)
        assertEquals("combo bonus stops growing at the cap", highCombo.total, capped.total)
    }
}
