package com.glassblast.engine.generator

import com.glassblast.engine.core.Board
import com.glassblast.engine.glass.GlassColor
import com.glassblast.engine.glass.GlassMaterial
import com.glassblast.engine.piece.Piece
import com.glassblast.engine.piece.PieceShape
import com.glassblast.engine.piece.PlacementRules
import com.glassblast.engine.piece.ShapeLibrary
import com.glassblast.engine.rng.Rng

/**
 * How much of a generated set has to fit before it is accepted.
 *
 * The policy is deliberately generous and completely open — there is no hidden difficulty
 * adjustment, no "you have played long enough" penalty, and nothing that reacts to an
 * advert. The generator looks at the board, draws candidates, and prefers candidates whose
 * pieces can actually be placed. When a board is so full that nothing fits, it says so and
 * the player's game ends, which is a fair loss caused by their own decisions.
 */
data class FairnessConfig(
    /** A candidate set is rejected outright when fewer than this many pieces can be placed. */
    val minimumPlaceablePieces: Int = 1,

    /** Prefer sets where at least this many pieces fit, if any candidate offers it. */
    val preferredPlaceablePieces: Int = 2,

    /** Reject a candidate that repeats one shape in all three slots. */
    val rejectTripleRepeat: Boolean = true,
)

data class GeneratorConfig(
    /** Candidate sets drawn per refill. More candidates = fairer, at a fixed CPU cost. */
    val candidateSets: Int = 24,
    val fairness: FairnessConfig = FairnessConfig(),
)

/** What the generator did, kept for tests, telemetry and the fairness report. */
data class FairnessReport(
    val candidatesEvaluated: Int,
    val placeablePerCandidate: List<Int>,
    val chosenPlaceableCount: Int,
)

data class GeneratedSet(
    val pieces: List<Piece>,
    val rngStateAfter: Long,
    val report: FairnessReport,
)

/**
 * The block generator.
 *
 * Random alone is not enough: three pieces drawn uniformly from a 33-shape library will
 * regularly produce a set that cannot fit a half-full board, which reads as unfair even
 * though it is statistically "random". This generator draws a fixed number of candidate
 * sets, filters them through the real placement rules, and only then chooses — so the
 * player's sense of fairness matches the code.
 *
 * It is fully deterministic given (board, rng state), which is what makes the Daily
 * Challenge identical for every player and the generator tests reproducible.
 */
class PieceGenerator(
    private val shapes: List<PieceShape> = ShapeLibrary.all,
    private val config: GeneratorConfig = GeneratorConfig(),
) {

    private val totalWeight: Int = shapes.sumOf { it.weight }

    fun nextSet(
        board: Board,
        rng: Rng,
        firstInstanceId: Long,
        profile: SpecialsProfile = SpecialsProfile(),
        recentShapeIds: List<String> = emptyList(),
    ): GeneratedSet {
        val candidates = ArrayList<List<Piece>>(config.candidateSets)
        val placeableCounts = ArrayList<Int>(config.candidateSets)

        repeat(config.candidateSets) {
            val pieces = drawSet(rng, firstInstanceId, profile, recentShapeIds)
            candidates.add(pieces)
            placeableCounts.add(pieces.count { PlacementRules.hasPlacement(board, it) })
        }

        val fairness = config.fairness
        val usable = candidates.indices.filter { index ->
            placeableCounts[index] >= fairness.minimumPlaceablePieces
        }

        val pool: List<Int> = if (usable.isEmpty()) {
            candidates.indices.toList()
        } else {
            usable
        }

        // Among the pool, prefer sets that clear the comfortable threshold.
        val comfortable = pool.filter { placeableCounts[it] >= fairness.preferredPlaceablePieces }
        val finalPool = if (comfortable.isEmpty()) pool else comfortable

        val chosenIndex = finalPool[rng.nextInt(finalPool.size)]
        val chosenPieces = candidates[chosenIndex]

        return GeneratedSet(
            pieces = chosenPieces,
            rngStateAfter = rng.stateValue,
            report = FairnessReport(
                candidatesEvaluated = candidates.size,
                placeablePerCandidate = placeableCounts,
                chosenPlaceableCount = placeableCounts[chosenIndex],
            ),
        )
    }

    // --- internal ---------------------------------------------------------------

    private fun drawSet(
        rng: Rng,
        firstInstanceId: Long,
        profile: SpecialsProfile,
        recentShapeIds: List<String>,
    ): List<Piece> {
        val used = ArrayList<String>(3)
        val pieces = ArrayList<Piece>(3)
        for (slot in 0 until DOCK_SIZE) {
            var shape = drawShape(rng, used, recentShapeIds)
            var attempts = 0
            while (config.fairness.rejectTripleRepeat &&
                used.count { it == shape.id } >= 2 &&
                attempts < MAX_REDRAW
            ) {
                shape = drawShape(rng, used, recentShapeIds)
                attempts++
            }
            used.add(shape.id)
            pieces.add(
                Piece(
                    instanceId = firstInstanceId + slot,
                    shape = shape,
                    color = drawColor(rng, pieces),
                    material = drawMaterial(rng, profile),
                ),
            )
        }
        return pieces
    }

    private fun drawShape(rng: Rng, used: List<String>, recentShapeIds: List<String>): PieceShape {
        var roll = rng.nextInt(totalWeight)
        for (shape in shapes) {
            roll -= shape.weight
            if (roll < 0) return shape
        }
        return shapes.last()
    }

    private fun drawColor(rng: Rng, alreadyDrawn: List<Piece>): GlassColor {
        val palette = GlassColor.spawnable
        var candidate = palette[rng.nextInt(palette.size)]
        var attempts = 0
        // Two pieces of the same colour in one set is fine; three is monotonous.
        while (attempts < MAX_REDRAW && alreadyDrawn.count { it.color == candidate } >= 2) {
            candidate = palette[rng.nextInt(palette.size)]
            attempts++
        }
        return candidate
    }

    private fun drawMaterial(rng: Rng, profile: SpecialsProfile): GlassMaterial {
        val entries = profile.materialWeights.entries
            .filter { it.value > 0 }
            .sortedBy { it.key.id }
        if (entries.isEmpty()) return GlassMaterial.NORMAL
        val total = entries.sumOf { it.value }
        var roll = rng.nextInt(total)
        for (entry in entries) {
            roll -= entry.value
            if (roll < 0) return entry.key
        }
        return entries.last().key
    }

    companion object {
        const val DOCK_SIZE: Int = 3
        private const val MAX_REDRAW: Int = 6
    }
}

/**
 * Which special materials may appear on generated pieces, and how often.
 *
 * The default profile is pure normal glass: a first-time player never meets a special
 * material in Classic Blast. Levels and later modes raise the weights, so the mechanic is
 * introduced by the game's own progression rather than dumped on the player at once.
 */
data class SpecialsProfile(
    val materialWeights: Map<GlassMaterial, Int> = mapOf(GlassMaterial.NORMAL to 100),
) {
    companion object {
        val NormalOnly: SpecialsProfile = SpecialsProfile()

        /** Introduced in the mid Glass Journey levels. */
        val Gentle: SpecialsProfile = SpecialsProfile(
            mapOf(
                GlassMaterial.NORMAL to 82,
                GlassMaterial.REINFORCED to 10,
                GlassMaterial.FROSTED to 8,
            ),
        )

        /** Prism and explosive arrive only once the board vocabulary is established. */
        val Full: SpecialsProfile = SpecialsProfile(
            mapOf(
                GlassMaterial.NORMAL to 70,
                GlassMaterial.REINFORCED to 10,
                GlassMaterial.FROSTED to 8,
                GlassMaterial.PRISM to 7,
                GlassMaterial.EXPLOSIVE to 5,
            ),
        )
    }
}
