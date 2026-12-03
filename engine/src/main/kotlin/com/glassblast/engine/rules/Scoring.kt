package com.glassblast.engine.rules

import com.glassblast.engine.glass.GlassColor

/**
 * One line of the score explanation shown to the player ("Clean clear — +120"). The UI
 * renders these verbatim, so the player can always see *why* points were awarded.
 */
data class ScoreLine(val label: String, val points: Int)

/** An itemised score award. */
data class ScoreBreakdown(val lines: List<ScoreLine>, val total: Int) {

    val isEmpty: Boolean get() = lines.isEmpty()

    /** The award the player should see as the headline, or null when nothing scored. */
    val headline: ScoreLine? get() = lines.filter { it.points > 0 }.maxByOrNull { it.points }

    companion object {
        val Empty: ScoreBreakdown = ScoreBreakdown(emptyList(), 0)
    }
}

/**
 * Every scoring constant in one place, so balance is data and never a number buried in a
 * screen. Values are integers: an 8×8 board with four simultaneous lines already produces a
 * four-figure result, so fractional points would only add noise.
 *
 * The model, in the order the player experiences it:
 *
 * - Placing a piece scores a little (progress, not reward).
 * - Every shattered cell scores.
 * - Every cleared line scores, with a super-linear multi-line bonus that makes setting up
 *   a double or triple clear worth the risk.
 * - A combo (consecutive clearing placements) adds a rising bonus, capped so a long streak
 *   cannot dwarf the board itself.
 * - Chain waves, prism, explosive and resonance pay separately, because they are the
 *   mechanics that take skill to set up.
 * - Emptying the board entirely pays a large, rare bonus.
 */
data class ScoringConfig(
    val pointsPerPlacedCell: Int = 1,
    val pointsPerClearedCell: Int = 10,
    val pointsPerLine: Int = 100,
    /** Bonus by number of simultaneous lines; index 0..5, then linear growth. */
    val multiLineBonus: List<Int> = listOf(0, 0, 60, 180, 400, 700),
    val multiLineBonusGrowth: Int = 300,
    val comboBonusPerStep: Int = 50,
    val maxComboSteps: Int = 8,
    val chainWaveBonus: Int = 120,
    val prismBonus: Int = 80,
    val explosiveBonus: Int = 60,
    val reinforcedHoldBonus: Int = 20,
    val resonanceBreakBonus: Int = 30,
    val perfectClearBonus: Int = 500,
) {
    companion object {
        val Default: ScoringConfig = ScoringConfig()
    }
}

/**
 * Turns a [Resolution] into an itemised score. Deterministic and free of side effects, so
 * the same inputs always produce the same award and the tests can pin exact totals.
 */
object Scoring {

    fun evaluate(
        placedCells: Int,
        resolution: Resolution,
        comboAfterClear: Int,
        boardEmptyAfter: Boolean,
        config: ScoringConfig = ScoringConfig.Default,
    ): ScoreBreakdown {
        val lines = ArrayList<ScoreLine>()

        val placementPoints = placedCells * config.pointsPerPlacedCell
        if (placementPoints > 0) {
            lines.add(ScoreLine("Placed", placementPoints))
        }

        if (resolution.shatteredCount > 0) {
            lines.add(
                ScoreLine("Glass shattered", resolution.shatteredCount * config.pointsPerClearedCell),
            )
        }

        val lineCount = resolution.totalLines
        if (lineCount > 0) {
            lines.add(ScoreLine(lineLabel(lineCount), lineCount * config.pointsPerLine))
            val bonus = multiLineBonus(lineCount, config)
            if (bonus > 0) lines.add(ScoreLine("Multi-line", bonus))
        }

        if (resolution.prismActivations > 0) {
            lines.add(ScoreLine("Prism blast", resolution.prismActivations * config.prismBonus))
        }
        if (resolution.explosiveActivations > 0) {
            lines.add(
                ScoreLine("Explosive glass", resolution.explosiveActivations * config.explosiveBonus),
            )
        }
        if (resolution.reinforcedHolds > 0) {
            lines.add(ScoreLine("Frame stripped", resolution.reinforcedHolds * config.reinforcedHoldBonus))
        }
        if (resolution.resonanceBreaks > 0) {
            lines.add(ScoreLine("Resonance", resolution.resonanceBreaks * config.resonanceBreakBonus))
        }
        val extraWaves = (resolution.waves - 1).coerceAtLeast(0)
        if (extraWaves > 0) {
            lines.add(ScoreLine("Chain", extraWaves * config.chainWaveBonus))
        }

        if (comboAfterClear > 1) {
            val steps = (comboAfterClear - 1).coerceAtMost(config.maxComboSteps)
            lines.add(ScoreLine("Combo ×$comboAfterClear", steps * config.comboBonusPerStep))
        }

        if (boardEmptyAfter) {
            lines.add(ScoreLine("Board cleared", config.perfectClearBonus))
        }

        return ScoreBreakdown(lines, lines.sumOf { it.points })
    }

    fun multiLineBonus(lineCount: Int, config: ScoringConfig = ScoringConfig.Default): Int {
        if (lineCount <= 1) return 0
        val table = config.multiLineBonus
        return if (lineCount < table.size) {
            table[lineCount]
        } else {
            val last = table.last()
            last + (lineCount - table.size + 1) * config.multiLineBonusGrowth
        }
    }

    /** Player-facing description of how many lines a clear was. */
    fun lineLabel(lineCount: Int): String = when (lineCount) {
        0 -> "No lines"
        1 -> "Line clear"
        2 -> "Double clear"
        3 -> "Triple clear"
        4 -> "Quad clear"
        else -> "$lineCount× clear"
    }

    /** Colour-name helper for objective copy ("Ruby glass 7 of 12"). */
    fun colourLabel(color: GlassColor): String = "${color.displayName} glass"
}
