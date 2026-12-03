package com.glassblast.engine

import com.glassblast.engine.core.Cell
import com.glassblast.engine.core.Coord
import com.glassblast.engine.fall.ActivePiece
import com.glassblast.engine.fall.BlockCell
import com.glassblast.engine.fall.BlockKind
import com.glassblast.engine.fall.CascadeConfig
import com.glassblast.engine.fall.CascadeEngine
import com.glassblast.engine.fall.CascadePiece
import com.glassblast.engine.fall.CascadeSpeed
import com.glassblast.engine.fall.CascadeState
import com.glassblast.engine.fall.CascadeStep
import com.glassblast.engine.fall.FallField
import com.glassblast.engine.fall.FallStatus
import com.glassblast.engine.game.Objective
import com.glassblast.engine.game.ObjectiveKind
import com.glassblast.engine.glass.GlassColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The falling engine: gravity, locking, clearing, obstacles, the void and the objective.
 *
 * Gravity is driven by elapsed time passed in by the caller, so a thousand rows of fall are
 * stepped here without sleeping, and every timing claim is exact rather than approximate.
 */
class CascadeEngineTest {

    private val engine = CascadeEngine()

    /** The four-wide bar, spawned horizontally. */
    private val bar = CascadePiece(0)

    /** The two-by-two square. */
    private val square = CascadePiece(1)

    /** The bar standing on its end; its second orientation state. */
    private val columnBar = CascadePiece(0, rotation = 1)

    private fun config(
        seed: Long = 5,
        startLevel: Int = 1,
        linesPerLevel: Int = 10,
        objective: Objective? = null,
    ): CascadeConfig = CascadeConfig(
        seed = seed,
        columns = 8,
        rows = 8,
        startLevel = startLevel,
        linesPerLevel = linesPerLevel,
        objective = objective,
    )

    private fun craft(
        field: FallField,
        active: ActivePiece?,
        config: CascadeConfig,
        queue: List<CascadePiece> = listOf(bar, square, bar),
    ): CascadeState = CascadeState(
        config = config,
        field = field,
        active = active,
        queue = queue,
        bag = emptyList(),
        rngState = config.seed,
        level = config.startLevel,
    )

    /** Paints a whole row of ruby glass, skipping the cells the caller names. */
    private fun paintRow(field: FallField, y: Int, except: Set<Int> = emptySet()): FallField {
        val updates = LinkedHashMap<Coord, Cell>()
        for (x in 0 until field.width) {
            if (x in except) continue
            updates[Coord(x, y)] = Cell.of(GlassColor.RUBY)
        }
        return field.withGlass(updates)
    }

    /**
     * Steps gravity through several small calls, because a single frame after a stall is
     * deliberately worth no more than [CascadeEngine]'s clamp.
     */
    private fun advanceMs(state: CascadeState, ms: Long): CascadeStep {
        var remaining = ms
        var current = state
        var last = CascadeStep.idle(current)
        while (remaining > 0L) {
            val slice = minOf(remaining, 200L)
            last = engine.advance(current, slice)
            current = last.state
            remaining -= slice
        }
        return last
    }

    /** A field with rows 4 to 7 ready to clear, all except the column the bar fills. */
    private fun fourRowFixture(): FallField {
        var field = FallField.empty(8)
        for (y in 4..7) field = paintRow(field, y, except = setOf(3))
        return field
    }

    // --- start and gravity --------------------------------------------------------

    @Test
    fun `a new game spawns a piece at the top with a visible queue`() {
        val state = engine.newGame(config())
        val active = state.active
        assertNotNull(active)
        assertEquals("a piece spawns on the top row", 0, active!!.y)
        assertEquals((8 - active.form.width) / 2, active.x)
        assertEquals(3, state.upcoming.size)
        assertEquals(0, state.score)
        assertEquals(1, state.level)
        assertEquals(FallStatus.PLAYING, state.status)
        assertEquals("the field starts empty", 64, state.field.vacantCount())
    }

    @Test
    fun `gravity lowers the piece one row per interval at level one`() {
        var state = engine.newGame(config())
        val startY = state.active!!.y
        val step = advanceMs(state, CascadeSpeed.intervalMs(1))
        state = step.state
        assertEquals(startY + 1, state.active!!.y)
        assertEquals(0L, state.dropAccumMs)
        assertEquals("the piece is still in flight", 0, step.locked)
    }

    @Test
    fun `a partial interval leaves the piece where it is`() {
        val state = engine.newGame(config())
        // Below the clamp, so the accumulator holds exactly what was asked for.
        val step = engine.advance(state, 150L)
        assertEquals(0, step.state.active!!.y)
        assertEquals(150L, step.state.dropAccumMs)
        assertEquals(0, step.locked)
    }

    @Test
    fun `a faster level falls sooner`() {
        val fast = engine.newGame(config(startLevel = CascadeSpeed.maxLevel))
        val interval = CascadeSpeed.intervalMs(CascadeSpeed.maxLevel)
        assertEquals(interval, fast.intervalMs)

        val stepped = engine.advance(fast, interval)
        assertEquals(1, stepped.state.active!!.y)
        assertTrue(
            "the curve must tighten with the level",
            CascadeSpeed.intervalMs(1) > CascadeSpeed.intervalMs(10),
        )
    }

    @Test
    fun `a stalled frame cannot skip a whole fall`() {
        val state = engine.newGame(config())
        val step = engine.advance(state, 60_000L)
        assertEquals("a long stall is worth one clamped frame", 200L, step.state.dropAccumMs)
        assertEquals(0, step.state.active!!.y)
    }

    // --- locking and clearing -----------------------------------------------------

    @Test
    fun `a piece locks when it can fall no further`() {
        val state = engine.newGame(config())
        val piece = state.active!!.piece
        val step = engine.hardDrop(state)
        assertEquals(1, step.locked)
        assertEquals(1, step.state.locks)
        assertEquals(piece.cellCount, step.state.field.occupiedCount())
        assertFalse("nothing clears on an empty field", step.didClear)
        assertNotNull("a fresh piece is dealt", step.state.active)
        assertEquals(0, step.state.active!!.y)
        assertEquals("the queue is kept full", 5, step.state.queue.size)
    }

    @Test
    fun `four rows clearing at once all clear and pay a multi-line bonus`() {
        val state = craft(fourRowFixture(), ActivePiece(columnBar, 3, 4), config())
        assertTrue("the fixture is not already clear", state.field.fullRows().isEmpty())

        val step = engine.hardDrop(state)

        assertEquals(4, step.clearedRows.size)
        assertEquals(4, step.state.linesCleared)
        assertEquals("the field empties completely", 0, step.state.field.occupiedCount())
        assertEquals("every cell of every row shattered", 32, step.shattered.size)
        assertEquals(1, step.awards.size)
        val award = step.awards.first()
        assertTrue(award.breakdown.total > 0)
        assertTrue(
            "the award names the multi-line bonus",
            award.breakdown.lines.any { it.label == "Multi-line" },
        )
        assertEquals(
            "the bar's own cells keep their colour",
            4,
            step.state.colorClears[GlassColor.CYAN],
        )
        assertEquals(28, step.state.colorClears[GlassColor.RUBY])
    }

    @Test
    fun `a sealed pane breaks with its row and pays for it`() {
        var field = FallField.empty(8).withBlocks(listOf(BlockCell(0, 7)))
        for (y in 4..6) field = paintRow(field, y, except = setOf(3))
        field = paintRow(field, 7, except = setOf(3, 0))

        val state = craft(field, ActivePiece(columnBar, 3, 4), config())
        val step = engine.hardDrop(state)

        assertEquals(4, step.clearedRows.size)
        assertEquals(listOf(Coord(0, 7)), step.destroyedObstacles)
        assertEquals(BlockKind.FREE, step.state.field.blockAt(0, 7))
        assertTrue(
            "the award names the sealed panes",
            step.latestAward!!.breakdown.lines.any { it.label == "Sealed panes broken" },
        )
    }

    @Test
    fun `a hard drop pays per cell for the drop and for the lock`() {
        val state = craft(FallField.empty(8), ActivePiece(bar, 0, 0), config())
        val step = engine.hardDrop(state)
        // Seven rows of drop at two points, then four cells locked at two points.
        assertEquals(14 + 8, step.state.score)
        assertEquals(8, step.latestAward!!.breakdown.total)
        assertEquals(listOf(7), step.state.field.occupiedCoords().map { it.y }.distinct())
    }

    @Test
    fun `a soft drop pays one point per row and is refused at the floor`() {
        val state = craft(FallField.empty(8), ActivePiece(bar, 0, 0), config())
        val dropped = engine.softDrop(state)
        assertTrue(dropped.accepted)
        assertEquals(1, dropped.state.active!!.y)
        assertEquals(1, dropped.state.score)

        val floor = craft(FallField.empty(8), ActivePiece(bar, 0, 7), config())
        assertFalse(engine.softDrop(floor).accepted)
    }

    // --- the void -----------------------------------------------------------------

    @Test
    fun `the void is never vacant and the ghost rests on top of it`() {
        val field = FallField.empty(8).withBlocks(
            listOf(
                BlockCell(3, 3, BlockKind.BLACK_HOLE),
                BlockCell(4, 3, BlockKind.BLACK_HOLE),
                BlockCell(3, 4, BlockKind.BLACK_HOLE),
                BlockCell(4, 4, BlockKind.BLACK_HOLE),
            ),
        )
        assertFalse(field.isVacant(3, 3))
        assertEquals(BlockKind.BLACK_HOLE, field.blockAt(3, 3))

        val direct = engine.landingOf(field, ActivePiece(square, 3, 0))
        assertEquals("the square rests on the void", 1, direct.y)

        val state = craft(field, ActivePiece(square, 1, 2), config())
        val pushed = engine.move(state, 1)
        assertFalse("a piece may not be pushed into the void", pushed.accepted)
        assertEquals(1, pushed.state.active!!.x)
    }

    // --- rotation -----------------------------------------------------------------

    @Test
    fun `rotation turns the piece into its next orientation`() {
        val state = craft(FallField.empty(8), ActivePiece(bar, 0, 0), config())
        val turned = engine.rotate(state)
        assertTrue(turned.accepted)
        assertEquals(1, turned.state.active!!.piece.rotation)
        assertEquals(1, turned.state.active!!.form.width)
        assertEquals(4, turned.state.active!!.form.height)
    }

    @Test
    fun `rotation kicks sideways when the wall is sealed`() {
        val field = FallField.empty(8).withBlocks(listOf(BlockCell(0, 1)))
        val state = craft(field, ActivePiece(bar, 0, 0), config())
        val turned = engine.rotate(state)
        assertTrue(turned.accepted)
        assertEquals("the kick moves the piece clear of the pane", 1, turned.state.active!!.x)
    }

    @Test
    fun `rotation is refused rather than overlapping`() {
        // Rows 1 to 3 are solid, so no orientation of a vertical bar has anywhere to go.
        var field = FallField.empty(8)
        for (y in 1..3) field = paintRow(field, y)
        val state = craft(field, ActivePiece(bar, 0, 0), config())
        val turned = engine.rotate(state)
        assertFalse(turned.accepted)
        assertEquals("a refused rotation changes nothing", 0, turned.state.active!!.piece.rotation)
    }

    // --- moving -------------------------------------------------------------------

    @Test
    fun `moving is refused at the walls and accepted in between`() {
        val state = craft(FallField.empty(8), ActivePiece(square, 0, 0), config())
        assertFalse(engine.move(state, -1).accepted)

        var current = state
        var accepted = 0
        repeat(10) {
            val input = engine.move(current, 1)
            if (input.accepted) {
                accepted++
                current = input.state
            }
        }
        assertEquals("a two-wide piece reaches column six", 6, accepted)
        assertEquals(6, current.active!!.x)
        assertFalse(engine.move(current, 1).accepted)
    }

    // --- the ghost ----------------------------------------------------------------

    @Test
    fun `the ghost names where the piece will rest and which row will clear`() {
        var field = paintRow(FallField.empty(8), 7, except = setOf(3))
        field = paintRow(field, 0, except = setOf(3))
        field = paintRow(field, 1, except = setOf(3))
        field = paintRow(field, 2, except = setOf(3))

        val state = craft(field, ActivePiece(columnBar, 3, 0), config())
        val ghost = engine.ghost(state)
        assertNotNull(ghost)
        assertEquals(4, ghost!!.y)
        assertEquals(listOf(7), engine.rowsAtLanding(state))
    }

    // --- status -------------------------------------------------------------------

    @Test
    fun `a spawn that cannot happen ends the run`() {
        // Every second column is sealed across the top two rows, so no square has a column
        // pair to appear in — and no row is complete, so nothing clears first.
        var field = FallField.empty(8)
        val sealed = LinkedHashMap<Coord, Cell>()
        for (y in 0..1) {
            for (x in 0 until 8 step 2) sealed[Coord(x, y)] = Cell.of(GlassColor.RUBY)
        }
        field = field.withGlass(sealed)

        val state = craft(
            field = field,
            active = ActivePiece(square, 0, 6),
            config = config(),
            queue = listOf(square, square, square),
        )

        val step = engine.hardDrop(state)

        assertEquals(FallStatus.LOST, step.state.status)
        assertFalse(step.state.isPlaying)
        assertNull("no piece could appear, so none is drawn", step.state.active)
    }

    @Test
    fun `a piece that cannot appear in the centre appears beside it`() {
        // The centre column is void in the spawn band; the piece must appear beside it
        // rather than end the run, which is what makes a central void a cost.
        val field = FallField.empty(8).withBlocks(
            listOf(
                BlockCell(3, 0, BlockKind.BLACK_HOLE),
                BlockCell(3, 1, BlockKind.BLACK_HOLE),
            ),
        )
        val x = engine.spawnColumn(field, square.form)
        assertNotNull(x)
        assertEquals("the nearest free column, right of the void", 4, x)
        for (offset in square.form.offsets) {
            assertTrue(field.isVacant(x!! + offset.dx, offset.dy))
        }
    }

    @Test
    fun `a completed objective wins the level`() {
        var field = FallField.empty(8)
        for (y in 4..6) field = paintRow(field, y, except = setOf(3))
        field = paintRow(field, 7, except = setOf(3))

        val state = craft(
            field = field,
            active = ActivePiece(columnBar, 3, 4),
            config = config(objective = Objective(ObjectiveKind.CLEAR_LINES, 1)),
        )
        val step = engine.hardDrop(state)

        assertEquals(FallStatus.WON, step.state.status)
        assertTrue(step.state.score > 0)
    }

    @Test
    fun `the level rises as lines accumulate and the fall speeds up`() {
        val state = craft(
            field = fourRowFixture(),
            active = ActivePiece(columnBar, 3, 4),
            config = config(linesPerLevel = 2),
        )
        val step = engine.hardDrop(state)

        assertEquals("four lines at two per level gain two", 3, step.state.level)
        assertTrue(step.levelUp)
        assertTrue(step.state.intervalMs < CascadeSpeed.intervalMs(1))
    }

    @Test
    fun `pause freezes gravity and resume restarts it`() {
        var state = engine.newGame(config())
        state = engine.pause(state)
        assertEquals(FallStatus.PAUSED, state.status)

        val frozen = engine.advance(state, 5_000L)
        assertSame("a paused game is not advanced", state, frozen.state)
        assertEquals(0L, frozen.state.dropAccumMs)

        state = engine.resume(frozen.state)
        assertTrue(state.isPlaying)
        assertEquals(1, advanceMs(state, CascadeSpeed.intervalMs(1)).state.active!!.y)
    }

    @Test
    fun `nothing happens once the run is over`() {
        val state = engine.newGame(config()).withStatus(FallStatus.LOST)
        assertSame(state, engine.advance(state, 5_000L).state)
        assertFalse(engine.move(state, 1).accepted)
        assertFalse(engine.rotate(state).accepted)
        assertEquals(0, engine.hardDrop(state).locked)
    }

    // --- determinism --------------------------------------------------------------

    @Test
    fun `the same seed plays the same game`() {
        fun play(seed: Long): CascadeState {
            var state = engine.newGame(config(seed = seed))
            repeat(30) {
                if (!state.isPlaying) return state
                state = engine.hardDrop(state).state
            }
            return state
        }
        assertEquals(play(31L), play(31L))
        assertTrue("thirty pieces must score", play(31L).score > 0)
    }
}
