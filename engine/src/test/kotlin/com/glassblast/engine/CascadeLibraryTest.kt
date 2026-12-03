package com.glassblast.engine

import com.glassblast.engine.fall.BlockCell
import com.glassblast.engine.fall.BlockKind
import com.glassblast.engine.fall.CascadeLibrary
import com.glassblast.engine.fall.CascadeShapes
import com.glassblast.engine.fall.CascadeSpeed
import com.glassblast.engine.game.ObjectiveKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The Cascade level set and the gravity curve.
 *
 * Levels are data, and data can be impossible: a pane in the spawn band would end every
 * run on its first piece. These checks are the ones that stop that from shipping.
 */
class CascadeLibraryTest {

    @Test
    fun `every level is structurally valid`() {
        val problems = CascadeLibrary.validationProblems()
        assertTrue(problems.toString(), problems.isEmpty())
    }

    @Test
    fun `the launch set is substantial and numbered from one`() {
        assertTrue("twelve levels", CascadeLibrary.levels.size >= 12)
        assertEquals(CascadeLibrary.levels.size, CascadeLibrary.byId.size)
        assertEquals(1, CascadeLibrary.first.id)
        assertEquals(
            "ids ascend by one",
            (1..CascadeLibrary.levels.size).toList(),
            CascadeLibrary.levels.map { it.id },
        )
    }

    @Test
    fun `the speed curve tightens monotonically`() {
        val intervals = CascadeSpeed.intervalsMs
        assertTrue("at least twenty steps", intervals.size >= 20)
        assertEquals("level one is a whole second", 1000L, CascadeSpeed.intervalMs(1))
        for ((slower, faster) in intervals.zipWithNext()) {
            assertTrue("every step must be faster than the one before", slower > faster)
        }
        assertEquals(CascadeSpeed.maxLevel, intervals.size)
        assertTrue(
            "the last step is still playable",
            CascadeSpeed.intervalMs(CascadeSpeed.maxLevel) >= 100L,
        )
        assertEquals(
            "levels below the curve clamp to its first step",
            CascadeSpeed.intervalMs(1),
            CascadeSpeed.intervalMs(-7),
        )
        assertEquals(
            "levels above the curve clamp to its last step",
            CascadeSpeed.intervalMs(CascadeSpeed.maxLevel),
            CascadeSpeed.intervalMs(999),
        )
    }

    @Test
    fun `the first two levels teach the fall and nothing else`() {
        for (id in listOf(1, 2)) {
            val level = CascadeLibrary.level(id)!!
            assertTrue("level $id has no panes", level.obstacles.isEmpty())
            assertTrue("level $id has no void", level.blackHole == null)
        }
    }

    @Test
    fun `the void is taught alone before it is combined with panes`() {
        val withVoid = CascadeLibrary.levels.filter { it.blackHole != null }.map { it.id }
        assertTrue("the void is used", withVoid.isNotEmpty())
        assertTrue("the void is taught by level five", withVoid.minOrNull()!! <= 5)

        for (level in CascadeLibrary.levels) {
            if (level.blackHole == null || level.obstacles.isEmpty()) continue
            assertTrue(
                "level ${level.id} combines a void with panes too early",
                level.id >= 6,
            )
        }
    }

    @Test
    fun `every level deals its own reproducible pieces and can spawn on row zero`() {
        val seeds = CascadeLibrary.levels.map { it.toConfig().seed }
        assertEquals("each level deals its own pieces", seeds.size, seeds.toSet().size)

        for (level in CascadeLibrary.levels) {
            val first = level.toConfig().seed
            val second = level.toConfig().seed
            assertEquals("level ${level.id} must be reproducible", first, second)

            val field = level.toConfig().field()
            for (shape in CascadeShapes.all) {
                val form = shape.state(0)
                var somewhere = false
                for (x in 0..level.boardSize - form.width) {
                    if (form.offsets.all { field.isVacant(x + it.dx, it.dy) }) {
                        somewhere = true
                        break
                    }
                }
                assertTrue(
                    "level ${level.id}: shape ${shape.id} has nowhere to appear",
                    somewhere,
                )
            }
        }
    }

    @Test
    fun `levels unlock in order`() {
        assertTrue(CascadeLibrary.isUnlocked(1, highestCompleted = 0))
        assertFalse(CascadeLibrary.isUnlocked(2, highestCompleted = 0))
        assertTrue(CascadeLibrary.isUnlocked(2, highestCompleted = 1))
        assertTrue(CascadeLibrary.isUnlocked(CascadeLibrary.last.id, highestCompleted = 99))
    }

    @Test
    fun `stars are a non-decreasing count`() {
        for (level in CascadeLibrary.levels) {
            assertEquals(0, level.starsFor(0))
            assertEquals(1, level.starsFor(level.starThresholds.first()))
            assertEquals(3, level.starsFor(level.starThresholds.last()))
            assertEquals(3, level.starsFor(Int.MAX_VALUE / 2))
        }
    }

    @Test
    fun `every level states an objective and an obstacle layout it means`() {
        for (level in CascadeLibrary.levels) {
            assertTrue("level ${level.id} needs a title", level.objective.title().isNotBlank())
            for (cell in level.obstacles) {
                assertEquals(
                    "level ${level.id}: a lattice cell is a pane",
                    BlockKind.OBSTACLE,
                    cell.kind,
                )
            }
        }

        val colourLevel = CascadeLibrary.levels.first {
            it.objective.kind == ObjectiveKind.CLEAR_COLOR
        }
        assertNotNull("a colour objective names its colour", colourLevel.objective.color)
    }

    @Test
    fun `a pane in the spawn band would block the first piece`() {
        val level = CascadeLibrary.levels.first { it.obstacles.isNotEmpty() }
        val field = level.toConfig().field()
        assertTrue("the real level is clear on row zero", field.isVacant(0, 0))

        val broken = field.withBlocks(listOf(BlockCell(0, 0)))
        assertFalse("a sealed pane blocks the spawn band", broken.isVacant(0, 0))
    }
}
