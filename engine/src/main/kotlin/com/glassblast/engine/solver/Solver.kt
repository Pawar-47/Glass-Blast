package com.glassblast.engine.solver

import com.glassblast.engine.core.Board
import com.glassblast.engine.core.Coord
import com.glassblast.engine.piece.Piece
import com.glassblast.engine.piece.PieceShape
import com.glassblast.engine.piece.Placement
import com.glassblast.engine.piece.PlacementRules
import com.glassblast.engine.rules.Resolver
import com.glassblast.engine.rules.ResolveRules

/** A legal placement with the value a heuristic agent assigned it. */
data class ScoredPlacement(
    val placement: Placement,
    val piece: Piece,
    val clearedCells: Int,
    val lines: Int,
    val score: Int,
)

/**
 * The placement solver.
 *
 * Answers three questions the rest of the game asks constantly:
 *
 * - can this piece go anywhere?
 * - how many places can it go?
 * - which placement looks best for an automated agent?
 *
 * It is exhaustive and exact — there is no approximation and no depth limit on the board
 * scan, so "no move available" is a certainty rather than a heuristic. It is deliberately
 * *not* a game-tree search: it answers questions about the current position only, and the
 * generator's fairness claim is limited to that same horizon.
 */
object Solver {

    fun hasAnyMove(board: Board, pieces: List<Piece?>): Boolean =
        pieces.any { it != null && PlacementRules.hasPlacement(board, it) }

    fun firstMove(board: Board, pieces: List<Piece?>): Placement? {
        pieces.forEachIndexed { slot, piece ->
            if (piece == null) return@forEachIndexed
            val placement = PlacementRules.firstPlacement(board, piece, slot)
            if (placement != null) return placement
        }
        return null
    }

    fun totalPlacementCount(board: Board, pieces: List<Piece?>): Int =
        pieces.sumOf { piece ->
            if (piece == null) 0 else PlacementRules.placementCount(board, piece.shape)
        }

    fun placementCount(board: Board, shape: PieceShape): Int =
        PlacementRules.placementCount(board, shape)

    /**
     * Every legal placement for every available piece, ranked by immediate value.
     *
     * The evaluation is one-ply: apply, resolve, count what shattered and how many lines
     * went. That is enough to drive a believable automated player for simulations, and it
     * is honest about its blindness — a greedy agent play will not match a thoughtful
     * human, which is exactly why its statistics are only used for smoke-testing fairness.
     */
    fun rankedPlacements(
        board: Board,
        pieces: List<Piece?>,
        rules: ResolveRules = ResolveRules(),
    ): List<ScoredPlacement> {
        val results = ArrayList<ScoredPlacement>()
        pieces.forEachIndexed { slot, piece ->
            if (piece == null) return@forEachIndexed
            for (origin in PlacementRules.legalOrigins(board, piece.shape)) {
                val placement = Placement(slot, origin.x, origin.y)
                val after = PlacementRules.apply(board, piece, placement)
                val resolution = Resolver.resolve(after, rules)
                results.add(
                    ScoredPlacement(
                        placement = placement,
                        piece = piece,
                        clearedCells = resolution.shatteredCount,
                        lines = resolution.totalLines,
                        score = evaluationScore(board, after, resolution),
                    ),
                )
            }
        }
        return results.sortedWith(
            compareByDescending<ScoredPlacement> { it.score }
                .thenByDescending { it.lines }
                .thenByDescending { it.clearedCells }
                .thenBy { it.placement.y }
                .thenBy { it.placement.x },
        )
    }

    fun bestPlacement(
        board: Board,
        pieces: List<Piece?>,
        rules: ResolveRules = ResolveRules(),
    ): ScoredPlacement? = rankedPlacements(board, pieces, rules).firstOrNull()

    /**
     * Weighted one-ply heuristic. Clearing glass dominates, lines are worth more than the
     * glass they remove (they keep the board playable), and leaving the board fragmented —
     * many isolated single empty cells — is penalised because those holes are unusable.
     */
    private fun evaluationScore(
        before: Board,
        after: Board,
        resolution: com.glassblast.engine.rules.Resolution,
    ): Int {
        var score = resolution.shatteredCount * 10
        score += resolution.totalLines * 60
        score += resolution.waves * 25
        score += resolution.prismActivations * 35
        score += resolution.explosiveActivations * 30
        score -= isolatedHoles(after) * 12
        score += filledNeighbourBonus(after) / 3
        return score
    }

    /** Empty cells with all four orthogonal neighbours occupied — the deadest holes. */
    fun isolatedHoles(board: Board): Int {
        var holes = 0
        for (y in 0 until board.height) {
            for (x in 0 until board.width) {
                if (!board.isEmptyAt(x, y)) continue
                var blocked = 0
                if (isOccupiedOrEdge(board, x, y - 1)) blocked++
                if (isOccupiedOrEdge(board, x, y + 1)) blocked++
                if (isOccupiedOrEdge(board, x - 1, y)) blocked++
                if (isOccupiedOrEdge(board, x + 1, y)) blocked++
                if (blocked == 4) holes++
            }
        }
        return holes
    }

    private fun isOccupiedOrEdge(board: Board, x: Int, y: Int): Boolean =
        !board.inBounds(x, y) || board.cellAt(x, y).isOccupied

    /** Counts occupied orthogonal pairs — a cheap proxy for how "solid" the board is. */
    private fun filledNeighbourBonus(board: Board): Int {
        var pairs = 0
        for (y in 0 until board.height) {
            for (x in 0 until board.width) {
                if (board.isEmptyAt(x, y)) continue
                if (x + 1 < board.width && board.cellAt(x + 1, y).isOccupied) pairs++
                if (y + 1 < board.height && board.cellAt(x, y + 1).isOccupied) pairs++
            }
        }
        return pairs
    }

    /** Convenience for tests and the hint feature. */
    fun placementsFor(board: Board, piece: Piece, slot: Int): List<Coord> =
        PlacementRules.legalOrigins(board, piece.shape)
}
