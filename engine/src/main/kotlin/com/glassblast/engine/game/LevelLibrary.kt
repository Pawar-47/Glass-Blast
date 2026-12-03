package com.glassblast.engine.game

import com.glassblast.engine.core.Board
import com.glassblast.engine.core.PresetCell
import com.glassblast.engine.generator.SpecialsProfile
import com.glassblast.engine.glass.GlassColor
import com.glassblast.engine.glass.GlassMaterial
import com.glassblast.engine.rng.mixSeed

/**
 * One Glass Journey level.
 *
 * A level is data: an objective, a move budget, an optional pre-painted board and the
 * specials it has unlocked. Adding level 17 never touches the engine — it is one more entry
 * in [LevelLibrary.levels].
 */
data class LevelDef(
    val id: Int,
    val name: String,
    val blurb: String,
    val objective: Objective,
    val moveLimit: Int,
    val specials: SpecialsProfile = SpecialsProfile.NormalOnly,
    val preset: List<PresetCell> = emptyList(),
    val boardSize: Int = Board.DEFAULT_SIZE,
    /** Score thresholds for one, two and three stars. */
    val starThresholds: List<Int> = emptyList(),
) {
    fun toConfig(seed: Long = dailyIndependentSeed(id)): GameConfig = GameConfig(
        mode = GameMode.JOURNEY,
        seed = seed,
        boardSize = boardSize,
        undosAllowed = 2,
        moveLimit = moveLimit,
        objective = objective,
        specials = specials,
        startingBoard = preset,
        levelId = id,
        title = name,
        subtitle = blurb,
    )

    fun starsFor(score: Int): Int = starThresholds.count { score >= it }

    companion object {
        /** Levels are reproducible: the same level always deals the same pieces. */
        fun dailyIndependentSeed(levelId: Int): Long = mixSeed(LEVEL_SALT, levelId.toLong())

        private const val LEVEL_SALT = 0x4A4F55524E4559L
    }
}

/**
 * The launch set of Glass Journey levels.
 *
 * Difficulty is introduced in a fixed order — normal glass, then reinforced, then frosted,
 * then prism, then explosive — so each new material gets a level where it is the point,
 * and the board never shows two unfamiliar materials at once.
 */
object LevelLibrary {

    private fun wall(
        y: Int,
        xs: IntProgression,
        color: GlassColor,
        material: GlassMaterial = GlassMaterial.NORMAL,
    ): List<PresetCell> = xs.map { x -> PresetCell(x, y, color, material) }

    val levels: List<LevelDef> = listOf(
        LevelDef(
            id = 1,
            name = "First Light",
            blurb = "The empty board. Place three pieces, clear a line.",
            objective = Objective(ObjectiveKind.CLEAR_LINES, 3),
            moveLimit = 14,
            starThresholds = listOf(300, 700, 1200),
        ),
        LevelDef(
            id = 2,
            name = "Steady Hands",
            blurb = "Two staircases to work around.",
            objective = Objective(ObjectiveKind.REACH_SCORE, 900),
            moveLimit = 16,
            preset = wall(5, 0..3, GlassColor.SAPPHIRE) + wall(6, 5..7, GlassColor.EMERALD),
            starThresholds = listOf(900, 1400, 2000),
        ),
        LevelDef(
            id = 3,
            name = "Pair of Aces",
            blurb = "Two clean columns wait for a horizontal run.",
            objective = Objective(ObjectiveKind.CLEAR_LINES, 5),
            moveLimit = 18,
            preset = listOf(
                PresetCell(2, 0, GlassColor.AMBER), PresetCell(2, 1, GlassColor.AMBER),
                PresetCell(2, 2, GlassColor.AMBER), PresetCell(2, 3, GlassColor.AMBER),
                PresetCell(5, 4, GlassColor.RUBY), PresetCell(5, 5, GlassColor.RUBY),
                PresetCell(5, 6, GlassColor.RUBY), PresetCell(5, 7, GlassColor.RUBY),
            ),
            starThresholds = listOf(600, 1100, 1700),
        ),
        LevelDef(
            id = 4,
            name = "Tempered",
            blurb = "Reinforced glass survives one clear. Give it two.",
            objective = Objective(ObjectiveKind.REACH_SCORE, 1400),
            moveLimit = 20,
            preset = listOf(
                PresetCell(3, 3, GlassColor.SAPPHIRE, GlassMaterial.REINFORCED),
                PresetCell(4, 3, GlassColor.SAPPHIRE, GlassMaterial.REINFORCED),
                PresetCell(3, 4, GlassColor.SAPPHIRE, GlassMaterial.REINFORCED),
                PresetCell(4, 4, GlassColor.SAPPHIRE, GlassMaterial.REINFORCED),
            ),
            starThresholds = listOf(1400, 2200, 3000),
        ),
        LevelDef(
            id = 5,
            name = "Half Frame",
            blurb = "A reinforced wall down the middle.",
            objective = Objective(ObjectiveKind.CLEAR_LINES, 7),
            moveLimit = 22,
            specials = SpecialsProfile.Gentle,
            preset = (0..7).flatMap { y ->
                listOf(
                    PresetCell(3, y, GlassColor.CYAN, GlassMaterial.REINFORCED),
                    PresetCell(4, y, GlassColor.CYAN, GlassMaterial.REINFORCED),
                )
            },
            starThresholds = listOf(900, 1600, 2400),
        ),
        LevelDef(
            id = 6,
            name = "First Frost",
            blurb = "Frosted glass thaws when a piece lands beside it.",
            objective = Objective(ObjectiveKind.REACH_SCORE, 1800),
            moveLimit = 20,
            specials = SpecialsProfile.Gentle,
            preset = listOf(
                PresetCell(1, 1, GlassColor.CYAN, GlassMaterial.FROSTED),
                PresetCell(2, 1, GlassColor.CYAN, GlassMaterial.FROSTED),
                PresetCell(1, 2, GlassColor.CYAN, GlassMaterial.FROSTED),
                PresetCell(2, 2, GlassColor.CYAN, GlassMaterial.FROSTED),
                PresetCell(5, 5, GlassColor.CYAN, GlassMaterial.FROSTED),
                PresetCell(6, 5, GlassColor.CYAN, GlassMaterial.FROSTED),
                PresetCell(5, 6, GlassColor.CYAN, GlassMaterial.FROSTED),
                PresetCell(6, 6, GlassColor.CYAN, GlassMaterial.FROSTED),
            ),
            starThresholds = listOf(1800, 2600, 3600),
        ),
        LevelDef(
            id = 7,
            name = "Ruby Accord",
            blurb = "Break the ruby line without wasting your moves.",
            objective = Objective(ObjectiveKind.CLEAR_COLOR, 14, GlassColor.RUBY),
            moveLimit = 24,
            specials = SpecialsProfile.Gentle,
            starThresholds = listOf(1200, 2000, 3000),
        ),
        LevelDef(
            id = 8,
            name = "Prism",
            blurb = "A prism block shatters every block of its own colour.",
            objective = Objective(ObjectiveKind.CLEAR_LINES, 8),
            moveLimit = 24,
            specials = SpecialsProfile.Full,
            preset = listOf(
                PresetCell(0, 7, GlassColor.AMETHYST, GlassMaterial.PRISM),
                PresetCell(7, 0, GlassColor.AMBER, GlassMaterial.PRISM),
            ),
            starThresholds = listOf(1500, 2400, 3400),
        ),
        LevelDef(
            id = 9,
            name = "Pressure",
            blurb = "Explosive glass takes a 3×3 bite with it.",
            objective = Objective(ObjectiveKind.REACH_SCORE, 2600),
            moveLimit = 22,
            specials = SpecialsProfile.Full,
            preset = listOf(
                PresetCell(3, 3, GlassColor.AMBER, GlassMaterial.EXPLOSIVE),
                PresetCell(4, 4, GlassColor.AMBER, GlassMaterial.EXPLOSIVE),
            ),
            starThresholds = listOf(2600, 3800, 5200),
        ),
        LevelDef(
            id = 10,
            name = "Resonance",
            blurb = "Big clears crack their neighbours. Cracked glass shatters next time.",
            objective = Objective(ObjectiveKind.CLEAR_LINES, 10),
            moveLimit = 26,
            specials = SpecialsProfile.Full,
            preset = (0..7).flatMap { x ->
                (0..7).filter { y -> (x + y) % 3 == 0 }.map { y ->
                    PresetCell(x, y, GlassColor.EMERALD, GlassMaterial.NORMAL, cracks = 1)
                }
            },
            starThresholds = listOf(1800, 3000, 4400),
        ),
        LevelDef(
            id = 11,
            name = "Chain Reaction",
            blurb = "One placement, three waves.",
            objective = Objective(ObjectiveKind.REACH_SCORE, 4000),
            moveLimit = 20,
            specials = SpecialsProfile.Full,
            starThresholds = listOf(4000, 5600, 7600),
        ),
        LevelDef(
            id = 12,
            name = "Crowded Room",
            blurb = "Start with a board that is already half full.",
            objective = Objective(ObjectiveKind.CLEAR_LINES, 12),
            moveLimit = 26,
            specials = SpecialsProfile.Full,
            preset = (0..7).flatMap { y ->
                (0..7).filter { x -> ((x * 3 + y * 5) % 7) < 3 }.map { x ->
                    PresetCell(
                        x,
                        y,
                        GlassColor.all[(x + y) % GlassColor.all.size],
                        if ((x + y) % 11 == 0) GlassMaterial.REINFORCED else GlassMaterial.NORMAL,
                    )
                }
            },
            starThresholds = listOf(2000, 3200, 4800),
        ),
        LevelDef(
            id = 13,
            name = "Nine Wide",
            blurb = "A 9×9 board for the final stretch.",
            objective = Objective(ObjectiveKind.REACH_SCORE, 5200),
            moveLimit = 30,
            specials = SpecialsProfile.Full,
            boardSize = Board.ALT_SIZE,
            starThresholds = listOf(5200, 7000, 9500),
        ),
        LevelDef(
            id = 14,
            name = "Sapphire Requiem",
            blurb = "Twelve sapphire blocks, one careful board.",
            objective = Objective(ObjectiveKind.CLEAR_COLOR, 18, GlassColor.SAPPHIRE),
            moveLimit = 28,
            specials = SpecialsProfile.Full,
            preset = listOf(
                PresetCell(0, 0, GlassColor.SAPPHIRE), PresetCell(7, 0, GlassColor.SAPPHIRE),
                PresetCell(0, 7, GlassColor.SAPPHIRE), PresetCell(7, 7, GlassColor.SAPPHIRE),
                PresetCell(3, 0, GlassColor.SAPPHIRE, GlassMaterial.REINFORCED),
                PresetCell(4, 7, GlassColor.SAPPHIRE, GlassMaterial.REINFORCED),
            ),
            starThresholds = listOf(2400, 3800, 5600),
        ),
    )

    val byId: Map<Int, LevelDef> = levels.associateBy { it.id }

    fun level(id: Int): LevelDef? = byId[id]

    val first: LevelDef get() = levels.first()

    val last: LevelDef get() = levels.last()

    /** Levels unlock in order; finishing level N unlocks N+1. */
    fun isUnlocked(levelId: Int, highestCompleted: Int): Boolean = levelId <= highestCompleted + 1

    /**
     * A conservative structural check used by the level tests: every preset cell must be
     * inside the board and no cell may be painted twice.
     */
    fun validationProblems(): List<String> {
        val problems = ArrayList<String>()
        for (level in levels) {
            val seen = HashSet<Pair<Int, Int>>()
            for (cell in level.preset) {
                if (cell.x !in 0 until level.boardSize || cell.y !in 0 until level.boardSize) {
                    problems.add("Level ${level.id}: preset cell (${cell.x},${cell.y}) is off-board")
                }
                if (!seen.add(cell.x to cell.y)) {
                    problems.add("Level ${level.id}: preset cell (${cell.x},${cell.y}) painted twice")
                }
            }
            if (level.moveLimit <= 0) {
                problems.add("Level ${level.id}: move limit must be positive")
            }
            if (level.objective.target <= 0) {
                problems.add("Level ${level.id}: objective target must be positive")
            }
        }
        return problems
    }
}
