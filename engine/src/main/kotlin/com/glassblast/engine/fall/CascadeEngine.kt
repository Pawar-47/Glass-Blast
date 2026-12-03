package com.glassblast.engine.fall

import com.glassblast.engine.core.Cell
import com.glassblast.engine.core.Coord
import com.glassblast.engine.glass.GlassColor
import com.glassblast.engine.piece.PieceShape
import com.glassblast.engine.piece.PlacementRules
import com.glassblast.engine.rules.ShatteredCell

/**
 * The falling-mode engine: the only place a falling piece moves, locks or clears.
 *
 * Two rules shape the whole class:
 *
 * 1. **No clock.** Gravity is driven by the caller passing elapsed milliseconds, which the
 *    engine accumulates in the state. A unit test steps a thousand rows without sleeping, a
 *    restored game resumes at the same speed, and nothing here touches [System.nanoTime].
 * 2. **One definition of "vacant".** Moving, rotating, landing, the ghost, the solver in the
 *    tests and the frame that draws the highlight all ask [FallField.isVacant], so the cell the
 *    player sees is the cell that fills.
 *
 * Everything is a pure function over immutable state.
 */
class CascadeEngine(
    private val scoring: CascadeScoringConfig = CascadeScoringConfig.Default,
) {

    /** Starts a falling game from a configuration. Deterministic for a given seed. */
    fun newGame(config: CascadeConfig): CascadeState {
        val deal = CascadeBag.deal(
            bag = emptyList(),
            upcoming = emptyList(),
            rngState = config.seed,
        )
        val state = CascadeState(
            config = config,
            field = config.field(),
            active = null,
            queue = deal.upcoming,
            bag = deal.bag,
            rngState = deal.rngState,
            level = config.startLevel,
        )
        return spawnNext(state)
    }

    // --- input -------------------------------------------------------------------

    /** Slides the piece sideways. Refused, without changing anything, at a wall or a pane. */
    fun move(state: CascadeState, dx: Int): CascadeInput {
        val active = state.active
        if (!state.isPlaying || active == null || dx == 0) return CascadeInput(state, false)
        val candidate = active.movedTo(active.x + dx, active.y)
        if (!fits(state.field, candidate.form, candidate.x, candidate.y)) {
            return CascadeInput(state, false)
        }
        return CascadeInput(state.copy(active = candidate), true)
    }

    /**
     * Turns the piece, trying a fixed list of kicks in order.
     *
     * Rotation is opt-in data rather than something the rules assume: every falling shape is
     * declared rotatable, and the kick list is fixed and short so a turn is never a surprise.
     */
    fun rotate(state: CascadeState, clockwise: Boolean = true): CascadeInput {
        val active = state.active
        if (!state.isPlaying || active == null) return CascadeInput(state, false)
        val turned = active.rotated(clockwise)
        for (kick in KICKS) {
            val candidate = turned.movedTo(turned.x + kick.first, turned.y + kick.second)
            if (fits(state.field, candidate.form, candidate.x, candidate.y)) {
                return CascadeInput(state.copy(active = candidate), true)
            }
        }
        return CascadeInput(state, false)
    }

    /** One row down on demand, paid per cell. Gravity is unaffected. */
    fun softDrop(state: CascadeState): CascadeInput {
        val active = state.active
        if (!state.isPlaying || active == null) return CascadeInput(state, false)
        val candidate = active.movedTo(active.x, active.y + 1)
        if (!fits(state.field, candidate.form, candidate.x, candidate.y)) {
            return CascadeInput(state, false)
        }
        return CascadeInput(
            state.copy(
                active = candidate,
                score = state.score + scoring.pointsPerSoftDroppedCell,
            ),
            true,
        )
    }

    /** Drops to the landing row and locks immediately. */
    fun hardDrop(state: CascadeState): CascadeStep {
        val active = state.active
        if (!state.isPlaying || active == null) return CascadeStep.idle(state)
        val landing = landingOf(state.field, active)
        val distance = (landing.y - active.y).coerceAtLeast(0)
        val dropped = state.copy(
            active = landing,
            score = state.score + distance * scoring.pointsPerHardDroppedCell,
        )
        val recorder = StepRecorder()
        return recorder.build(lock(dropped, recorder))
    }

    // --- gravity -----------------------------------------------------------------

    /**
     * Advances gravity by [elapsedMs] and locks whatever lands.
     *
     * The loop is bounded: a single call can never take more than [MAX_STEPS_PER_CALL]
     * steps, and a call that reaches the bound discards the accumulator instead of saving it
     * up, so a long stall can never make the piece fall faster than the level allows.
     */
    fun advance(state: CascadeState, elapsedMs: Long): CascadeStep {
        if (!state.isPlaying) return CascadeStep.idle(state)
        val delta = elapsedMs.coerceIn(0L, MAX_ELAPSED_MS)
        var working = state.copy(dropAccumMs = state.dropAccumMs + delta)
        val recorder = StepRecorder()
        var steps = 0

        while (working.isPlaying &&
            working.dropAccumMs >= working.intervalMs &&
            steps < MAX_STEPS_PER_CALL
        ) {
            working = working.copy(dropAccumMs = working.dropAccumMs - working.intervalMs)
            val active = working.active
            if (active == null) {
                working = spawnNext(working)
            } else {
                val lowered = active.movedTo(active.x, active.y + 1)
                working = if (fits(working.field, lowered.form, lowered.x, lowered.y)) {
                    working.copy(active = lowered)
                } else {
                    lock(working, recorder)
                }
            }
            steps++
        }

        if (steps >= MAX_STEPS_PER_CALL) working = working.copy(dropAccumMs = 0)
        return recorder.build(working)
    }

    // --- derived position --------------------------------------------------------

    /** Where the active piece would rest if gravity were applied now. */
    fun ghost(state: CascadeState): ActivePiece? =
        state.active?.let { landingOf(state.field, it) }

    /** The lowest row the piece can reach from where it is. */
    fun landingOf(field: FallField, active: ActivePiece): ActivePiece {
        var y = active.y
        while (fits(field, active.form, active.x, y + 1)) y++
        return active.copy(y = y)
    }

    /**
     * The rows that would clear if the active piece were dropped now. The presentation layer
     * draws this; the rules use the same [FallField.isRowFull], so a highlighted row is a row
     * that will actually clear.
     */
    fun rowsAtLanding(state: CascadeState): List<Int> {
        val landing = ghost(state) ?: return emptyList()
        if (!state.isPlaying) return emptyList()
        val updates = LinkedHashMap<Coord, Cell>()
        for (coord in landing.cells()) updates[coord] = landing.piece.toCell()
        return state.field.withGlass(updates).fullRows()
    }

    fun pause(state: CascadeState): CascadeState =
        if (state.status == FallStatus.PLAYING) state.withStatus(FallStatus.PAUSED) else state

    fun resume(state: CascadeState): CascadeState =
        if (state.status == FallStatus.PAUSED) state.withStatus(FallStatus.PLAYING) else state

    // --- internals ---------------------------------------------------------------

    private fun fits(field: FallField, form: PieceShape, x: Int, y: Int): Boolean {
        for (offset in form.offsets) {
            if (!field.isVacant(x + offset.dx, y + offset.dy)) return false
        }
        return true
    }

    /**
     * Locks the active piece, clears every completed row, scores the result and decides the
     * status before dealing the next piece — the same order the placement engine uses, and for
     * the same reason: a move can complete the objective and top out at once, and the player
     * must be credited for the objective.
     */
    private fun lock(state: CascadeState, recorder: StepRecorder): CascadeState {
        val active = state.active ?: return state
        val form = active.form

        val updates = LinkedHashMap<Coord, Cell>()
        for (coord in PlacementRules.absoluteCells(form, active.x, active.y)) {
            updates[coord] = active.piece.toCell()
        }
        val placed = state.field.withGlass(updates)
        val rows = placed.fullRows()

        val contents = placed.cellsInRows(rows)
        val shattered = contents.glass.map { (coord, cell) -> ShatteredCell(coord, cell) }
        val destroyed = contents.panes
        val cleared = if (rows.isEmpty()) placed else placed.clearedRows(rows)

        val comboAfter = if (rows.isEmpty()) 0 else state.combo + 1
        val lines = state.linesCleared + rows.size
        val levelAfter = levelFor(state.config, lines)

        val award = CascadeScoring.evaluate(
            landedCells = form.cellCount,
            clearedRows = rows.size,
            shatteredCells = shattered.size,
            destroyedPanes = destroyed.size,
            comboAfterClear = comboAfter,
            level = levelAfter,
            config = scoring,
        )
        val score = state.score + award.breakdown.total
        val colorClears = accumulateColors(state.colorClears, shattered)

        val afterLock = state.copy(
            field = cleared,
            active = null,
            score = score,
            linesCleared = lines,
            level = levelAfter,
            combo = comboAfter,
            bestCombo = maxOf(state.bestCombo, comboAfter),
            locks = state.locks + 1,
            dropAccumMs = 0,
            colorClears = colorClears,
            shatteredCells = state.shatteredCells + shattered.size,
        )

        recorder.record(
            rows = rows,
            shattered = shattered,
            destroyed = destroyed,
            award = award,
            levelledUp = levelAfter > state.level,
        )

        val objectiveMet = state.config.objective
            ?.isMet(score, lines, colorClears, afterLock.locks) == true
        if (objectiveMet) return afterLock.copy(status = FallStatus.WON)

        return spawnNext(afterLock)
    }

    private fun spawnNext(state: CascadeState): CascadeState {
        val piece = state.queue.firstOrNull()
            ?: return state.copy(active = null, status = FallStatus.LOST)
        val form = piece.form

        val rest = state.queue.drop(1)
        val deal = CascadeBag.deal(
            bag = state.bag,
            upcoming = rest,
            rngState = state.rngState,
        )
        val staged = state.copy(
            queue = deal.upcoming,
            bag = deal.bag,
            rngState = deal.rngState,
            dropAccumMs = 0,
        )

        val x = spawnColumn(staged.field, form)
            ?: return staged.copy(active = null, status = FallStatus.LOST)
        return staged.copy(active = ActivePiece(piece, x, 0))
    }

    /**
     * The column a new piece appears in: the centre if it fits, then the nearest column
     * outward, alternating left and right.
     *
     * A piece never appears overlapping anything, and a run only ends when *no* column on the
     * board can take the next piece — not merely because the centre column cannot. That is
     * what makes a void in the middle a cost rather than an immediate loss, and it is why a
     * level's data only has to guarantee that every shape has somewhere to appear.
     */
    fun spawnColumn(field: FallField, form: PieceShape): Int? {
        val highest = field.width - form.width
        if (highest < 0) return null
        val centre = highest / 2
        for (step in 0..highest) {
            val x = when {
                step == 0 -> centre
                step % 2 == 1 -> centre - (step + 1) / 2
                else -> centre + step / 2
            }
            if (x in 0..highest && fits(field, form, x, 0)) return x
        }
        return null
    }

    private fun levelFor(config: CascadeConfig, lines: Int): Int {
        val gained = lines / config.linesPerLevel
        return (config.startLevel + gained).coerceIn(config.startLevel, CascadeSpeed.maxLevel)
    }

    private fun accumulateColors(
        previous: Map<GlassColor, Int>,
        shattered: List<ShatteredCell>,
    ): Map<GlassColor, Int> {
        if (shattered.isEmpty()) return previous
        val updated = previous.toMutableMap()
        for (entry in shattered) {
            val color = entry.cell.color
            updated[color] = (updated[color] ?: 0) + 1
        }
        return updated
    }

    private class StepRecorder {
        private var locked = 0
        private val rows = ArrayList<Int>()
        private val shattered = ArrayList<ShatteredCell>()
        private val destroyed = ArrayList<Coord>()
        private val awards = ArrayList<CascadeAward>()
        private var levelUp = false

        fun record(
            rows: List<Int>,
            shattered: List<ShatteredCell>,
            destroyed: List<Coord>,
            award: CascadeAward,
            levelledUp: Boolean,
        ) {
            locked++
            this.rows.addAll(rows)
            this.shattered.addAll(shattered)
            this.destroyed.addAll(destroyed)
            awards.add(award)
            levelUp = levelUp || levelledUp
        }

        fun build(state: CascadeState): CascadeStep = CascadeStep(
            state = state,
            locked = locked,
            clearedRows = rows.toList(),
            shattered = shattered.toList(),
            destroyedObstacles = destroyed.toList(),
            awards = awards.toList(),
            levelUp = levelUp,
        )
    }

    private companion object {
        /** Wall kicks, tried in this order: in place first, then sideways, then up one. */
        val KICKS: List<Pair<Int, Int>> = listOf(
            0 to 0,
            -1 to 0,
            1 to 0,
            -2 to 0,
            2 to 0,
            0 to -1,
            -1 to -1,
            1 to -1,
        )

        const val MAX_STEPS_PER_CALL: Int = 24

        /** A frame that arrives after a stall is worth no more than a fifth of a second. */
        const val MAX_ELAPSED_MS: Long = 200L
    }
}
