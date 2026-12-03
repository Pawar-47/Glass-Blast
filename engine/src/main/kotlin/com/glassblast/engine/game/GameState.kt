package com.glassblast.engine.game

import com.glassblast.engine.core.Board
import com.glassblast.engine.glass.GlassColor
import com.glassblast.engine.piece.Piece
import com.glassblast.engine.piece.Placement
import com.glassblast.engine.rules.Resolution
import com.glassblast.engine.rules.ScoreBreakdown
import com.glassblast.engine.solver.Solver

/**
 * The complete logical position of a game.
 *
 * Everything needed to draw the board, resume after the process is killed, and undo a move
 * lives here. Nothing visual does. The state is immutable, so a snapshot is free and undo
 * is exact rather than reconstructed.
 */
data class GameState(
    val config: GameConfig,
    val board: Board,
    val slots: List<Piece?>,
    val score: Int = 0,
    val combo: Int = 0,
    val bestCombo: Int = 0,
    val moves: Int = 0,
    val linesCleared: Int = 0,
    val cellsCleared: Int = 0,
    val colorClears: Map<GlassColor, Int> = emptyMap(),
    val undosLeft: Int = config.effectiveUndoAllowance,
    val status: GameStatus = GameStatus.PLAYING,
    /** RNG state after the last dock refill — the continuation of the piece sequence. */
    val rngState: Long = config.seed,
    val nextPieceId: Long = 1L,
) {
    val availablePieces: List<Piece> get() = slots.filterNotNull()

    val isPlaying: Boolean get() = status == GameStatus.PLAYING

    /** True while at least one piece in the dock still has a legal origin. */
    val hasAvailableMove: Boolean get() = Solver.hasAnyMove(board, slots)

    val moveLimitRemaining: Int?
        get() = config.moveLimit?.let { (it - moves).coerceAtLeast(0) }

    val objectiveProgress: ObjectiveProgress?
        get() {
            val objective = config.objective ?: return null
            val current = objective.progress(score, linesCleared, colorClears, moves)
            return ObjectiveProgress(
                title = objective.title(),
                detail = objective.describe(score, linesCleared, colorClears, moves),
                current = current,
                target = objective.target,
                isMet = current >= objective.target,
            )
        }

    fun withStatus(newStatus: GameStatus): GameState = copy(status = newStatus)

    companion object {
        const val DOCK_SIZE: Int = 3
    }
}

/**
 * A game plus its undo history.
 *
 * Undo is a stack of whole previous states rather than an inverse-operation log: a state is
 * a board (81 ints) and a handful of counters, so the memory cost is negligible and the
 * correctness guarantee is exact — there is no way for an undo to restore a board but not
 * a combo, or to hand out a reward twice.
 */
data class GameSession(
    val state: GameState,
    val undoStack: List<GameState> = emptyList(),
) {
    val canUndo: Boolean
        get() = undoStack.isNotEmpty() &&
            state.undosLeft > 0 &&
            state.status == GameStatus.PLAYING

    val undoDepth: Int get() = undoStack.size
}

/**
 * The result of one placement, carrying everything the presentation layer needs to animate
 * and speak about it — without the UI having to re-derive any rule.
 */
data class MoveResult(
    val session: GameSession,
    val placement: Placement,
    val placedColor: GlassColor,
    val resolution: Resolution,
    val breakdown: ScoreBreakdown,
    val thawedCells: List<com.glassblast.engine.core.Coord>,
    val comboAfter: Int,
    val boardCleared: Boolean,
    val zenRefreshed: Boolean,
    val status: GameStatus,
) {
    val state: GameState get() = session.state

    val totalLines: Int get() = resolution.totalLines

    val didClear: Boolean get() = resolution.didClear
}
