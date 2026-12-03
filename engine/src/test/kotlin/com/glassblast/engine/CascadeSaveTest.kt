package com.glassblast.engine

import com.glassblast.engine.core.Cell
import com.glassblast.engine.core.Coord
import com.glassblast.engine.fall.BlackHole
import com.glassblast.engine.fall.BlockCell
import com.glassblast.engine.fall.CascadeCodec
import com.glassblast.engine.fall.CascadeConfig
import com.glassblast.engine.fall.CascadeEngine
import com.glassblast.engine.fall.CascadeLibrary
import com.glassblast.engine.fall.CascadeState
import com.glassblast.engine.fall.FallStatus
import com.glassblast.engine.game.Objective
import com.glassblast.engine.game.ObjectiveKind
import com.glassblast.engine.glass.GlassColor
import com.glassblast.engine.save.SaveFormatException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The falling save format.
 *
 * A restored run must be *the same run*: the same field, the same piece in flight, the same
 * queue, the same gravity accumulator and the same future pieces. A corrupt save must be
 * rejected, never drawn.
 */
class CascadeSaveTest {

    private val engine = CascadeEngine()

    private fun play(config: CascadeConfig, drops: Int): CascadeState {
        var state = engine.newGame(config)
        repeat(drops) {
            if (!state.isPlaying) return state
            state = engine.hardDrop(state).state
        }
        return state
    }

    /** Replaces one field of the encoded state line, keeping the rest of the save intact. */
    private fun rewrite(encoded: String, field: Int, value: String): String {
        val lines = encoded.split('\n').filter { it.isNotEmpty() }
        val parts = lines[2].split('|').toMutableList()
        parts[field] = value
        return listOf(lines[0], lines[1], parts.joinToString("|")).joinToString("\n")
    }

    @Test
    fun `a played game round trips exactly`() {
        val state = play(CascadeLibrary.level(3)!!.toConfig(), drops = 9)

        val restored = CascadeCodec.decode(CascadeCodec.encode(state))

        assertEquals(state, restored)
        assertEquals(state.field, restored.field)
        assertEquals(state.active, restored.active)
        assertEquals(state.queue, restored.queue)
        assertEquals(state.bag, restored.bag)
        assertEquals(state.score, restored.score)
        assertEquals(state.linesCleared, restored.linesCleared)
        assertEquals(state.level, restored.level)
        assertEquals(state.combo, restored.combo)
        assertEquals(state.locks, restored.locks)
        assertEquals(state.dropAccumMs, restored.dropAccumMs)
        assertEquals(state.status, restored.status)
        assertEquals(state.rngState, restored.rngState)
        assertEquals(state.colorClears, restored.colorClears)
        assertEquals(state.config, restored.config)
    }

    @Test
    fun `a restored run deals the same future pieces`() {
        val state = play(CascadeLibrary.level(4)!!.toConfig(), drops = 12)
        val restored = CascadeCodec.decode(CascadeCodec.encode(state))

        var fromSaved = restored
        var fromLive = state
        repeat(6) {
            if (!fromSaved.isPlaying || !fromLive.isPlaying) return@repeat
            fromSaved = engine.hardDrop(fromSaved).state
            fromLive = engine.hardDrop(fromLive).state
            assertEquals(fromLive.queue, fromSaved.queue)
            assertEquals(fromLive.score, fromSaved.score)
        }
    }

    @Test
    fun `the gravity accumulator survives so the speed is unchanged`() {
        val state = engine.newGame(
            CascadeConfig(seed = 8, columns = 8, rows = 8, startLevel = 6),
        )
        val partial = engine.advance(state, 150L).state
        assertEquals(150L, partial.dropAccumMs)

        val restored = CascadeCodec.decode(CascadeCodec.encode(partial))
        assertEquals(partial, restored)

        // The restored run loses no time: the same extra elapsed moves the same piece.
        val live = engine.advance(partial, 120L)
        val saved = engine.advance(restored, 120L)
        assertEquals(live.state.active, saved.state.active)
        assertEquals(live.state.dropAccumMs, saved.state.dropAccumMs)
    }

    @Test
    fun `a played-in field with panes and a void survives`() {
        val config = CascadeConfig(
            seed = 77,
            columns = 8,
            rows = 8,
            objective = Objective(ObjectiveKind.CLEAR_COLOR, 30, GlassColor.AMBER),
            obstacles = listOf(
                BlockCell(2, 5),
                BlockCell(2, 6),
                BlockCell(5, 6),
            ),
            blackHole = BlackHole(3, 3, 2, 2),
            levelId = 7,
            title = "Void Walls",
            subtitle = "The void, and panes closing in from both sides.",
        )
        val state = play(config, drops = 5)
        val restored = CascadeCodec.decode(CascadeCodec.encode(state))

        assertEquals(state, restored)
        assertEquals(config, restored.config)
        assertEquals(state.field.blackHoleCoords(), restored.field.blackHoleCoords())
        assertEquals(state.field.obstacleCoords(), restored.field.obstacleCoords())
    }

    @Test
    fun `a title with the save separators inside cannot break the format`() {
        val config = CascadeConfig(
            seed = 5,
            columns = 8,
            rows = 8,
            title = "Odd | title ; with separators",
            subtitle = "and a\nnewline",
        )
        val state = engine.newGame(config)
        val restored = CascadeCodec.decode(CascadeCodec.encode(state))

        assertTrue(restored.config.title.startsWith("Odd"))
        assertEquals(8, restored.config.columns)
        assertEquals(state.active, restored.active)
    }

    @Test
    fun `a game with no piece in flight round trips`() {
        val state = engine.newGame(CascadeConfig(seed = 12, columns = 8, rows = 8))
            .copy(active = null, status = FallStatus.PAUSED)

        val restored = CascadeCodec.decode(CascadeCodec.encode(state))

        assertNull(restored.active)
        assertEquals(FallStatus.PAUSED, restored.status)
    }

    @Test
    fun `garbage is rejected`() {
        val rejected = listOf(
            "",
            "GBCASC",
            "GBCASC 1",
            "NOTASAVE 1\na\nb",
            "GBCASC 2\na\nb",
            "GBCASC 1\nonly-a-config",
        )
        for (text in rejected) {
            val failed = runCatching { CascadeCodec.decode(text) }.isFailure
            assertTrue("'$text' must be rejected", failed)
        }
    }

    @Test
    fun `glass sealed inside a pane is rejected`() {
        val state = engine.newGame(CascadeConfig(seed = 4, columns = 8, rows = 8))
        val encoded = CascadeCodec.encode(state)

        var field = state.field.withBlocks(listOf(BlockCell(0, 7)))
        field = field.withGlass(mapOf(Coord(0, 7) to Cell.of(GlassColor.RUBY)))

        val corrupt = rewrite(
            encoded = rewrite(
                encoded = encoded,
                field = 13,
                value = field.board.rawCells().joinToString(","),
            ),
            field = 14,
            value = field.rawBlocks().joinToString(","),
        )

        val error = runCatching { CascadeCodec.decode(corrupt) }.exceptionOrNull()
        assertTrue("a corrupt field must be rejected", error is SaveFormatException)
    }

    @Test
    fun `a falling piece off the board is rejected`() {
        val state = engine.newGame(CascadeConfig(seed = 6, columns = 8, rows = 8))
        val corrupt = rewrite(CascadeCodec.encode(state), field = 11, value = "0:0:12:0")
        assertTrue(runCatching { CascadeCodec.decode(corrupt) }.isFailure)
    }

    @Test
    fun `a truncated state is rejected`() {
        val state = engine.newGame(CascadeConfig(seed = 9, columns = 8, rows = 8))
        val lines = CascadeCodec.encode(state).split('\n').filter { it.isNotEmpty() }
        val parts = lines[2].split('|').take(6).joinToString("|")
        val corrupt = listOf(lines[0], lines[1], parts).joinToString("\n")
        assertTrue(runCatching { CascadeCodec.decode(corrupt) }.isFailure)
    }
}
