package com.glassblast.engine.agent

import com.glassblast.engine.game.GameConfig
import com.glassblast.engine.game.GameEngine
import com.glassblast.engine.game.GameMode
import com.glassblast.engine.game.GameSession
import com.glassblast.engine.game.GameStatus
import com.glassblast.engine.piece.PieceShape
import com.glassblast.engine.piece.ShapeLibrary
import com.glassblast.engine.solver.Solver

/** The outcome of one simulated game. */
data class GameRecord(
    val seed: Long,
    val score: Int,
    val moves: Int,
    val lines: Int,
    val cellsCleared: Int,
    val endedByBoardFull: Boolean,
    val shapeFrequency: Map<String, Int>,
)

/**
 * Aggregate statistics over many simulated games.
 *
 * These numbers are the only honest basis for a claim about the generator: they say how a
 * greedy one-ply agent fares, not how a thinking human does. A human plays better than this
 * agent, so treat every figure here as a conservative floor.
 */
data class SimulationResult(
    val games: Int,
    val meanScore: Double,
    val medianScore: Int,
    val minScore: Int,
    val maxScore: Int,
    val meanMoves: Double,
    val meanLines: Double,
    val boardFullShare: Double,
    val shapeFrequency: Map<String, Int>,
) {
    val totalPiecesSeen: Int get() = shapeFrequency.values.sum()

    /** Share of pieces that were each shape, most common first. */
    fun shapeDistribution(): List<Pair<String, Double>> {
        val total = totalPiecesSeen.toDouble()
        if (total == 0.0) return emptyList()
        return shapeFrequency.entries
            .sortedByDescending { it.value }
            .map { it.key to it.value / total }
    }

    fun summaryLine(): String = buildString {
        append("games=$games")
        append(" meanScore=${"%.0f".format(meanScore)}")
        append(" medianScore=$medianScore")
        append(" range=$minScore..$maxScore")
        append(" meanMoves=${"%.1f".format(meanMoves)}")
        append(" meanLines=${"%.1f".format(meanLines)}")
        append(" boardFull=${"%.0f".format(boardFullShare * 100)}%")
    }
}

/**
 * Headless gameplay simulation.
 *
 * Used by the tests to answer questions no unit test of a single function can: does a game
 * actually last an interesting number of moves, does the generator ever hand out a set that
 * cannot be placed, and does the shape mix drift over a long session. It also gives a
 * reproducible performance smoke test — a few hundred full games run in a fraction of a
 * second on a JVM, which tells us the engine has no accidental exponential path.
 */
object Simulation {

    fun playOne(
        engine: GameEngine,
        config: GameConfig,
        maxMoves: Int = if (config.mode == GameMode.ZEN) 400 else 5000,
    ): GameRecord {
        var session = engine.newGame(config)
        val frequency = HashMap<String, Int>()
        var boardFull = false

        var guard = 0
        while (session.state.status == GameStatus.PLAYING && guard < maxMoves) {
            guard++
            for (piece in session.state.availablePieces) {
                frequency[piece.shape.id] = (frequency[piece.shape.id] ?: 0) + 1
            }
            val best = Solver.bestPlacement(session.state.board, session.state.slots)
            if (best == null) {
                boardFull = true
                break
            }
            val result = engine.place(session, best.placement)
            session = result.session
            if (result.status == GameStatus.LOST) {
                boardFull = true
            }
        }

        val state = session.state
        return GameRecord(
            seed = config.seed,
            score = state.score,
            moves = state.moves,
            lines = state.linesCleared,
            cellsCleared = state.cellsCleared,
            endedByBoardFull = boardFull || state.status == GameStatus.LOST,
            shapeFrequency = frequency,
        )
    }

    fun run(
        engine: GameEngine,
        games: Int,
        configFor: (Int) -> GameConfig,
    ): SimulationResult {
        val records = ArrayList<GameRecord>(games)
        val frequency = HashMap<String, Int>()
        for (index in 0 until games) {
            val record = playOne(engine, configFor(index))
            records.add(record)
            for ((id, count) in record.shapeFrequency) {
                frequency[id] = (frequency[id] ?: 0) + count
            }
        }
        val scores = records.map { it.score }.sorted()
        return SimulationResult(
            games = games,
            meanScore = scores.average(),
            medianScore = scores.getOrElse(scores.size / 2) { 0 },
            minScore = scores.firstOrNull() ?: 0,
            maxScore = scores.lastOrNull() ?: 0,
            meanMoves = records.map { it.moves }.average(),
            meanLines = records.map { it.lines }.average(),
            boardFullShare = records.count { it.endedByBoardFull }.toDouble() / games,
            shapeFrequency = frequency,
        )
    }

    /** Every shape the library offers, for coverage assertions. */
    fun libraryShapeIds(): List<String> = ShapeLibrary.all.map(PieceShape::id)
}
