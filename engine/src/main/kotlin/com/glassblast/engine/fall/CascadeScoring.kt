package com.glassblast.engine.fall

import com.glassblast.engine.rules.ScoreBreakdown
import com.glassblast.engine.rules.ScoreLine
import com.glassblast.engine.rules.Scoring

/**
 * Every falling-mode scoring constant, in one place.
 *
 * The model, in the order the player meets it: a piece pays a little for landing, a cleared
 * row pays properly, several rows at once pay a super-linear bonus, a combo pays a rising
 * bonus, every shattered cell pays, and the level multiplier rewards surviving a faster
 * field. Values are integers, grouped into a config so balance is data and never a number
 * buried in a screen.
 */
data class CascadeScoringConfig(
    val pointsPerLockedCell: Int = 2,
    val pointsPerSoftDroppedCell: Int = 1,
    val pointsPerHardDroppedCell: Int = 2,
    val pointsPerLine: Int = 100,
    /** Bonus by number of simultaneous rows; index 0..5, then linear growth. */
    val multiLineBonus: List<Int> = listOf(0, 0, 120, 340, 700, 1200),
    val multiLineBonusGrowth: Int = 400,
    val comboBonusPerStep: Int = 60,
    val maxComboSteps: Int = 6,
    val pointsPerShatteredCell: Int = 8,
    /** Percent added per level above the first, applied to the award subtotal. */
    val levelBonusPercent: Int = 10,
) {
    companion object {
        val Default: CascadeScoringConfig = CascadeScoringConfig()
    }
}

/** What one locked piece earned, with every term itemised. */
data class CascadeAward(
    val breakdown: ScoreBreakdown,
    val linesCleared: Int,
    val shatteredCells: Int,
    val destroyedPanes: Int,
    /** The level the award was paid at; the caller decides whether that level is new. */
    val levelAfter: Int,
)

/**
 * Turns a lock into an itemised score. Deterministic and free of side effects, so the same
 * inputs always produce the same award and the tests can pin exact totals.
 */
object CascadeScoring {

    fun evaluate(
        landedCells: Int,
        clearedRows: Int,
        shatteredCells: Int,
        destroyedPanes: Int,
        comboAfterClear: Int,
        level: Int,
        config: CascadeScoringConfig = CascadeScoringConfig.Default,
    ): CascadeAward {
        val lines = ArrayList<ScoreLine>()

        val landed = landedCells * config.pointsPerLockedCell
        if (landed > 0) lines.add(ScoreLine("Placed", landed))

        if (shatteredCells > 0) {
            lines.add(ScoreLine("Glass shattered", shatteredCells * config.pointsPerShatteredCell))
        }

        if (clearedRows > 0) {
            lines.add(ScoreLine(Scoring.lineLabel(clearedRows), clearedRows * config.pointsPerLine))
            val bonus = multiLineBonus(clearedRows, config)
            if (bonus > 0) lines.add(ScoreLine("Multi-line", bonus))
        }

        if (destroyedPanes > 0) {
            lines.add(ScoreLine("Sealed panes broken", destroyedPanes * config.pointsPerLine / 4))
        }

        val comboSteps = if (comboAfterClear > 1) {
            (comboAfterClear - 1).coerceAtMost(config.maxComboSteps)
        } else {
            0
        }
        if (comboSteps > 0) {
            lines.add(
                ScoreLine("Combo ×$comboAfterClear", comboSteps * config.comboBonusPerStep),
            )
        }

        val subtotal = lines.sumOf { it.points }
        val levelBonus = subtotal * (level - 1).coerceAtLeast(0) * config.levelBonusPercent / 100
        if (levelBonus > 0) lines.add(ScoreLine("Level ×$level", levelBonus))

        return CascadeAward(
            breakdown = ScoreBreakdown(lines, lines.sumOf { it.points }),
            linesCleared = clearedRows,
            shatteredCells = shatteredCells,
            destroyedPanes = destroyedPanes,
            levelAfter = level,
        )
    }

    fun multiLineBonus(
        rows: Int,
        config: CascadeScoringConfig = CascadeScoringConfig.Default,
    ): Int {
        if (rows <= 1) return 0
        val table = config.multiLineBonus
        return if (rows < table.size) {
            table[rows]
        } else {
            table.last() + (rows - table.size + 1) * config.multiLineBonusGrowth
        }
    }
}
