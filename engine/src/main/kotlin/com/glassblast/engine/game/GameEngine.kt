package com.glassblast.engine.game

import com.glassblast.engine.core.Board
import com.glassblast.engine.core.Cell
import com.glassblast.engine.core.Coord
import com.glassblast.engine.generator.FairnessReport
import com.glassblast.engine.generator.GeneratorConfig
import com.glassblast.engine.generator.PieceGenerator
import com.glassblast.engine.glass.GlassMaterial
import com.glassblast.engine.piece.Piece
import com.glassblast.engine.piece.PieceShape
import com.glassblast.engine.piece.Placement
import com.glassblast.engine.piece.PlacementRules
import com.glassblast.engine.piece.ShapeLibrary
import com.glassblast.engine.rng.Rng
import com.glassblast.engine.rules.ResolveRules
import com.glassblast.engine.rules.Resolver
import com.glassblast.engine.rules.Scoring
import com.glassblast.engine.rules.ScoringConfig
import com.glassblast.engine.solver.Solver

/**
 * The game engine: the only place a move is applied.
 *
 * Every entry point is a pure function over immutable state, so the same call sequence
 * produces the same game on the JVM in a unit test and on a phone in a Compose screen.
 * There is no Android type anywhere below this point, no clock, and no I/O.
 */
class GameEngine(
    shapes: List<PieceShape> = ShapeLibrary.all,
    private val resolveRules: ResolveRules = ResolveRules(),
    private val scoringConfig: ScoringConfig = ScoringConfig.Default,
    generatorConfig: GeneratorConfig = GeneratorConfig(),
) {

    private val generator = PieceGenerator(shapes, generatorConfig)

    /** Starts a game from a configuration. Deterministic for a given seed. */
    fun newGame(config: GameConfig): GameSession {
        val board = if (config.startingBoard.isEmpty()) {
            Board.empty(config.boardSize)
        } else {
            Board.painted(config.boardSize, config.startingBoard)
        }

        val rng = Rng.of(config.seed)
        val generated = generator.nextSet(
            board = board,
            rng = rng,
            firstInstanceId = 1L,
            profile = config.specials,
        )

        val state = GameState(
            config = config,
            board = board,
            slots = generated.pieces,
            undosLeft = config.effectiveUndoAllowance,
            rngState = generated.rngStateAfter,
            nextPieceId = 1L + PieceGenerator.DOCK_SIZE,
        )
        return checkStatus(GameSession(state, emptyList()))
    }

    /**
     * Resolves the status of a session the game is entering, not one it has just moved in.
     *
     * [place] decides the status after every move, which is correct — but three entry points
     * never passed through it: a restored save, a resumed pause, and a game started on a
     * painted board. Each could therefore sit in a **playing** session whose dock has no
     * legal move at all: every drop is refused by the very rule that should end the game,
     * and no move is ever applied, so no game over is ever decided. The board looked
     * playable, the piece would not land, and the game did not end.
     *
     * This is the same decision as [place]'s last step, made available to those entry
     * points. A paused session is normalised to playing first — a save written while the
     * pause sheet was open is not a frozen game — and then:
     *
     * - the objective or the move limit decides a win or a loss;
     * - if any remaining piece has a legal origin, the session keeps playing;
     * - if none has, a non-zen game is lost and a zen game breathes instead, exactly as
     *   a move would have done.
     */
    fun checkStatus(session: GameSession): GameSession {
        val state = session.state
        when (state.status) {
            GameStatus.WON, GameStatus.LOST -> return session
            GameStatus.PLAYING, GameStatus.PAUSED -> Unit
        }

        if (state.config.objective?.isMet(
                state.score,
                state.linesCleared,
                state.colorClears,
                state.moves,
            ) == true
        ) {
            return session.copy(state = state.withStatus(GameStatus.WON))
        }
        if (state.config.moveLimit?.let { state.moves >= it } == true) {
            return session.copy(state = state.withStatus(GameStatus.LOST))
        }

        val hasMove = state.slots.any {
            it != null && PlacementRules.hasPlacement(state.board, it)
        }
        if (hasMove) {
            return if (state.status == GameStatus.PAUSED) {
                session.copy(state = state.withStatus(GameStatus.PLAYING))
            } else {
                session
            }
        }

        if (state.config.mode == GameMode.ZEN) {
            val refreshed = zenRefresh(
                board = state.board,
                slots = state.slots,
                rng = Rng.fromState(state.rngState),
                nextPieceId = state.nextPieceId,
                config = state.config,
            )
            return session.copy(
                state = state.copy(
                    board = refreshed.board,
                    slots = refreshed.slots,
                    rngState = refreshed.rngState,
                    nextPieceId = refreshed.nextPieceId,
                    status = GameStatus.PLAYING,
                ),
            )
        }
        return session.copy(state = state.withStatus(GameStatus.LOST))
    }

    /**
     * Applies a placement and resolves the board.
     *
     * Order is fixed: place, thaw frosted neighbours, resolve clears and chains, score,
     * advance the dock, then decide the status. The status is decided last because a move
     * can complete an objective and empty the dock at once, and the player must be credited
     * for the objective, not punished by a refill check.
     */
    fun place(session: GameSession, placement: Placement): MoveResult {
        val state = session.state
        check(state.status == GameStatus.PLAYING) { "The game is ${state.status}" }
        val piece = state.slots.getOrNull(placement.slot)
            ?: throw IllegalArgumentException("Dock slot ${placement.slot} is empty")
        require(PlacementRules.canPlace(state.board, piece.shape, placement.x, placement.y)) {
            "Illegal placement of ${piece.shape.id} at (${placement.x}, ${placement.y})"
        }

        // 1. Place.
        val boardAfterPlacement = PlacementRules.apply(state.board, piece, placement)
        val placedCoords = PlacementRules.absoluteCells(piece.shape, placement.x, placement.y)

        // 2. Frosted glass beside the new piece thaws into clear glass.
        val thaw = thawedCells(boardAfterPlacement, placedCoords)
        val boardAfterThaw = if (thaw.isEmpty()) {
            boardAfterPlacement
        } else {
            boardAfterPlacement.withAll(thaw)
        }

        // 3. Resolve every clear, special and chain reaction in one deterministic pass.
        val resolution = Resolver.resolve(boardAfterThaw, resolveRules)

        // 4. Score.
        val comboAfter = if (resolution.didClear) state.combo + 1 else 0
        val boardEmpty = resolution.board.occupiedCount() == 0
        val breakdown = Scoring.evaluate(
            placedCells = piece.cellCount,
            resolution = resolution,
            comboAfterClear = comboAfter,
            boardEmptyAfter = boardEmpty,
            config = scoringConfig,
        )

        val score = state.score + breakdown.total
        val lines = state.linesCleared + resolution.totalLines
        val colorClears = accumulateColors(state.colorClears, resolution)

        // 5. Consume the piece and refill the dock when it empties.
        val slots = state.slots.toMutableList()
        slots[placement.slot] = null
        var rngState = state.rngState
        var nextPieceId = state.nextPieceId
        if (slots.all { it == null }) {
            val rng = Rng.fromState(state.rngState)
            val generated = generator.nextSet(
                board = resolution.board,
                rng = rng,
                firstInstanceId = nextPieceId,
                profile = state.config.specials,
            )
            slots.clear()
            slots.addAll(generated.pieces)
            rngState = generated.rngStateAfter
            nextPieceId += PieceGenerator.DOCK_SIZE
        }

        var board = resolution.board
        val moves = state.moves + 1
        var status = GameStatus.PLAYING
        var zenRefreshed = false

        val objectiveMet = state.config.objective?.isMet(score, lines, colorClears, moves) == true
        val outOfMoves = state.config.moveLimit?.let { moves >= it } == true

        when {
            objectiveMet -> status = GameStatus.WON
            outOfMoves -> status = GameStatus.LOST
            else -> {
                val hasMove = slots.any { it != null && PlacementRules.hasPlacement(board, it) }
                if (!hasMove) {
                    if (state.config.mode == GameMode.ZEN) {
                        val refreshed = zenRefresh(board, slots, Rng.fromState(rngState), nextPieceId, state.config)
                        board = refreshed.board
                        slots.clear()
                        slots.addAll(refreshed.slots)
                        rngState = refreshed.rngState
                        nextPieceId = refreshed.nextPieceId
                        zenRefreshed = true
                    } else {
                        status = GameStatus.LOST
                    }
                }
            }
        }

        val nextState = state.copy(
            board = board,
            slots = slots.toList(),
            score = score,
            combo = comboAfter,
            bestCombo = maxOf(state.bestCombo, comboAfter),
            moves = moves,
            linesCleared = lines,
            cellsCleared = state.cellsCleared + resolution.shatteredCount,
            colorClears = colorClears,
            undosLeft = state.undosLeft,
            status = status,
            rngState = rngState,
            nextPieceId = nextPieceId,
        )

        val undoStack = (session.undoStack + state).takeLast(state.config.effectiveUndoAllowance)

        return MoveResult(
            session = GameSession(nextState, undoStack),
            placement = placement,
            placedColor = piece.color,
            resolution = resolution,
            breakdown = breakdown,
            thawedCells = thaw.keys.toList(),
            comboAfter = comboAfter,
            boardCleared = boardEmpty,
            zenRefreshed = zenRefreshed,
            status = status,
        )
    }

    /** Restores the position before the last move. Returns null when undo is unavailable. */
    fun undo(session: GameSession): GameSession? {
        val previous = session.undoStack.lastOrNull() ?: return null
        val current = session.state
        if (current.undosLeft <= 0) return null
        return GameSession(
            state = previous.copy(undosLeft = (current.undosLeft - 1).coerceAtLeast(0)),
            undoStack = session.undoStack.dropLast(1),
        )
    }

    /** Optional assistance: the solver's best single move, or null when the board is stuck. */
    fun hint(session: GameSession): Placement? =
        Solver.bestPlacement(session.state.board, session.state.slots, resolveRules)?.placement

    fun isStuck(state: GameState): Boolean = !state.hasAvailableMove

    /** Fairness detail of the most recent refill is not stored on state, only used in tests. */
    fun generateForAnalysis(board: Board, seed: Long, nextPieceId: Long): FairnessReport {
        val generated = generator.nextSet(
            board = board,
            rng = Rng.of(seed),
            firstInstanceId = nextPieceId,
        )
        return generated.report
    }

    // --- internals ---------------------------------------------------------------

    private fun accumulateColors(
        previous: Map<com.glassblast.engine.glass.GlassColor, Int>,
        resolution: com.glassblast.engine.rules.Resolution,
    ): Map<com.glassblast.engine.glass.GlassColor, Int> {
        if (resolution.shattered.isEmpty()) return previous
        val updated = previous.toMutableMap()
        for (entry in resolution.shattered) {
            val color = entry.cell.color
            updated[color] = (updated[color] ?: 0) + 1
        }
        return updated
    }

    private fun thawedCells(after: Board, placed: List<Coord>): Map<Coord, Cell> {
        val result = LinkedHashMap<Coord, Cell>()
        for (coord in placed) {
            for (offset in NEIGHBOURS) {
                val target = Coord(coord.x + offset.x, coord.y + offset.y)
                if (!after.inBounds(target.x, target.y)) continue
                val cell = after.cellAt(target)
                if (cell.isEmpty) continue
                if (cell.material != GlassMaterial.FROSTED) continue
                result[target] = cell.withMaterial(GlassMaterial.NORMAL)
            }
        }
        return result
    }

    /**
     * Zen has no game over. When the dock cannot be placed, the two lowest rows breathe
     * away and a fresh dock is drawn, repeating until the board is playable again. The loop
     * is bounded so a pathological position can always resolve, and the last resort clears
     * the board rather than trapping the player.
     */
    private fun zenRefresh(
        board: Board,
        slots: List<Piece?>,
        rng: Rng,
        nextPieceId: Long,
        config: GameConfig,
    ): ZenRefresh {
        var working = board
        var workingSlots = slots.toMutableList()
        var id = nextPieceId

        repeat(ZEN_REFRESH_ATTEMPTS) {
            val breathRows = minOf(ZEN_BREATH_ROWS, working.height)
            val coords = ArrayList<Coord>()
            for (y in working.height - breathRows until working.height) {
                coords.addAll(working.rowCoords(y))
            }
            working = working.clearedAt(coords)

            val generated = generator.nextSet(
                board = working,
                rng = rng,
                firstInstanceId = id,
                profile = config.specials,
            )
            id += PieceGenerator.DOCK_SIZE
            workingSlots = generated.pieces.toMutableList()

            val playable = workingSlots.any {
                it != null && PlacementRules.hasPlacement(working, it)
            }
            if (playable) {
                return ZenRefresh(working, workingSlots, rng.stateValue, id)
            }
        }

        // Last resort: an empty board can always take at least one piece.
        val empty = Board.empty(working.width, working.height)
        val generated = generator.nextSet(
            board = empty,
            rng = rng,
            firstInstanceId = id,
            profile = config.specials,
        )
        return ZenRefresh(empty, generated.pieces.toMutableList(), rng.stateValue, id + PieceGenerator.DOCK_SIZE)
    }

    private data class ZenRefresh(
        val board: Board,
        val slots: List<Piece?>,
        val rngState: Long,
        val nextPieceId: Long,
    )

    private companion object {
        const val ZEN_BREATH_ROWS = 2
        const val ZEN_REFRESH_ATTEMPTS = 3

        val NEIGHBOURS = listOf(
            Coord(0, -1),
            Coord(-1, 0),
            Coord(1, 0),
            Coord(0, 1),
        )
    }
}
