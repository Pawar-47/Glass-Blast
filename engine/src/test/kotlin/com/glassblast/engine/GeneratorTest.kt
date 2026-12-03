package com.glassblast.engine

import com.glassblast.engine.core.Board
import com.glassblast.engine.generator.PieceGenerator
import com.glassblast.engine.generator.SpecialsProfile
import com.glassblast.engine.glass.GlassColor
import com.glassblast.engine.glass.GlassMaterial
import com.glassblast.engine.piece.PlacementRules
import com.glassblast.engine.piece.ShapeLibrary
import com.glassblast.engine.rng.Rng
import com.glassblast.engine.support.TestBoards
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reproducibility, validity and the fairness filter. */
class GeneratorTest {

    private val generator = PieceGenerator()

    private fun deal(board: Board, seed: Long, id: Long = 1L): List<String> =
        generator.nextSet(board, Rng.of(seed), id)
            .pieces
            .map { "${it.shape.id}:${it.color.name}:${it.material.name}" }

    @Test
    fun `the same seed deals the same set`() {
        val board = Board.empty(8)
        assertEquals(deal(board, 1234), deal(board, 1234))
    }

    @Test
    fun `different seeds deal different sets`() {
        val board = Board.empty(8)
        val deals = (1..12).map { deal(board, it.toLong()) }
        assertTrue("deals must vary between seeds", deals.toSet().size > 1)
    }

    @Test
    fun `a set always contains three distinct slot instances`() {
        val generated = generator.nextSet(Board.empty(8), Rng.of(5), firstInstanceId = 100)
        assertEquals(3, generated.pieces.size)
        assertEquals(3, generated.pieces.map { it.instanceId }.toSet().size)
        assertEquals(listOf(100L, 101L, 102L), generated.pieces.map { it.instanceId })
    }

    @Test
    fun `every piece of an empty board deal can be placed`() {
        repeat(40) { seed ->
            val generated = generator.nextSet(Board.empty(8), Rng.of(seed.toLong()), 1L)
            for (piece in generated.pieces) {
                assertTrue(
                    "seed $seed produced an unplaceable ${piece.shape.id} on an empty board",
                    PlacementRules.hasPlacement(Board.empty(8), piece),
                )
            }
            assertEquals(3, generated.report.chosenPlaceableCount)
        }
    }

    @Test
    fun `a crowded board still receives a playable set`() {
        // Only three single-cell holes: only the single-cell shape can be used.
        var board = TestBoards.solid(8, GlassColor.SAPPHIRE)
        board = TestBoards.withHole(board, 1, 1)
        board = TestBoards.withHole(board, 3, 3)
        board = TestBoards.withHole(board, 5, 5)

        var setsWithSomethingPlayable = 0
        repeat(50) { seed ->
            val generated = generator.nextSet(board, Rng.of(seed.toLong()), 1L)
            if (generated.pieces.any { PlacementRules.hasPlacement(board, it) }) {
                setsWithSomethingPlayable++
            }
        }

        // The single-cell shape must be drawn often enough that a playable set is the norm,
        // not the exception. Anything less would be a real fairness failure.
        assertTrue(
            "only $setsWithSomethingPlayable of 50 deals offered a legal move",
            setsWithSomethingPlayable >= 45,
        )
    }

    @Test
    fun `the generator never prefers a set that cannot be played over one that can`() {
        var board = TestBoards.solid(8, GlassColor.SAPPHIRE)
        board = TestBoards.withHole(board, 1, 1)
        board = TestBoards.withHole(board, 3, 3)

        repeat(20) { seed ->
            val generated = generator.nextSet(board, Rng.of(seed.toLong()), 1L)
            val hasPlayableCandidate = generated.report.placeablePerCandidate.any { it > 0 }
            if (hasPlayableCandidate) {
                assertEquals(
                    "seed $seed chose an unplayable set when a playable one existed",
                    1,
                    generated.report.chosenPlaceableCount,
                )
            }
        }
    }

    @Test
    fun `shape variety covers the library over many deals`() {
        val seen = HashSet<String>()
        repeat(200) { seed ->
            generator.nextSet(Board.empty(8), Rng.of(seed.toLong()), 1L)
                .pieces
                .forEach { seen.add(it.shape.id) }
        }
        val coverage = seen.size.toDouble() / ShapeLibrary.all.size
        assertTrue("only ${"%.0f".format(coverage * 100)}% of shapes appeared", coverage >= 0.9)
        assertTrue("the single cell must appear", seen.contains("dot"))
        assertTrue("small squares must appear", seen.contains("o2"))
    }

    @Test
    fun `colours come from the six glass families and a set is not monochrome`() {
        var multiColourSets = 0
        repeat(40) { seed ->
            val pieces = generator.nextSet(Board.empty(8), Rng.of(seed.toLong()), 1L).pieces
            for (piece in pieces) {
                assertTrue(piece.color in GlassColor.all)
            }
            if (pieces.map { it.color }.toSet().size > 1) multiColourSets++
        }
        assertTrue("sets should not all be a single colour", multiColourSets > 0)
    }

    @Test
    fun `the specials profile is respected`() {
        val normalOnly = generator.nextSet(Board.empty(8), Rng.of(1), 1L, SpecialsProfile.NormalOnly)
        assertTrue(normalOnly.pieces.all { it.material == GlassMaterial.NORMAL })

        var sawSpecial = false
        repeat(30) { seed ->
            val full = generator.nextSet(
                Board.empty(8),
                Rng.of(seed.toLong()),
                1L,
                SpecialsProfile.Full,
            )
            if (full.pieces.any { it.material != GlassMaterial.NORMAL }) sawSpecial = true
        }
        assertTrue("the full profile must be able to deal special glass", sawSpecial)
    }

    @Test
    fun `the rng state after a deal continues the sequence`() {
        val first = generator.nextSet(Board.empty(8), Rng.of(99), 1L)
        val continued = generator.nextSet(
            Board.empty(8),
            Rng.fromState(first.rngStateAfter),
            first.pieces.maxOf { it.instanceId } + 1,
        )
        assertNotEquals(
            first.pieces.map { it.shape.id },
            continued.pieces.map { it.shape.id },
        )
    }

    @Test
    fun `every candidate is evaluated so the report is honest`() {
        val generated = generator.nextSet(Board.empty(8), Rng.of(3), 1L)
        assertEquals(24, generated.report.candidatesEvaluated)
        assertEquals(24, generated.report.placeablePerCandidate.size)
    }
}
