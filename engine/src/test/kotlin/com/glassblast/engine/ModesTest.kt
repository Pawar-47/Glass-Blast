package com.glassblast.engine

import com.glassblast.engine.agent.GameRecord
import com.glassblast.engine.agent.Simulation
import com.glassblast.engine.game.DailyChallenge
import com.glassblast.engine.game.GameConfig
import com.glassblast.engine.game.GameEngine
import com.glassblast.engine.game.GameMode
import com.glassblast.engine.game.GameStatus
import com.glassblast.engine.game.LevelLibrary
import com.glassblast.engine.piece.PlacementRules
import com.glassblast.engine.solver.Solver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** The four modes, the level library and the daily seed. */
class ModesTest {

    private val engine = GameEngine()

    @Test
    fun `the level library is structurally sound`() {
        val problems = LevelLibrary.validationProblems()
        assertTrue(problems.toString(), problems.isEmpty())
        assertTrue("the launch set should be substantial", LevelLibrary.levels.size >= 12)
        assertEquals(LevelLibrary.levels.size, LevelLibrary.byId.size)
        assertEquals(1, LevelLibrary.first.id)
    }

    @Test
    fun `every level starts, deals three pieces and can be played`() {
        for (level in LevelLibrary.levels) {
            val session = engine.newGame(level.toConfig())
            assertEquals("level ${level.id} dock", 3, session.state.slots.size)
            assertTrue(
                "level ${level.id} must open with a legal move",
                session.state.hasAvailableMove,
            )
            assertEquals(GameStatus.PLAYING, session.state.status)
            assertEquals(level.id, session.state.config.levelId)
            assertEquals(level.moveLimit, session.state.config.moveLimit)
            assertEquals(level.boardSize, session.state.board.width)
        }
    }

    @Test
    fun `levels unlock strictly in order`() {
        assertTrue(LevelLibrary.isUnlocked(1, 0))
        assertTrue(!LevelLibrary.isUnlocked(2, 0))
        assertTrue(LevelLibrary.isUnlocked(2, 1))
        assertTrue(LevelLibrary.isUnlocked(5, 9))
    }

    @Test
    fun `a level is reproducible from its seed`() {
        val level = LevelLibrary.levels.first()
        val first = engine.newGame(level.toConfig())
        val second = engine.newGame(level.toConfig())
        assertEquals(first.state.slots, second.state.slots)
        assertEquals(first.state.board, second.state.board)
    }

    @Test
    fun `classic has no objective and no move limit`() {
        val config = GameConfig.classic(seed = 5)
        val session = engine.newGame(config)
        assertNull(session.state.config.objective)
        assertNull(session.state.config.moveLimit)
        assertNull(session.state.objectiveProgress)
        assertEquals(3, config.effectiveUndoAllowance)
    }

    @Test
    fun `zen undo is unrestricted and the game never reports a loss`() {
        val config = GameConfig.zen(seed = 77)
        assertEquals(Int.MAX_VALUE, config.effectiveUndoAllowance)

        var session = engine.newGame(config)
        var guard = 0
        while (guard < 60 && session.state.status == GameStatus.PLAYING) {
            guard++
            val placement = Solver.bestPlacement(session.state.board, session.state.slots)?.placement
            if (placement == null) break
            val result = engine.place(session, placement)
            session = result.session
            assertNotEquals(GameStatus.LOST, result.status)
            assertTrue("zen must keep the game alive", session.state.hasAvailableMove || guard >= 60)
        }
        assertEquals(GameStatus.PLAYING, session.state.status)
    }

    @Test
    fun `the daily seed is stable within a day and different across days`() {
        val day = LocalDate.of(2026, 12, 3)
        assertEquals(DailyChallenge.seedFor(day), DailyChallenge.seedFor(day))
        assertNotEquals(DailyChallenge.seedFor(day), DailyChallenge.seedFor(day.plusDays(1)))
        assertNotEquals(DailyChallenge.seedFor(day), DailyChallenge.seedFor(day.minusDays(1)))
    }

    @Test
    fun `the daily puzzle is identical for two independent engines`() {
        val date = LocalDate.of(2026, 12, 3)
        val first = engine.newGame(DailyChallenge.configFor(date))
        val second = GameEngine().newGame(DailyChallenge.configFor(date))
        assertEquals(first.state.slots, second.state.slots)
        assertEquals(first.state.board, second.state.board)
        assertEquals(first.state.rngState, second.state.rngState)
    }

    @Test
    fun `the daily key is an ISO date`() {
        assertEquals("2026-12-03", DailyChallenge.keyFor(LocalDate.of(2026, 12, 3)))
        assertEquals("Dec 3", DailyChallenge.shortLabel(LocalDate.of(2026, 12, 3)))
    }

    @Test
    fun `a daily game is generated without any network dependency`() {
        // The guarantee is structural: the engine module has no networking permission and no
        // socket type on its classpath. This test pins the observable half of it — the same
        // config always produces the same opening.
        val date = LocalDate.of(2026, 1, 1)
        val a = engine.newGame(DailyChallenge.configFor(date))
        val b = GameEngine().newGame(DailyChallenge.configFor(date))
        assertEquals(a.state.slots.map { it?.shape?.id }, b.state.slots.map { it?.shape?.id })
        assertEquals(GameMode.DAILY, a.state.config.mode)
    }

    @Test
    fun `a journey level ends when the move budget is spent`() {
        val level = LevelLibrary.levels.first { it.moveLimit <= 14 }
        var session = engine.newGame(level.toConfig())
        var finished = false
        repeat(level.moveLimit!! + 2) {
            if (session.state.status != GameStatus.PLAYING) {
                finished = true
                return@repeat
            }
            val placement = Solver.bestPlacement(session.state.board, session.state.slots)?.placement
                ?: return@repeat
            session = engine.place(session, placement).session
        }
        assertTrue("the level must conclude within its move budget", finished)
    }

    @Test
    fun `an interrupted level is fully restored`() {
        val level = LevelLibrary.levels[3]
        var session = engine.newGame(level.toConfig())
        repeat(4) {
            val placement = Solver.bestPlacement(session.state.board, session.state.slots)?.placement
                ?: return@repeat
            session = engine.place(session, placement).session
        }
        val encoded = com.glassblast.engine.save.StateCodec.encode(session)
        val restored = com.glassblast.engine.save.StateCodec.decode(encoded)
        assertEquals(session.state, restored.state)
        assertEquals(level.id, restored.state.config.levelId)
        assertEquals(level.objective, restored.state.config.objective)
    }

    @Test
    fun `a level's preset is painted onto the starting board`() {
        val level = LevelLibrary.levels.first { it.preset.isNotEmpty() }
        val session = engine.newGame(level.toConfig())
        assertTrue(
            "the preset must be visible on the board",
            session.state.board.occupiedCount() >= level.preset.size,
        )
    }

    @Test
    fun `a greedy agent can finish a classic game without throwing`() {
        val record: GameRecord = Simulation.playOne(engine, GameConfig.classic(seed = 4242))
        assertTrue(record.moves > 0)
        assertTrue(record.score >= 0)
        assertTrue(record.lines >= 0)
        assertTrue(
            "a game either ends on a full board or at the move guard",
            record.endedByBoardFull || record.moves >= 400,
        )
    }

    @Test
    fun `placement rules agree with the solver on an opening board`() {
        val session = engine.newGame(GameConfig.classic(seed = 909))
        for (piece in session.state.availablePieces) {
            assertTrue(PlacementRules.hasPlacement(session.state.board, piece))
        }
        assertTrue(Solver.totalPlacementCount(session.state.board, session.state.slots) > 0)
    }
}
