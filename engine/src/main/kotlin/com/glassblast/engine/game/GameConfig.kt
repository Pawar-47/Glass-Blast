package com.glassblast.engine.game

import com.glassblast.engine.core.Board
import com.glassblast.engine.core.PresetCell
import com.glassblast.engine.generator.SpecialsProfile
import com.glassblast.engine.glass.GlassColor

/** The five launch modes. They share one board vocabulary; Cascade has its own fall. */
enum class GameMode(val displayName: String, val tagline: String) {
    CLASSIC(
        displayName = "Classic Blast",
        tagline = "Endless play. Clear lines until the board fills.",
    ),
    JOURNEY(
        displayName = "Glass Journey",
        tagline = "Hand-built levels, each with its own objective.",
    ),
    DAILY(
        displayName = "Daily Challenge",
        tagline = "One shared puzzle a day, the same for everyone.",
    ),
    ZEN(
        displayName = "Zen Glass",
        tagline = "No game over. Place, clear, breathe.",
    ),
    CASCADE(
        displayName = "Falling Blocks",
        tagline = "Blocks fall from above. Steer, rotate, drop, clear.",
    ),
    ;

    val isEndless: Boolean get() = this == CLASSIC || this == ZEN
}

enum class GameStatus { PLAYING, PAUSED, WON, LOST }

/**
 * A level or mode objective, expressed as data so the level library is a table rather than
 * a set of bespoke rule classes.
 */
enum class ObjectiveKind { REACH_SCORE, CLEAR_LINES, CLEAR_COLOR, SURVIVE_MOVES }

data class Objective(
    val kind: ObjectiveKind,
    val target: Int,
    val color: GlassColor? = null,
) {
    fun progress(score: Int, lines: Int, colorClears: Map<GlassColor, Int>, moves: Int): Int =
        when (kind) {
            ObjectiveKind.REACH_SCORE -> score
            ObjectiveKind.CLEAR_LINES -> lines
            ObjectiveKind.CLEAR_COLOR -> colorClears[color ?: GlassColor.RUBY] ?: 0
            ObjectiveKind.SURVIVE_MOVES -> moves
        }

    fun isMet(score: Int, lines: Int, colorClears: Map<GlassColor, Int>, moves: Int): Boolean =
        progress(score, lines, colorClears, moves) >= target

    fun title(): String = when (kind) {
        ObjectiveKind.REACH_SCORE -> "Reach $target points"
        ObjectiveKind.CLEAR_LINES -> "Clear $target lines"
        ObjectiveKind.CLEAR_COLOR ->
            "Shatter $target ${(color ?: GlassColor.RUBY).displayName.lowercase()} glass"
        ObjectiveKind.SURVIVE_MOVES -> "Survive $target moves"
    }

    /** Goal text with live progress, e.g. "Ruby glass 7 of 12". */
    fun describe(score: Int, lines: Int, colorClears: Map<GlassColor, Int>, moves: Int): String {
        val current = progress(score, lines, colorClears, moves).coerceAtMost(target)
        return when (kind) {
            ObjectiveKind.CLEAR_COLOR ->
                "${(color ?: GlassColor.RUBY).displayName} glass $current of $target"
            else -> "$current of $target"
        }
    }
}

/**
 * Everything that distinguishes one game from another.
 *
 * A configuration carries its own seed and its own starting board, so a level, a daily
 * puzzle and a plain Classic run are all "the same thing" to the engine — and a saved game
 * that records only this plus the live state is completely reproducible.
 */
data class GameConfig(
    val mode: GameMode,
    val seed: Long,
    val boardSize: Int = Board.DEFAULT_SIZE,
    val undosAllowed: Int = 3,
    val moveLimit: Int? = null,
    val objective: Objective? = null,
    val specials: SpecialsProfile = SpecialsProfile.NormalOnly,
    val startingBoard: List<PresetCell> = emptyList(),
    val levelId: Int? = null,
    val title: String = "",
    val subtitle: String = "",
) {
    /** Zen has no failure state, so its undo is unrestricted rather than rationed. */
    val effectiveUndoAllowance: Int
        get() = if (mode == GameMode.ZEN) Int.MAX_VALUE else undosAllowed

    companion object {
        fun classic(seed: Long, boardSize: Int = Board.DEFAULT_SIZE): GameConfig =
            GameConfig(
                mode = GameMode.CLASSIC,
                seed = seed,
                boardSize = boardSize,
                undosAllowed = 3,
                title = GameMode.CLASSIC.displayName,
            )

        fun zen(seed: Long, boardSize: Int = Board.DEFAULT_SIZE): GameConfig =
            GameConfig(
                mode = GameMode.ZEN,
                seed = seed,
                boardSize = boardSize,
                undosAllowed = Int.MAX_VALUE,
                title = GameMode.ZEN.displayName,
            )
    }
}

/** Live objective read-out for the HUD. */
data class ObjectiveProgress(
    val title: String,
    val detail: String,
    val current: Int,
    val target: Int,
    val isMet: Boolean,
) {
    val fraction: Float
        get() = if (target <= 0) 0f else (current.toFloat() / target).coerceIn(0f, 1f)
}
