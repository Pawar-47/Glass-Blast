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
import com.glassblast.engine.piece.Piece
import com.glassblast.engine.piece.Placement
import com.glassblast.engine.piece.PlacementRules
import com.glassblast.engine.piece.ShapeLibrary
import com.glassblast.engine.support.TestBoards
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Game over is decided from every remaining piece, at every entry point.
 *
 * The bug this pins: a status was only resolved after a successful placement, so a session
 * entering the game — restored, resumed, or started on a painted board — could be
 * **playing** with no legal move at all. Every drop was refused by the placement rule that
 * should have ended the game, no move was applied, and no game over was ever decided. The
 * board looked playable, the piece would not land, and the game never ended.
 */
class GameOverCheckTest {

    private val engine = GameEngine()

    private fun piece(id: String, instance: Long = 1L): Piece =
        Piece(instanceId = instance, shape = ShapeLibrary.requireShape(id), color = GlassColor.RUBY)

    /** 32 empty cells in a checkerboard: plenty of room by count, none for a 2×2 block. */
    private fun scattered(size: Int = 8): Board = Board.of(
        size,
        size,
        IntArray(size * size) { index ->
            val x = index % size
            val y = index / size
            if ((x + y) % 2 == 0) 0 else Cell.of(GlassColor.CYAN).raw
        },
    )

    private fun solidWithRegion(x: Int, y: Int, w: Int, h: Int, size: Int = 8): Board {
        var board = TestBoards.solid(size, GlassColor.CYAN)
        for (dy in 0 until h) {
            for (dx in 0 until w) {
                board = board.with(x + dx, y + dy, Cell.Empty)
            }
        }
        return board
    }

    /**
     * One hole in every row and every column, so no line can complete, with a 2×2 step of
     * empty cells for a single dot and no 3×3 hole anywhere.
     */
    private fun stepBoard(size: Int = 8): Board = Board.of(
        size,
        size,
        IntArray(size * size) { index ->
            val x = index % size
            val y = index / size
            val empty = when (y) {
                0 -> x == 0
                1, 2 -> x == size - 2 || x == size - 1
                else -> x == 0
            }
            if (empty) 0 else Cell.of(GlassColor.CYAN).raw
        },
    )

    private fun sessionOf(
        board: Board,
        slots: List<Piece?>,
        config: GameConfig = GameConfig.classic(seed = 5),
        status: GameStatus = GameStatus.PLAYING,
        moves: Int = 0,
        score: Int = 0,
    ): GameSession = GameSession(
        GameState(
            config = config,
            board = board,
            slots = slots,
            status = status,
            moves = moves,
            score = score,
        ),
    )

    @Test
    fun `a paused session with a legal move resumes playing`() {
        val session = sessionOf(
            board = Board.empty(8),
            slots = listOf(piece("dot"), piece("dot", 2), piece("dot", 3)),
            status = GameStatus.PAUSED,
        )
        val checked = engine.checkStatus(session)
        assertEquals(GameStatus.PLAYING, checked.state.status)
    }

    @Test
    fun `a paused session with no legal move ends instead of freezing`() {
        val session = sessionOf(
            board = scattered(),
            slots = listOf(piece("o3")),
            status = GameStatus.PAUSED,
        )
        assertEquals(GameStatus.LOST, engine.checkStatus(session).state.status)
    }

    @Test
    fun `one unplaceable piece does not end the game while another fits`() {
        val session = sessionOf(
            board = scattered(),
            slots = listOf(piece("o3"), piece("dot", 2), null),
        )
        assertEquals(GameStatus.PLAYING, engine.checkStatus(session).state.status)
    }

    @Test
    fun `the nine piece alone on scattered space is a loss`() {
        val session = sessionOf(board = scattered(), slots = listOf(piece("o3")))
        assertEquals(GameStatus.LOST, engine.checkStatus(session).state.status)
    }

    @Test
    fun `the shape decides, not the empty count`() {
        val board = solidWithRegion(x = 1, y = 1, w = 2, h = 3)
        val fits = sessionOf(board, listOf(piece("r2x3")))
        val turned = sessionOf(board, listOf(piece("r3x2"), piece("o3", 2)))
        assertEquals(GameStatus.PLAYING, engine.checkStatus(fits).state.status)
        assertEquals(GameStatus.LOST, engine.checkStatus(turned).state.status)
    }

    @Test
    fun `the move that removes the last legal piece ends the game`() {
        // One hole in every row and every column means no line can complete; the 2×2 step
        // takes the dot and its empties are not a 3×3 hole. This tests the game-over
        // decision, not the line resolver.
        val board = stepBoard()
        val session = sessionOf(
            board = board,
            slots = listOf(piece("dot"), piece("o3", 2), piece("o3", 3)),
        )
        assertTrue(PlacementRules.canPlace(board, piece("dot").shape, 6, 1))
        val result = engine.place(session, Placement(0, 6, 1))
        assertEquals("the placement must complete no line", 0, result.totalLines)
        assertEquals(GameStatus.LOST, result.status)
        assertEquals(GameStatus.LOST, result.state.status)
        assertFalse(result.state.hasAvailableMove)
    }

    @Test
    fun `an objective keeps its win and a move limit keeps its loss`() {
        val journey = GameConfig(
            mode = GameMode.JOURNEY,
            seed = 9,
            moveLimit = 20,
            objective = Objective(ObjectiveKind.REACH_SCORE, 10),
        )
        val won = sessionOf(Board.empty(8), listOf(piece("dot")), config = journey, score = 40)
        val outOfMoves = sessionOf(
            Board.empty(8),
            listOf(piece("dot")),
            config = GameConfig(mode = GameMode.JOURNEY, seed = 9, moveLimit = 4),
            moves = 4,
        )
        assertEquals(GameStatus.WON, engine.checkStatus(won).state.status)
        assertEquals(GameStatus.LOST, engine.checkStatus(outOfMoves).state.status)
    }

    @Test
    fun `zen never loses and is given a playable dock`() {
        val zen = GameConfig.zen(seed = 11)
        val session = sessionOf(scattered(), listOf(piece("o3")), config = zen)
        val checked = engine.checkStatus(session)
        assertEquals(GameStatus.PLAYING, checked.state.status)
        assertTrue(checked.state.hasAvailableMove)
        assertEquals(3, checked.state.slots.size)
    }

    @Test
    fun `a fresh game is playable on every seed`() {
        for (seed in 1L..40L) {
            val session = engine.newGame(GameConfig.classic(seed = seed))
            assertTrue(
                "seed $seed must open with a legal move",
                session.state.hasAvailableMove,
            )
            assertEquals(GameStatus.PLAYING, session.state.status)
        }
    }

    @Test
    fun `a game that is already over is left alone`() {
        val lost = sessionOf(Board.empty(8), listOf(piece("dot")), status = GameStatus.LOST)
        val won = sessionOf(Board.empty(8), listOf(piece("dot")), status = GameStatus.WON)
        assertEquals(GameStatus.LOST, engine.checkStatus(lost).state.status)
        assertEquals(GameStatus.WON, engine.checkStatus(won).state.status)
    }
}
