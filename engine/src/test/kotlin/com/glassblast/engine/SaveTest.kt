package com.glassblast.engine

import com.glassblast.engine.game.GameConfig
import com.glassblast.engine.game.GameEngine
import com.glassblast.engine.game.GameSession
import com.glassblast.engine.game.LevelLibrary
import com.glassblast.engine.piece.PlacementRules
import com.glassblast.engine.save.SaveFormatException
import com.glassblast.engine.save.StateCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Save and restore.
 *
 * The contract under test is the one players actually rely on: close the app at any moment,
 * come back, and the board, the dock, the score, the undo depth *and the next pieces* are
 * exactly what they were.
 */
class SaveTest {

    private val engine = GameEngine()

    private fun playSomeMoves(session: GameSession, moves: Int): GameSession {
        var current = session
        repeat(moves) {
            val slot = current.state.slots.indexOfFirst { it != null }
            if (slot < 0) return@repeat
            val piece = current.state.slots[slot] ?: return@repeat
            val placement = PlacementRules.firstPlacement(current.state.board, piece, slot) ?: return@repeat
            current = engine.place(current, placement).session
        }
        return current
    }

    @Test
    fun `an untouched game round trips exactly`() {
        val session = engine.newGame(GameConfig.classic(seed = 101))
        val restored = StateCodec.decode(StateCodec.encode(session))
        assertEquals(session.state, restored.state)
        assertEquals(session.undoStack, restored.undoStack)
    }

    @Test
    fun `a partially played game round trips exactly including undo history`() {
        val session = playSomeMoves(engine.newGame(GameConfig.classic(seed = 202)), 5)
        assertTrue("the fixture must have created undo depth", session.undoStack.isNotEmpty())

        val restored = StateCodec.decode(StateCodec.encode(session))

        assertEquals("board", session.state.board, restored.state.board)
        assertEquals("dock", session.state.slots, restored.state.slots)
        assertEquals("score", session.state.score, restored.state.score)
        assertEquals("combo", session.state.combo, restored.state.combo)
        assertEquals("moves", session.state.moves, restored.state.moves)
        assertEquals("lines", session.state.linesCleared, restored.state.linesCleared)
        assertEquals("cells cleared", session.state.cellsCleared, restored.state.cellsCleared)
        assertEquals("colour tallies", session.state.colorClears, restored.state.colorClears)
        assertEquals("undos left", session.state.undosLeft, restored.state.undosLeft)
        assertEquals("rng", session.state.rngState, restored.state.rngState)
        assertEquals("next piece id", session.state.nextPieceId, restored.state.nextPieceId)
        assertEquals("undo stack", session.undoStack.size, restored.undoStack.size)
    }

    @Test
    fun `a restored game continues identically`() {
        val played = playSomeMoves(engine.newGame(GameConfig.classic(seed = 303)), 4)
        val restored = StateCodec.decode(StateCodec.encode(played))

        val slotA = played.state.slots.indexOfFirst { it != null }
        val pieceA = played.state.slots[slotA]!!
        val placementA = PlacementRules.firstPlacement(played.state.board, pieceA, slotA)!!
        val afterA = engine.place(played, placementA)

        val slotB = restored.state.slots.indexOfFirst { it != null }
        val pieceB = restored.state.slots[slotB]!!
        val placementB = PlacementRules.firstPlacement(restored.state.board, pieceB, slotB)!!
        val afterB = engine.place(restored, placementB)

        assertEquals(afterA.state.board, afterB.state.board)
        assertEquals(afterA.state.score, afterB.state.score)
        assertEquals(afterA.state.slots, afterB.state.slots)
        assertEquals("the future piece sequence must match", afterA.state.rngState, afterB.state.rngState)
    }

    @Test
    fun `undo still works after a restore`() {
        val played = playSomeMoves(engine.newGame(GameConfig.classic(seed = 404)), 3)
        val restored = StateCodec.decode(StateCodec.encode(played))
        val undone = engine.undo(restored)
        assertTrue("undo must survive a save", undone != null)
        assertEquals(restored.undoStack.size - 1, undone!!.undoStack.size)
    }

    @Test
    fun `a level's preset board survives the round trip`() {
        val level = LevelLibrary.levels.first { it.preset.isNotEmpty() }
        val session = engine.newGame(level.toConfig())
        val restored = StateCodec.decode(StateCodec.encode(session))
        assertEquals(session.state.board, restored.state.board)
        assertEquals(level.id, restored.state.config.levelId)
        assertEquals(level.moveLimit, restored.state.config.moveLimit)
    }

    @Test
    fun `the title cannot break the line structure`() {
        val config = GameConfig.classic(seed = 5).copy(title = "A|B", subtitle = "line\nbreak")
        val session = engine.newGame(config)
        val restored = StateCodec.decode(StateCodec.encode(session))
        assertEquals("A/B", restored.state.config.title)
        assertTrue(!restored.state.config.subtitle.contains('\n'))
    }

    @Test
    fun `garbage is rejected rather than loaded`() {
        val failures = listOf(
            "",
            "not a save",
            "GBSAVE 1",
            "GBSAVE 2\na|b|c|d|e|f|g|h|i|j|k\n1|2",
            "GBSAVE 1\nonly-one-line",
        )
        for (text in failures) {
            val rejected = runCatching { StateCodec.decode(text) }.isFailure
            assertTrue("should reject: ${text.take(20)}", rejected)
        }
    }

    @Test
    fun `the failure type is the documented one`() {
        val error = runCatching { StateCodec.decode("nonsense") }.exceptionOrNull()
        assertTrue(error is SaveFormatException)
    }

    @Test
    fun `a truncated board is rejected`() {
        val session = engine.newGame(GameConfig.classic(seed = 6))
        val encoded = StateCodec.encode(session)
        val lines = encoded.lines().toMutableList()
        // Corrupt the state line's board field.
        val parts = lines[2].split('|').toMutableList()
        parts[11] = "1,2,3"
        lines[2] = parts.joinToString("|")
        val rejected = runCatching { StateCodec.decode(lines.joinToString("\n")) }.isFailure
        assertTrue(rejected)
    }

    @Test
    fun `two different saves are different strings`() {
        val first = StateCodec.encode(engine.newGame(GameConfig.classic(seed = 1)))
        val second = StateCodec.encode(engine.newGame(GameConfig.classic(seed = 2)))
        assertNotEquals(first, second)
    }
}
