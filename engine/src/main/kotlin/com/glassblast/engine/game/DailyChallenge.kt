package com.glassblast.engine.game

import com.glassblast.engine.core.Board
import com.glassblast.engine.rng.mixSeed
import java.time.LocalDate

/**
 * The Daily Challenge.
 *
 * The puzzle is generated entirely on the device from the calendar date, with no server and
 * no network permission anywhere in the app. Two players on the same version and the same
 * date get byte-identical initial conditions because the seed is a pure function of the
 * date and the rules version — nothing else feeds into it.
 *
 * Bumping [RULES_VERSION] is how a shipped rules change legitimately produces a different
 * puzzle for everybody rather than a subtly different one for some players.
 */
object DailyChallenge {

    /** Increase when board rules change in a way that would alter the generated puzzle. */
    const val RULES_VERSION: Int = 1

    private const val DAILY_SALT = 0x474C415353444159L

    fun seedFor(date: LocalDate): Long = mixSeed(
        date.toEpochDay(),
        DAILY_SALT,
        RULES_VERSION.toLong(),
    )

    /** Stable storage key, ISO-8601 so it sorts correctly. */
    fun keyFor(date: LocalDate): String = date.toString()

    fun configFor(date: LocalDate, boardSize: Int = Board.DEFAULT_SIZE): GameConfig = GameConfig(
        mode = GameMode.DAILY,
        seed = seedFor(date),
        boardSize = boardSize,
        undosAllowed = 2,
        title = GameMode.DAILY.displayName,
        subtitle = "Shared puzzle · ${keyFor(date)}",
    )

    /**
     * Human label for the home screen card ("Dec 3"). Locale-aware formatting is left to
     * the presentation layer; this is the stable, dependency-free form.
     */
    fun shortLabel(date: LocalDate): String {
        val month = date.month.name.lowercase().replaceFirstChar { it.uppercase() }.take(3)
        return "$month ${date.dayOfMonth}"
    }

    fun today(): LocalDate = LocalDate.now()
}
