package com.glassblast.engine

import com.glassblast.engine.core.Cell
import com.glassblast.engine.core.Coord
import com.glassblast.engine.fall.BlockKind
import com.glassblast.engine.fall.CascadeConfig
import com.glassblast.engine.fall.CascadeEngine
import com.glassblast.engine.fall.CascadeLibrary
import com.glassblast.engine.fall.CascadePiece
import com.glassblast.engine.fall.CascadeState
import com.glassblast.engine.fall.FallField
import com.glassblast.engine.fall.FallStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * An agent that plays whole Cascade runs, and what it measures.
 *
 * This is the fairness and difficulty evaluation the design asks for, done with the public API
 * only: the agent may move, rotate and drop exactly what a player may, and nothing else. It is
 * deliberately a *heuristic*, not an oracle — it scores a landing by clears, height and holes
 * and picks the best, so it is strong enough to prove a level is playable and honest enough
 * about its limits to be worth trusting.
 *
 * Its limits are stated here rather than implied: it does not look ahead at the queue, does
 * not plan a setup beyond one piece, and cannot rotate a piece whose kicks are all blocked.
 * On a level with obstacle panes it can also bury a well by resting a wide piece on top of a
 * pillar — which is a real player mistake, not a broken board, and it is the reason the
 * assertions below claim only what was measured: lines cleared on an *empty* field, and a
 * legal position on every level. The obstacle levels themselves are validated structurally
 * by [CascadeLibraryTest], which can prove properties an agent cannot.
 */
class CascadeSimulationTest {

    private val engine = CascadeEngine()

    private data class Candidate(
        val rotation: Int,
        val x: Int,
        val score: Int,
        val lines: Int,
        /** Total height of every column, which is what "a low stack" means. */
        val height: Int,
        val holes: Int,
    )

    @Test
    fun `the agent clears lines on an empty field`() {
        // The agent's strength, proven where its heuristic is sound: no obstacles, no void.
        for (levelId in listOf(1, 2, 9)) {
            val level = CascadeLibrary.level(levelId)!!
            var state = engine.newGame(level.toConfig())
            var drops = 0
            while (state.isPlaying && drops < 120) {
                state = playOne(state)
                drops++
            }
            assertTrue(
                "level $levelId: the agent cleared no line\n${report(state)}",
                state.linesCleared > 0,
            )
        }
    }

    @Test
    fun `the agent keeps every level legal, panes and void included`() {
        // The claim the agent can support on a level with obstacles: whatever it does, it
        // never fills a pane or the void, never puts glass off the board, and the engine
        // never produces a position outside its own rules. It is a one-ply greedy agent, so
        // it is not claimed to clear a line on these levels — see the class documentation.
        for (levelId in listOf(3, 4, 5, 6, 7, 8, 10, 11, 12)) {
            val level = CascadeLibrary.level(levelId)!!
            var state = engine.newGame(level.toConfig())
            var drops = 0
            while (state.isPlaying && drops < 120) {
                state = playOne(state)
                drops++
            }

            val detail = report(state)
            assertTrue("level $levelId: the agent placed nothing\n$detail", state.locks > 0)
            assertTrue("level $levelId: the score went negative\n$detail", state.score >= 0)
            for (coord in state.field.blackHoleCoords()) {
                assertTrue(
                    "level $levelId: glass was sealed in the void at $coord\n$detail",
                    state.field.glassAt(coord.x, coord.y).isEmpty,
                )
            }
            for (coord in state.field.obstacleCoords()) {
                assertTrue(
                    "level $levelId: glass was sealed inside a pane at $coord\n$detail",
                    state.field.glassAt(coord.x, coord.y).isEmpty,
                )
            }
            for (coord in state.field.occupiedCoords()) {
                assertTrue(
                    "level $levelId: glass sits off the board at $coord\n$detail",
                    state.field.inBounds(coord.x, coord.y),
                )
            }
            if (state.linesCleared > 0) {
                assertTrue("level $levelId: a clear must score\n$detail", state.score > 0)
            }
        }
    }

    @Test
    fun `the first level can be completed by a straight-forward agent`() {
        val level = CascadeLibrary.level(1)!!
        var state = engine.newGame(level.toConfig())
        var drops = 0
        while (state.isPlaying && drops < 120) {
            state = playOne(state)
            drops++
        }
        assertEquals(
            "level 1 asks for four lines and must be reachable",
            FallStatus.WON,
            state.status,
        )
        assertTrue(state.score > 0)
    }

    @Test
    fun `a longer run is scored higher than a short one`() {
        fun run(drops: Int): CascadeState {
            var state = engine.newGame(CascadeLibrary.level(2)!!.toConfig())
            repeat(drops) { if (state.isPlaying) state = playOne(state) }
            return state
        }
        assertTrue("more pieces must earn more", run(20).score > run(5).score)
    }

    @Test
    fun `the fall speeds up inside a run as lines accumulate`() {
        val config = CascadeConfig(
            seed = 21,
            columns = 8,
            rows = 8,
            startLevel = 1,
            linesPerLevel = 2,
        )
        var state = engine.newGame(config)
        val opening = state.intervalMs
        var drops = 0
        while (state.isPlaying && state.level == 1 && drops < 60) {
            state = playOne(state)
            drops++
        }
        assertTrue("the run must reach level two", state.level > 1)
        assertTrue("a higher level falls faster", state.intervalMs < opening)
    }

    @Test
    fun `the same seed plays exactly the same run`() {
        fun run(seed: Long): CascadeState {
            var state = engine.newGame(
                CascadeConfig(seed = seed, columns = 8, rows = 8, startLevel = 2),
            )
            repeat(16) { if (state.isPlaying) state = playOne(state) }
            return state
        }
        assertEquals(run(2024L), run(2024L))
    }

    // --- the agent ----------------------------------------------------------------

    /**
     * Drops the piece at the landing the agent likes best. Pure use of the public API.
     */
    private fun playOne(state: CascadeState): CascadeState {
        val active = state.active ?: return state
        val candidate = bestPlacement(state.field, active.piece)

        var current = state
        val turns = ((candidate.rotation - active.piece.rotation) % 4 + 4) % 4
        repeat(turns) {
            val rotated = engine.rotate(current)
            if (rotated.accepted) current = rotated.state
        }

        var guard = 0
        while (guard < state.field.width * 2) {
            val live = current.active ?: break
            if (live.x == candidate.x) break
            val moved = engine.move(current, if (live.x < candidate.x) 1 else -1)
            if (!moved.accepted) break
            current = moved.state
            guard++
        }

        return engine.hardDrop(current).state
    }

    private fun bestPlacement(field: FallField, piece: CascadePiece): Candidate {
        var best: Candidate? = null
        for (rotation in 0 until piece.shape.states.size) {
            val form = piece.shape.state(rotation)
            if (form.width > field.width) continue
            for (x in 0..field.width - form.width) {
                var canSpawn = true
                for (offset in form.offsets) {
                    if (!field.isVacant(x + offset.dx, offset.dy)) {
                        canSpawn = false
                        break
                    }
                }
                if (!canSpawn) continue

                var y = 0
                while (true) {
                    var canFall = true
                    for (offset in form.offsets) {
                        if (!field.isVacant(x + offset.dx, y + 1 + offset.dy)) {
                            canFall = false
                            break
                        }
                    }
                    if (!canFall) break
                    y++
                }

                val updates = LinkedHashMap<Coord, Cell>()
                for (offset in form.offsets) {
                    updates[Coord(x + offset.dx, y + offset.dy)] = Cell.of(piece.color)
                }
                val landed = field.withGlass(updates)
                val rows = landed.fullRows()
                val settled = if (rows.isEmpty()) landed else landed.clearedRows(rows)
                val heights = columnHeights(settled)
                val aggregate = heights.sum()
                val bumpiness = bumpiness(heights)
                val holes = holes(settled)
                // The classic shape of this heuristic, and the reason it works here: a clear
                // pays most, a row that is nearly complete is worth building, and a tall,
                // uneven or perforated stack is worth avoiding. Without the height and
                // bumpiness terms every landing on an empty board scores the same and the
                // agent stacks one column until it tops out.
                val score = rows.size * 100 + nearlyRows(settled) * 8 -
                    aggregate * 3 - bumpiness * 2 - holes * 16

                if (best == null || score > best!!.score) {
                    best = Candidate(rotation, x, score, rows.size, aggregate, holes)
                }
            }
        }
        return best ?: Candidate(0, 0, Int.MIN_VALUE, 0, 0, 0)
    }

    /** The height of each column, measured from the topmost filled cell. */
    private fun columnHeights(field: FallField): IntArray {
        val heights = IntArray(field.width)
        for (x in 0 until field.width) {
            var top = field.height
            for (y in 0 until field.height) {
                if (!field.isVacant(x, y)) {
                    top = y
                    break
                }
            }
            heights[x] = field.height - top
        }
        return heights
    }

    /** How uneven the surface is: what a player works to keep flat. */
    private fun bumpiness(heights: IntArray): Int {
        var total = 0
        for (index in 0 until heights.size - 1) {
            total += kotlin.math.abs(heights[index] - heights[index + 1])
        }
        return total
    }

    /** Rows that are one or two cells from clearing, which is what a player builds towards. */
    private fun nearlyRows(field: FallField): Int {
        var count = 0
        for (y in 0 until field.height) {
            var filled = 0
            for (x in 0 until field.width) {
                if (!field.isVacant(x, y)) filled++
            }
            if (filled >= field.width - 2) count++
        }
        return count
    }

    /** A one-line read-out plus the field, so a failure names the position it happened in. */
    private fun report(state: CascadeState): String = buildString {
        append("locks=").append(state.locks)
        append(" lines=").append(state.linesCleared)
        append(" level=").append(state.level)
        append(" score=").append(state.score)
        append(" status=").append(state.status)
        append('\n')
        for (y in 0 until state.field.height) {
            for (x in 0 until state.field.width) {
                val symbol = when {
                    state.field.isBlackHole(x, y) -> 'V'
                    state.field.blockAt(x, y) == BlockKind.OBSTACLE -> 'P'
                    state.field.glassAt(x, y).isOccupied -> '#'
                    else -> '.'
                }
                append(symbol)
            }
            append('\n')
        }
    }

    private fun holes(field: FallField): Int {
        var holes = 0
        for (x in 0 until field.width) {
            var covered = false
            for (y in 0 until field.height) {
                if (!field.isVacant(x, y)) {
                    covered = true
                } else if (covered) {
                    holes++
                }
            }
        }
        return holes
    }
}
