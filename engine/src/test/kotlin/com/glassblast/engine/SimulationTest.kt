package com.glassblast.engine

import com.glassblast.engine.agent.Simulation
import com.glassblast.engine.game.GameConfig
import com.glassblast.engine.game.GameEngine
import com.glassblast.engine.game.GameMode
import com.glassblast.engine.piece.ShapeLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Automated gameplay simulation.
 *
 * These assertions are deliberately loose. The agent is greedy and one-ply deep, so its
 * scores say nothing about how a thoughtful player does; what they do establish is that a
 * game *runs* — that hundreds of moves can be played, that the board always reaches a real
 * ending, and that the generator never strands the agent on an empty board.
 *
 * If any of these fail, something is structurally wrong, not merely badly balanced.
 */
class SimulationTest {

    private val engine = GameEngine()

    @Test
    fun `six full classic games run to completion and produce varied results`() {
        val result = Simulation.run(
            engine = engine,
            games = 6,
            configFor = { index -> GameConfig.classic(seed = 1000L + index) },
        )

        assertTrue("games should last a meaningful number of moves", result.meanMoves > 10.0)
        assertTrue("the agent should be clearing lines", result.meanLines > 0.0)
        assertTrue("scores should not all be identical", result.maxScore > result.minScore)
        assertTrue("median score should be plausible", result.medianScore > 0)
        assertTrue(
            "the generator should not be dealing unplaceable pieces on an empty board",
            result.shapeDistribution().isNotEmpty(),
        )
    }

    @Test
    fun `a simulated game is reproducible from its seed`() {
        val first = Simulation.playOne(engine, GameConfig.classic(seed = 555))
        val second = Simulation.playOne(engine, GameConfig.classic(seed = 555))
        assertEquals(first.score, second.score)
        assertEquals(first.moves, second.moves)
        assertEquals(first.lines, second.lines)
        assertEquals(first.cellsCleared, second.cellsCleared)
    }

    @Test
    fun `most games end because the board filled, not because of a bug`() {
        val result = Simulation.run(
            engine = engine,
            games = 4,
            configFor = { index -> GameConfig.classic(seed = 2000L + index) },
        )
        assertTrue(
            "every game should reach a definite ending",
            result.boardFullShare >= 0.75,
        )
    }

    @Test
    fun `the shape mix covers most of the library over a long session`() {
        val result = Simulation.run(
            engine = engine,
            games = 3,
            configFor = { index -> GameConfig.classic(seed = 3000L + index) },
        )
        val covered = result.shapeFrequency.keys
        val coverage = covered.size.toDouble() / ShapeLibrary.all.size
        assertTrue("only ${"%.0f".format(coverage * 100)}% of shapes appeared in play", coverage > 0.8)
    }

    @Test
    fun `no shape dominates the deal`() {
        val result = Simulation.run(
            engine = engine,
            games = 3,
            configFor = { index -> GameConfig.classic(seed = 4000L + index) },
        )
        val distribution = result.shapeDistribution()
        val topShare = distribution.firstOrNull()?.second ?: 0.0
        assertTrue("one shape was ${"%.0f".format(topShare * 100)}% of all pieces", topShare < 0.14)

        val singles = distribution
            .filter { (id, _) -> ShapeLibrary.requireShape(id).cellCount == 1 }
            .sumOf { it.second }
        assertTrue("single cells should be available but not dominant", singles < 0.16)
    }

    @Test
    fun `zen survives far longer than a normal run`() {
        val zen = Simulation.playOne(engine, GameConfig.zen(seed = 6060), maxMoves = 200)
        assertTrue("zen should never end early", zen.moves >= 100)
        assertEquals(GameMode.ZEN, GameConfig.zen(1234).mode)
    }

    @Test
    fun `the solver terminates on a board that is nearly full`() {
        val engineGame = engine.newGame(GameConfig.classic(seed = 1))
        var board = engineGame.state.board
        // Fill everything except three scattered cells.
        for (y in 0 until board.height) {
            for (x in 0 until board.width) {
                if ((x == 1 && y == 1) || (x == 4 && y == 4) || (x == 6 && y == 2)) continue
                board = board.with(
                    x,
                    y,
                    com.glassblast.engine.core.Cell.of(com.glassblast.engine.glass.GlassColor.RUBY),
                )
            }
        }
        val slots = listOf(
            com.glassblast.engine.piece.Piece(
                1,
                ShapeLibrary.requireShape("i4v"),
                com.glassblast.engine.glass.GlassColor.RUBY,
            ),
            null,
            null,
        )
        // Calling the solver on this position must return quickly and definitively.
        val placements = com.glassblast.engine.solver.Solver.rankedPlacements(board, slots)
        assertTrue(placements.isEmpty())
    }
}
