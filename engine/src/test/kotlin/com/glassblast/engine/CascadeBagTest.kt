package com.glassblast.engine

import com.glassblast.engine.fall.CascadeBag
import com.glassblast.engine.fall.CascadePiece
import com.glassblast.engine.fall.CascadeShapes
import com.glassblast.engine.rng.Rng
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The shape bag.
 *
 * A seven-bag is the fairness claim of the falling mode, so it is tested as one: each bag
 * holds every shape exactly once, the deal is reproducible from its seed, and different
 * seeds deal different orders.
 */
class CascadeBagTest {

    @Test
    fun `every shuffled bag holds each shape exactly once`() {
        for (seed in 1L..60L) {
            val bag = CascadeBag.shuffled(Rng.of(seed))
            assertEquals("bag for seed $seed", CascadeShapes.all.indices.toList(), bag.sorted())
        }
    }

    @Test
    fun `seven drawn pieces contain each shape exactly once`() {
        for (seed in 1L..20L) {
            val deal = CascadeBag.deal(
                bag = emptyList(),
                upcoming = emptyList(),
                rngState = seed,
                count = CascadeBag.BAG_SIZE,
            )
            val shapes = deal.upcoming.map { it.shapeIndex }.sorted()
            assertEquals("deal for seed $seed", CascadeShapes.all.indices.toList(), shapes)
            assertTrue("the bag is emptied exactly", deal.bag.isEmpty())
        }
    }

    @Test
    fun `the queue is deterministic for a seed`() {
        val first = CascadeBag.deal(emptyList(), emptyList(), rngState = 424242L)
        val second = CascadeBag.deal(emptyList(), emptyList(), rngState = 424242L)
        assertEquals(first.upcoming, second.upcoming)
        assertEquals(first.bag, second.bag)
        assertEquals(first.rngState, second.rngState)
    }

    @Test
    fun `different seeds deal different orders`() {
        val orders = (1L..25L).map { seed ->
            CascadeBag.deal(emptyList(), emptyList(), rngState = seed).upcoming
        }
        assertTrue("orders must not all be identical", orders.toSet().size > 1)
    }

    @Test
    fun `the queue is filled to the preview length`() {
        val deal = CascadeBag.deal(emptyList(), emptyList(), rngState = 7L)
        assertEquals(CascadeBag.PREVIEW, deal.upcoming.size)
        assertEquals("five from a fresh bag leaves two", 2, deal.bag.size)
    }

    @Test
    fun `a filled queue keeps its pieces and only appends`() {
        val existing = listOf(CascadePiece(0), CascadePiece(1))
        val deal = CascadeBag.deal(
            bag = emptyList(),
            upcoming = existing,
            rngState = 99L,
        )
        assertEquals(CascadeBag.PREVIEW, deal.upcoming.size)
        assertEquals(existing, deal.upcoming.take(2))
    }

    @Test
    fun `one shape never repeats inside a single bag`() {
        val deal = CascadeBag.deal(
            bag = emptyList(),
            upcoming = emptyList(),
            rngState = 2024L,
            count = CascadeBag.BAG_SIZE,
        )
        val shapes = deal.upcoming.map { it.shapeIndex }
        assertEquals(shapes.size, shapes.toSet().size)
    }
}
