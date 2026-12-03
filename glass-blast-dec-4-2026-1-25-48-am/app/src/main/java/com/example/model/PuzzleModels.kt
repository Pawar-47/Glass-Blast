package com.example.model

import java.util.UUID

enum class GlassColor {
  SAPPHIRE,
  RUBY,
  AMBER,
  EMERALD,
  AMETHYST,
  CYAN,
}

data class CellOffset(val row: Int, val col: Int)

data class BlockPiece(
  val id: String = UUID.randomUUID().toString(),
  val offsets: List<CellOffset>,
  val color: GlassColor,
) {
  val rows: Int = (offsets.maxOfOrNull { it.row } ?: 0) + 1
  val cols: Int = (offsets.maxOfOrNull { it.col } ?: 0) + 1
}

enum class PuzzleMode(val label: String) {
  CLASSIC("Classic Blast"),
  DAILY_CHALLENGE("Daily Challenge"),
  JOURNEY("Glass Journey"),
  ZEN("Zen Glass"),
}

data class ShatterBurst(
  val id: Long,
  val cells: List<Triple<Int, Int, GlassColor>>,
  val pointsAwarded: Int,
  val combo: Int,
)

data class BoardSnapshot(
  val grid: List<List<GlassColor?>>,
  val tray: List<BlockPiece?>,
  val score: Int,
  val combo: Int,
  val streak: Int,
  val linesCleared: Int,
)

data class JourneyStage(
  val stageNumber: Int,
  val title: String,
  val targetScore: Int,
  val presetCells: Map<Pair<Int, Int>, GlassColor>,
)

data class AchievementItem(
  val id: String,
  val title: String,
  val description: String,
  val unlocked: Boolean,
  val progressText: String,
)

enum class AppScreen {
  HOME,
  GAMEPLAY_8X8,
  JOURNEY_MAP,
  FALLING_BLOCKS,
  ACHIEVEMENTS,
  SETTINGS,
}

object PieceCatalog {
  private val rawShapes: List<List<CellOffset>> = listOf(
    // Single & lines
    listOf(CellOffset(0, 0)),
    listOf(CellOffset(0, 0), CellOffset(0, 1)),
    listOf(CellOffset(0, 0), CellOffset(1, 0)),
    listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(0, 2)),
    listOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(2, 0)),
    listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(0, 2), CellOffset(0, 3)),
    listOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(2, 0), CellOffset(3, 0)),
    listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(0, 2), CellOffset(0, 3), CellOffset(0, 4)),
    listOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(2, 0), CellOffset(3, 0), CellOffset(4, 0)),
    // Squares & rectangles
    listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(1, 0), CellOffset(1, 1)),
    listOf(
      CellOffset(0, 0), CellOffset(0, 1), CellOffset(0, 2),
      CellOffset(1, 0), CellOffset(1, 1), CellOffset(1, 2),
      CellOffset(2, 0), CellOffset(2, 1), CellOffset(2, 2),
    ),
    listOf(
      CellOffset(0, 0), CellOffset(0, 1),
      CellOffset(1, 0), CellOffset(1, 1),
      CellOffset(2, 0), CellOffset(2, 1),
    ),
    listOf(
      CellOffset(0, 0), CellOffset(0, 1), CellOffset(0, 2),
      CellOffset(1, 0), CellOffset(1, 1), CellOffset(1, 2),
    ),
    // Small L corners (3-cell)
    listOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(1, 1)),
    listOf(CellOffset(0, 1), CellOffset(1, 0), CellOffset(1, 1)),
    listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(1, 0)),
    listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(1, 1)),
    // Big L corners (5-cell)
    listOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(2, 0), CellOffset(2, 1), CellOffset(2, 2)),
    listOf(CellOffset(0, 2), CellOffset(1, 2), CellOffset(2, 0), CellOffset(2, 1), CellOffset(2, 2)),
    listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(0, 2), CellOffset(1, 0), CellOffset(2, 0)),
    listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(0, 2), CellOffset(1, 2), CellOffset(2, 2)),
    // T & Z tetrominoes
    listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(0, 2), CellOffset(1, 1)),
    listOf(CellOffset(0, 1), CellOffset(1, 0), CellOffset(1, 1), CellOffset(1, 2)),
    listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(1, 1), CellOffset(1, 2)),
    listOf(CellOffset(0, 1), CellOffset(0, 2), CellOffset(1, 0), CellOffset(1, 1)),
  )

  fun randomPiece(random: kotlin.random.Random = kotlin.random.Random): BlockPiece {
    val shape = rawShapes[random.nextInt(rawShapes.size)]
    val color = GlassColor.entries[random.nextInt(GlassColor.entries.size)]
    return BlockPiece(offsets = shape, color = color)
  }

  fun randomTray(random: kotlin.random.Random = kotlin.random.Random): List<BlockPiece> =
    List(3) { randomPiece(random) }
}

// Falling Blocks 10x16 arcade pieces
enum class FallingTetromino(val cells: List<CellOffset>, val color: GlassColor) {
  I(listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(0, 2), CellOffset(0, 3)), GlassColor.CYAN),
  O(listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(1, 0), CellOffset(1, 1)), GlassColor.AMBER),
  T(listOf(CellOffset(0, 1), CellOffset(1, 0), CellOffset(1, 1), CellOffset(1, 2)), GlassColor.AMETHYST),
  L(listOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(2, 0), CellOffset(2, 1)), GlassColor.SAPPHIRE),
  J(listOf(CellOffset(0, 1), CellOffset(1, 1), CellOffset(2, 0), CellOffset(2, 1)), GlassColor.RUBY),
  S(listOf(CellOffset(0, 1), CellOffset(0, 2), CellOffset(1, 0), CellOffset(1, 1)), GlassColor.EMERALD),
  Z(listOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(1, 1), CellOffset(1, 2)), GlassColor.RUBY),
}
