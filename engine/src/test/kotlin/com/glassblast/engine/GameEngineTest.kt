package com.glassblast.engine

import com.glassblast.engine.core.Board
import com.glassblast.engine.core.Cell
import com.glassblast.engine.game.GameConfig
import com.glassblast.engine.game.GameEngine
import com.glassblast.engine.game.GameMode
import com.glassblast.engine.game.GameSession
import com.glassblast.engine.game.GameState
import com.glassblast.engine.game.GameStatus
import com.glassblast.engine.game.Objective
import com.glassblast.engine.game.ObjectiveKind
import com.glassblast.engine.glass.GlassColor
import com.glassblast.engine.glass.GlassMaterial
import com.glassblast.engine.piece.Piece
import com.glassblast.engine.piece.Placement
import com.glassblast.engine.piece.PlacementRules
import com.glassblast.engine.piece.ShapeLibrary
import com.glassblast.engine.solver.Solver
import com.glassblast.engine.support.TestBoards
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Turn progression, undo, game over and the frosted-glass rule, driven through the engine. */
class GameEngineTest {

    private val engine = GameEngine()

    private fun dot(color: GlassColor = GlassColor.RUBY): Piece =
        Piece(instanceId = 99, shape = ShapeLibrary.requireShape("dot"), color = color)

    private fun twoBar(color: GlassColor = GlassColor.SAPPHIRE): Piece =
        Piece(instanceId = 100, shape = ShapeLibrary.requireShape("i2h"), color = color)

    private fun craft(
        board: Board,
        slots: List<Piece?>,
        config: GameConfig,
    ): GameSession = GameSession(GameState(config = config, board = board, slots = slots))

    // --- start -------------------------------------------------------------------

    @Test
    fun `a new game deals three pieces and starts clean`() {
        val session = engine.newGame(GameConfig.classic(seed = 42))
        assertEquals(3, session.state.slots.size)
        assertTrue(session.state.slots.all { it != null })
        assertEquals(0, session.state.score)
        assertEquals(0, session.state.moves)
        assertEquals(GameStatus.PLAYING, session.state.status)
        assertFalse(session.canUndo)
        assertEquals(64, session.state.board.emptyCount())
    }

    @Test
    fun `the same seed produces the same opening deal`() {
        val first = engine.newGame(GameConfig.classic(seed = 7))
        val second = engine.newGame(GameConfig.classic(seed = 7))
        assertEquals(first.state.slots, second.state.slots)
    }

    @Test
    fun `different seeds produce different deals across a sample`() {
        val shapes = (1..20).map { seed ->
            engine.newGame(GameConfig.classic(seed = seed.toLong()))
                .state.slots.mapNotNull { it?.shape?.id }
        }
        assertTrue("deals must not all be identical", shapes.toSet().size > 1)
    }

    // --- turn progression --------------------------------------------------------

    @Test
    fun `placing consumes exactly one dock slot`() {
        val session = engine.newGame(GameConfig.classic(seed = 11))
        val piece = session.state.slots.first { it != null }!!
        val placement = PlacementRules.firstPlacement(session.state.board, piece, 0)!!

        val result = engine.place(session, placement)

        assertNull(result.state.slots[0])
        assertNotNull(result.state.slots[1])
        assertEquals(1, result.state.moves)
        assertEquals(2, result.state.availablePieces.size)
    }

    @Test
    fun `the dock refills only after all three pieces are used`() {
        var session = engine.newGame(GameConfig.classic(seed = 21))
        var refills = 0

        repeat(3) {
            val slot = session.state.slots.indexOfFirst { it != null }
            val piece = session.state.slots[slot]!!
            val placement = PlacementRules.firstPlacement(session.state.board, piece, slot)!!
            val before = session.state.availablePieces.size
            val result = engine.place(session, placement)
            session = result.session
            if (before == 1) {
                assertEquals("a full dock is dealt again", 3, session.state.availablePieces.size)
                refills++
            } else {
                assertEquals(before - 1, session.state.availablePieces.size)
            }
        }
        assertEquals(1, refills)
        assertEquals(3, session.state.moves)
    }

    @Test
    fun `the piece sequence continues across a save boundary`() {
        val config = GameConfig.classic(seed = 33)
        var session = engine.newGame(config)
        // Use all three pieces so a new set is dealt from the saved RNG state.
        repeat(3) {
            val slot = session.state.slots.indexOfFirst { it != null }
            val placement = PlacementRules.firstPlacement(
                session.state.board,
                session.state.slots[slot]!!,
                slot,
            )!!
            session = engine.place(session, placement).session
        }
        val encoded = com.glassblast.engine.save.StateCodec.encode(session)
        val restored = com.glassblast.engine.save.StateCodec.decode(encoded)
        assertEquals(session.state.slots, restored.state.slots)
        assertEquals(session.state.rngState, restored.state.rngState)
    }

    @Test
    fun `an illegal placement is rejected rather than corrupting the board`() {
        val session = engine.newGame(GameConfig.classic(seed = 5))
        var board = session.state.board
        board = TestBoards.paint(board, 0, 0, GlassColor.RUBY)
        val crafted = session.copy(state = session.state.copy(board = board))
        val dotPiece = dot()
        val craftedWithDot = crafted.copy(state = crafted.state.copy(slots = listOf(dotPiece, twoBar(), twoBar())))

        val rejected = runCatching { engine.place(craftedWithDot, Placement(0, 0, 0)) }.isFailure
        assertTrue("placing onto an occupied cell must fail", rejected)
    }

    // --- undo --------------------------------------------------------------------

    @Test
    fun `undo restores the exact previous position`() {
        var session = engine.newGame(GameConfig.classic(seed = 15))
        val before = session.state

        val piece = session.state.slots[0]!!
        val placement = PlacementRules.firstPlacement(session.state.board, piece, 0)!!
        session = engine.place(session, placement).session
        assertTrue(session.canUndo)

        val restored = engine.undo(session)
        assertNotNull(restored)
        assertEquals("board", before.board, restored!!.state.board)
        assertEquals("dock", before.slots, restored.state.slots)
        assertEquals("score", before.score, restored.state.score)
        assertEquals("moves", before.moves, restored.state.moves)
        assertEquals("combo", before.combo, restored.state.combo)
        assertEquals("rng", before.rngState, restored.state.rngState)
    }

    @Test
    fun `undo spends a credit and cannot go below zero`() {
        var session = engine.newGame(GameConfig.classic(seed = 16).copy(undosAllowed = 1))
        val piece = session.state.slots[0]!!
        session = engine.place(
            session,
            PlacementRules.firstPlacement(session.state.board, piece, 0)!!,
        ).session
        assertEquals(1, session.state.undosLeft)

        val once = engine.undo(session)!!
        assertEquals(0, once.state.undosLeft)

        val second = engine.place(
            once,
            PlacementRules.firstPlacement(
                once.state.board,
                once.state.slots.first { it != null }!!,
                once.state.slots.indexOfFirst { it != null },
            )!!,
        ).session
        assertNull("no credits left", engine.undo(second))
    }

    @Test
    fun `undo cannot be used to score twice`() {
        var session = engine.newGame(GameConfig.classic(seed = 17))
        val config = session.state.config
        var board = TestBoards.paintRow(Board.empty(config.boardSize), 0, GlassColor.RUBY)
        board = TestBoards.withHole(board, 0, 0)
        val happyDot = dot()
        session = craft(board, listOf(happyDot, twoBar(), twoBar()), config)

        val first = engine.place(session, Placement(0, 0, 0))
        assertTrue("the row should clear", first.didClear)
        val scoreAfterFirst = first.state.score
        assertTrue(scoreAfterFirst > 0)

        val undone = engine.undo(first.session)!!
        assertEquals(0, undone.state.score)

        val replay = engine.place(undone, Placement(0, 0, 0))
        assertEquals("the same move scores the same", scoreAfterFirst, replay.state.score)
    }

    // --- game over ---------------------------------------------------------------

    @Test
    fun `a board with only scattered single holes has no move for a two cell piece`() {
        var board = TestBoards.solid(8, GlassColor.SAPPHIRE)
        board = TestBoards.withHole(board, 1, 1)
        board = TestBoards.withHole(board, 3, 3)
        board = TestBoards.withHole(board, 5, 5)

        val config = GameConfig.classic(seed = 1)
        val state = GameState(
            config = config,
            board = board,
            slots = listOf(twoBar(), twoBar(), twoBar()),
        )
        assertFalse(state.hasAvailableMove)
        assertTrue(
            "a single cell still fits",
            GameState(config = config, board = board, slots = listOf(dot(), dot(), dot())).hasAvailableMove,
        )
    }

    @Test
    fun `the game is lost only when no remaining piece fits anywhere`() {
        // An interlocked board: glass on every cell of even parity, so each empty cell has
        // filled orthogonal neighbours. No two-cell piece fits anywhere, and no row or column
        // can ever be complete.
        //
        // This fixture matters. "A solid board with a few holes" is not a game-over position
        // at all: it is itself full of completed lines (5 rows and 6 columns in an 8x8 with
        // three holes), so the position resolves before the move is even judged and the board
        // reopens. An earlier version of this test used exactly that and could never pass.
        var board = Board.empty(8)
        for (y in 0 until 8) {
            for (x in 0 until 8) {
                if ((x + y) % 2 == 0) {
                    board = TestBoards.paint(board, x, y, GlassColor.SAPPHIRE)
                }
            }
        }
        val config = GameConfig.classic(seed = 4)

        val session = craft(board, listOf(dot(), twoBar(), twoBar()), config)
        val result = engine.place(session, Placement(0, 1, 0))

        assertEquals("no line may complete from this placement", 0, result.totalLines)
        assertEquals(GameStatus.LOST, result.status)
        assertEquals(GameStatus.LOST, result.state.status)
    }

    @Test
    fun `one unplaceable piece does not end the game while another fits`() {
        var board = TestBoards.solid(8, GlassColor.SAPPHIRE)
        board = TestBoards.withHole(board, 1, 1)
        val config = GameConfig.classic(seed = 6)
        val state = GameState(
            config = config,
            board = board,
            slots = listOf(twoBar(), dot(), twoBar()),
        )
        assertTrue("the single cell can still go down", state.hasAvailableMove)
    }

    @Test
    fun `a move that completes a score objective wins even with moves left`() {
        val config = GameConfig(
            mode = GameMode.JOURNEY,
            seed = 8,
            moveLimit = 20,
            objective = Objective(ObjectiveKind.REACH_SCORE, 1),
        )
        var session = engine.newGame(config)
        val slot = session.state.slots.indexOfFirst { it != null }
        val placement = PlacementRules.firstPlacement(
            session.state.board,
            session.state.slots[slot]!!,
            slot,
        )!!
        val result = engine.place(session, placement)
        assertEquals(GameStatus.WON, result.status)
        assertTrue(result.state.score >= 1)
    }

    @Test
    fun `running out of moves loses a level`() {
        val config = GameConfig(
            mode = GameMode.JOURNEY,
            seed = 9,
            moveLimit = 1,
            objective = Objective(ObjectiveKind.REACH_SCORE, 1_000_000),
        )
        var session = engine.newGame(config)
        val slot = session.state.slots.indexOfFirst { it != null }
        val placement = PlacementRules.firstPlacement(
            session.state.board,
            session.state.slots[slot]!!,
            slot,
        )!!
        val result = engine.place(session, placement)
        assertEquals(GameStatus.LOST, result.status)
        assertEquals(0, result.state.moveLimitRemaining)
    }

    // --- frosted glass -----------------------------------------------------------

    @Test
    fun `frosted glass beside a placement thaws into clear glass`() {
        val config = GameConfig.classic(seed = 12)
        var board = Board.empty(8)
        board = TestBoards.paint(board, 1, 0, GlassColor.CYAN, GlassMaterial.FROSTED)
        val session = craft(board, listOf(dot(GlassColor.EMERALD), twoBar(), twoBar()), config)

        val result = engine.place(session, Placement(0, 0, 0))
        val thawed = result.state.board.cellAt(1, 0)

        assertFalse(thawed.isEmpty)
        assertEquals(GlassMaterial.NORMAL, thawed.material)
        assertEquals("the colour is unchanged", GlassColor.CYAN, thawed.color)
        assertEquals(1, result.thawedCells.size)
    }

    @Test
    fun `frosted glass two cells away does not thaw`() {
        val config = GameConfig.classic(seed = 13)
        var board = Board.empty(8)
        board = TestBoards.paint(board, 3, 0, GlassColor.CYAN, GlassMaterial.FROSTED)
        val session = craft(board, listOf(dot(GlassColor.EMERALD), twoBar(), twoBar()), config)

        val result = engine.place(session, Placement(0, 0, 0))
        assertEquals(GlassMaterial.FROSTED, result.state.board.cellAt(3, 0).material)
        assertTrue(result.thawedCells.isEmpty())
    }

    // --- assistance --------------------------------------------------------------

    @Test
    fun `a hint always names a legal placement`() {
        val session = engine.newGame(GameConfig.classic(seed = 19))
        val hint = engine.hint(session)
        assertNotNull(hint)
        val piece = session.state.slots[hint!!.slot]!!
        assertTrue(PlacementRules.canPlace(session.state.board, piece.shape, hint.x, hint.y))
    }

    @Test
    fun `the solver agrees with the rules about being stuck`() {
        var board = TestBoards.solid(8)
        board = TestBoards.withHole(board, 2, 2)
        val slots = listOf<Piece?>(twoBar(), twoBar(), twoBar())
        assertFalse(Solver.hasAnyMove(board, slots))
        assertEquals(0, Solver.totalPlacementCount(board, slots))
        assertNull(Solver.firstMove(board, slots))
    }
}
