package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEffects
import com.example.data.GamePreferences
import com.example.data.PlayerProfile
import com.example.model.AchievementItem
import com.example.model.AppScreen
import com.example.model.BlockPiece
import com.example.model.BoardSnapshot
import com.example.model.CellOffset
import com.example.model.FallingTetromino
import com.example.model.GlassColor
import com.example.model.JourneyStage
import com.example.model.PieceCatalog
import com.example.model.PuzzleMode
import com.example.model.ShatterBurst
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.random.Random

const val BOARD_SIZE = 8
const val FALLING_COLS = 10
const val FALLING_ROWS = 16

data class Board8x8UiState(
  val mode: PuzzleMode = PuzzleMode.CLASSIC,
  val journeyStage: Int = 1,
  val targetScore: Int? = null,
  val grid: List<List<GlassColor?>> = List(BOARD_SIZE) { List(BOARD_SIZE) { null } },
  val tray: List<BlockPiece?> = PieceCatalog.randomTray(),
  val selectedTrayIndex: Int? = null,
  val hoverAnchor: CellOffset? = null,
  val isHoverValid: Boolean = false,
  val previewCells: Set<Pair<Int, Int>> = emptySet(),
  val readyToClearRows: Set<Int> = emptySet(),
  val readyToClearCols: Set<Int> = emptySet(),
  val score: Int = 0,
  val combo: Int = 1,
  val streak: Int = 0,
  val linesCleared: Int = 0,
  val canUndo: Boolean = false,
  val isPaused: Boolean = false,
  val isGameOver: Boolean = false,
  val isStageCleared: Boolean = false,
  val lastBurst: ShatterBurst? = null,
)

data class ActiveFallingPiece(
  val shape: FallingTetromino,
  val cells: List<CellOffset>,
  val anchorRow: Int,
  val anchorCol: Int,
)

data class FallingBlocksUiState(
  val grid: List<List<GlassColor?>> = List(FALLING_ROWS) { List(FALLING_COLS) { null } },
  val activePiece: ActiveFallingPiece? = null,
  val nextShape: FallingTetromino = FallingTetromino.L,
  val score: Int = 0,
  val lines: Int = 0,
  val level: Int = 1,
  val isPaused: Boolean = false,
  val isGameOver: Boolean = false,
)

class GlassBlastViewModel(application: Application) : AndroidViewModel(application) {
  private val prefs = GamePreferences(application.applicationContext)
  private val sound = SoundEffects()

  val profile: StateFlow<PlayerProfile> = prefs.profileFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlayerProfile())

  private val _currentScreen = MutableStateFlow(AppScreen.HOME)
  val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

  private val _boardState = MutableStateFlow(Board8x8UiState())
  val boardState: StateFlow<Board8x8UiState> = _boardState.asStateFlow()

  private val _fallingState = MutableStateFlow(FallingBlocksUiState())
  val fallingState: StateFlow<FallingBlocksUiState> = _fallingState.asStateFlow()

  private val undoStack = mutableListOf<BoardSnapshot>()
  private var fallingLoopJob: Job? = null

  val journeyStages: List<JourneyStage> = buildJourneyStages()

  val achievements: StateFlow<List<AchievementItem>> = profile.map { p ->
    listOf(
      AchievementItem(
        id = "first_shatter",
        title = "First Crystal Shatter",
        description = "Clear your first full row or column on the 8x8 glass board.",
        unlocked = p.totalLinesCleared >= 1,
        progressText = "${p.totalLinesCleared.coerceAtMost(1)} / 1 lines",
      ),
      AchievementItem(
        id = "combo_master",
        title = "Prismatic Combo",
        description = "Reach a x3 or higher line-clear combo multiplier.",
        unlocked = p.maxComboReached >= 3,
        progressText = "Best x${p.maxComboReached}",
      ),
      AchievementItem(
        id = "score_collector",
        title = "Crown Jewel",
        description = "Score at least 2,500 points in a single Classic Blast run.",
        unlocked = p.bestScore >= 2500,
        progressText = "${p.bestScore.coerceAtMost(2500)} / 2,500",
      ),
      AchievementItem(
        id = "line_crusher",
        title = "Shatter Legend",
        description = "Clear 25 total lines across all puzzle modes.",
        unlocked = p.totalLinesCleared >= 25,
        progressText = "${p.totalLinesCleared.coerceAtMost(25)} / 25 lines",
      ),
      AchievementItem(
        id = "daily_victor",
        title = "Daily Challenger",
        description = "Complete a Daily Challenge crystal board.",
        unlocked = p.dailyCompletedDate.isNotEmpty(),
        progressText = if (p.dailyCompletedDate.isNotEmpty()) "Completed" else "0 / 1 today",
      ),
      AchievementItem(
        id = "falling_star",
        title = "Cascade Ace",
        description = "Score 1,000+ points in Falling Blocks arcade mode.",
        unlocked = p.fallingBestScore >= 1000,
        progressText = "${p.fallingBestScore.coerceAtMost(1000)} / 1,000",
      ),
      AchievementItem(
        id = "zen_master",
        title = "Zen Harmonist",
        description = "Place 15 crystal blocks in Zen Glass mode.",
        unlocked = p.zenMovesPlayed >= 15,
        progressText = "${p.zenMovesPlayed.coerceAtMost(15)} / 15 moves",
      ),
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

  fun navigateTo(screen: AppScreen) {
    if (screen != AppScreen.FALLING_BLOCKS) {
      pauseFallingLoop()
    }
    _currentScreen.value = screen
  }

  fun navigateHome() {
    pauseFallingLoop()
    _currentScreen.value = AppScreen.HOME
  }

  fun startClassicGame() {
    undoStack.clear()
    val tray = PieceCatalog.randomTray()
    _boardState.value = Board8x8UiState(
      mode = PuzzleMode.CLASSIC,
      grid = emptyGrid(),
      tray = tray,
      selectedTrayIndex = tray.indices.firstOrNull(),
    )
    _currentScreen.value = AppScreen.GAMEPLAY_8X8
  }

  fun startZenGame() {
    undoStack.clear()
    val tray = PieceCatalog.randomTray()
    _boardState.value = Board8x8UiState(
      mode = PuzzleMode.ZEN,
      grid = emptyGrid(),
      tray = tray,
      selectedTrayIndex = tray.indices.firstOrNull(),
    )
    _currentScreen.value = AppScreen.GAMEPLAY_8X8
  }

  fun startDailyChallenge() {
    undoStack.clear()
    val dateSeed = todayKey().hashCode().toLong()
    val rng = Random(dateSeed)
    val grid = MutableList(BOARD_SIZE) { MutableList<GlassColor?>(BOARD_SIZE) { null } }
    // Pre-seed a balanced symmetric crystal challenge board
    for (r in 1..6) {
      for (c in 1..6) {
        if ((r + c) % 3 == 0 && rng.nextFloat() < 0.55f) {
          grid[r][c] = GlassColor.entries[rng.nextInt(GlassColor.entries.size)]
        }
      }
    }
    val tray = PieceCatalog.randomTray(rng)
    _boardState.value = Board8x8UiState(
      mode = PuzzleMode.DAILY_CHALLENGE,
      targetScore = 1500,
      grid = grid,
      tray = tray,
      selectedTrayIndex = 0,
    )
    _currentScreen.value = AppScreen.GAMEPLAY_8X8
  }

  fun startJourneyStage(stage: JourneyStage) {
    undoStack.clear()
    val grid = MutableList(BOARD_SIZE) { MutableList<GlassColor?>(BOARD_SIZE) { null } }
    stage.presetCells.forEach { (pos, color) ->
      if (pos.first in 0 until BOARD_SIZE && pos.second in 0 until BOARD_SIZE) {
        grid[pos.first][pos.second] = color
      }
    }
    val tray = PieceCatalog.randomTray(Random(stage.stageNumber * 997L))
    _boardState.value = Board8x8UiState(
      mode = PuzzleMode.JOURNEY,
      journeyStage = stage.stageNumber,
      targetScore = stage.targetScore,
      grid = grid,
      tray = tray,
      selectedTrayIndex = 0,
    )
    _currentScreen.value = AppScreen.GAMEPLAY_8X8
  }

  fun restartCurrent8x8() {
    val state = _boardState.value
    when (state.mode) {
      PuzzleMode.CLASSIC -> startClassicGame()
      PuzzleMode.ZEN -> startZenGame()
      PuzzleMode.DAILY_CHALLENGE -> startDailyChallenge()
      PuzzleMode.JOURNEY -> {
        val stage = journeyStages.firstOrNull { it.stageNumber == state.journeyStage } ?: journeyStages.first()
        startJourneyStage(stage)
      }
    }
  }

  fun selectTrayPiece(index: Int) {
    val state = _boardState.value
    if (state.isPaused || state.isGameOver || state.isStageCleared) return
    if (index !in state.tray.indices || state.tray[index] == null) return
    sound.playPickup(profile.value.soundEnabled)
    _boardState.update {
      it.copy(
        selectedTrayIndex = index,
        hoverAnchor = null,
        previewCells = emptySet(),
        readyToClearRows = emptySet(),
        readyToClearCols = emptySet(),
      )
    }
  }

  fun updateHoverAnchor(anchor: CellOffset?, trayIndex: Int? = _boardState.value.selectedTrayIndex) {
    val state = _boardState.value
    if (anchor == null || trayIndex == null || state.isPaused || state.isGameOver) {
      _boardState.update {
        it.copy(
          hoverAnchor = null,
          isHoverValid = false,
          previewCells = emptySet(),
          readyToClearRows = emptySet(),
          readyToClearCols = emptySet(),
        )
      }
      return
    }
    val piece = state.tray.getOrNull(trayIndex) ?: return
    val centeredRow = anchor.row - (piece.rows / 2)
    val centeredCol = anchor.col - (piece.cols / 2)
    val targetCells = piece.offsets.map { Pair(centeredRow + it.row, centeredCol + it.col) }
    val inBounds = targetCells.all { (r, c) -> r in 0 until BOARD_SIZE && c in 0 until BOARD_SIZE }
    val canPlace = inBounds && targetCells.all { (r, c) -> state.grid[r][c] == null }

    if (!canPlace) {
      _boardState.update {
        it.copy(
          hoverAnchor = CellOffset(centeredRow, centeredCol),
          isHoverValid = false,
          previewCells = targetCells.filter { (r, c) -> r in 0 until BOARD_SIZE && c in 0 until BOARD_SIZE }.toSet(),
          readyToClearRows = emptySet(),
          readyToClearCols = emptySet(),
        )
      }
      return
    }

    // Check which rows/cols would complete with this preview!
    val previewSet = targetCells.toSet()
    val readyRows = (0 until BOARD_SIZE).filter { r ->
      (0 until BOARD_SIZE).all { c -> state.grid[r][c] != null || (r to c) in previewSet }
    }.toSet()
    val readyCols = (0 until BOARD_SIZE).filter { c ->
      (0 until BOARD_SIZE).all { r -> state.grid[r][c] != null || (r to c) in previewSet }
    }.toSet()

    _boardState.update {
      it.copy(
        hoverAnchor = CellOffset(centeredRow, centeredCol),
        isHoverValid = true,
        previewCells = previewSet,
        readyToClearRows = readyRows,
        readyToClearCols = readyCols,
      )
    }
  }

  fun placePieceAtCell(anchorRow: Int, anchorCol: Int, trayIndex: Int? = _boardState.value.selectedTrayIndex): Boolean {
    val state = _boardState.value
    if (state.isPaused || state.isGameOver || state.isStageCleared) return false
    val idx = trayIndex ?: return false
    val piece = state.tray.getOrNull(idx) ?: return false

    val startRow = anchorRow - (piece.rows / 2)
    val startCol = anchorCol - (piece.cols / 2)
    val targetCells = piece.offsets.map { Pair(startRow + it.row, startCol + it.col) }
    val valid = targetCells.all { (r, c) ->
      r in 0 until BOARD_SIZE && c in 0 until BOARD_SIZE && state.grid[r][c] == null
    }
    if (!valid) {
      sound.playInvalid(profile.value.soundEnabled)
      clearHover()
      return false
    }

    // Save snapshot for Undo
    undoStack.add(
      BoardSnapshot(
        grid = state.grid.map { it.toList() },
        tray = state.tray.toList(),
        score = state.score,
        combo = state.combo,
        streak = state.streak,
        linesCleared = state.linesCleared,
      ),
    )
    if (undoStack.size > 15) undoStack.removeAt(0)

    // Place blocks on board
    val mutableGrid = state.grid.map { it.toMutableList() }.toMutableList()
    targetCells.forEach { (r, c) -> mutableGrid[r][c] = piece.color }

    // Detect completed rows & columns
    val fullRows = (0 until BOARD_SIZE).filter { r -> (0 until BOARD_SIZE).all { c -> mutableGrid[r][c] != null } }
    val fullCols = (0 until BOARD_SIZE).filter { c -> (0 until BOARD_SIZE).all { r -> mutableGrid[r][c] != null } }
    val linesClearedNow = fullRows.size + fullCols.size

    val clearedCellTriples = mutableListOf<Triple<Int, Int, GlassColor>>()
    val clearedCoords = mutableSetOf<Pair<Int, Int>>()
    fullRows.forEach { r ->
      for (c in 0 until BOARD_SIZE) {
        if (clearedCoords.add(r to c)) {
          mutableGrid[r][c]?.let { clearedCellTriples.add(Triple(r, c, it)) }
        }
      }
    }
    fullCols.forEach { c ->
      for (r in 0 until BOARD_SIZE) {
        if (clearedCoords.add(r to c)) {
          mutableGrid[r][c]?.let { clearedCellTriples.add(Triple(r, c, it)) }
        }
      }
    }
    clearedCoords.forEach { (r, c) -> mutableGrid[r][c] = null }

    // Calculate score, combo, streak
    val nextStreak = if (linesClearedNow > 0) state.streak + 1 else 0
    val nextCombo = if (linesClearedNow > 0) (state.combo + linesClearedNow).coerceAtMost(9) else 1
    val placementPoints = piece.offsets.size * 10
    val clearBonus = if (linesClearedNow > 0) {
      linesClearedNow * linesClearedNow * 100 * nextCombo + nextStreak * 25
    } else 0
    val pointsEarned = placementPoints + clearBonus
    val newScore = state.score + pointsEarned
    val newTotalLines = state.linesCleared + linesClearedNow

    // Update tray
    val newTray = state.tray.toMutableList()
    newTray[idx] = null
    val finalTray = if (newTray.all { it == null }) {
      PieceCatalog.randomTray()
    } else {
      newTray
    }
    val nextSelected = finalTray.indexOfFirst { it != null }.takeIf { it >= 0 }

    // Sound effects
    if (linesClearedNow > 0) {
      sound.playClear(profile.value.soundEnabled, nextCombo)
    } else {
      sound.playPlace(profile.value.soundEnabled)
    }

    // Check stage cleared (Daily or Journey)
    val stageCleared = state.targetScore != null && newScore >= state.targetScore
    if (stageCleared) {
      sound.playVictory(profile.value.soundEnabled)
    }

    // Check game over (unless Zen mode, which auto-refreshes tray if stuck)
    var resolvedTray = finalTray
    var resolvedSelected = nextSelected
    var gameOver = false
    if (!stageCleared && !canAnyPieceFit(mutableGrid, finalTray)) {
      if (state.mode == PuzzleMode.ZEN) {
        // Zen Glass gently gives a fresh fitting tray
        resolvedTray = List(3) { PieceCatalog.randomPiece() }
        resolvedSelected = 0
      } else {
        gameOver = true
      }
    }

    val burst = if (clearedCellTriples.isNotEmpty()) {
      ShatterBurst(
        id = System.nanoTime(),
        cells = clearedCellTriples,
        pointsAwarded = pointsEarned,
        combo = nextCombo,
      )
    } else null

    _boardState.update {
      it.copy(
        grid = mutableGrid,
        tray = resolvedTray,
        selectedTrayIndex = resolvedSelected,
        hoverAnchor = null,
        isHoverValid = false,
        previewCells = emptySet(),
        readyToClearRows = emptySet(),
        readyToClearCols = emptySet(),
        score = newScore,
        combo = nextCombo,
        streak = nextStreak,
        linesCleared = newTotalLines,
        canUndo = undoStack.isNotEmpty(),
        isStageCleared = stageCleared,
        isGameOver = gameOver,
        lastBurst = burst,
      )
    }

    // Persist stats asynchronously
    viewModelScope.launch {
      prefs.recordScore(newScore, linesClearedNow, nextCombo)
      if (state.mode == PuzzleMode.ZEN) {
        prefs.incrementZenMoves()
      }
      if (stageCleared) {
        when (state.mode) {
          PuzzleMode.DAILY_CHALLENGE -> prefs.markDailyCompleted(todayKey())
          PuzzleMode.JOURNEY -> prefs.unlockJourneyStage((state.journeyStage + 1).coerceAtMost(journeyStages.size))
          else -> Unit
        }
      }
    }
    return true
  }

  fun refreshZenTray() {
    val state = _boardState.value
    if (state.mode != PuzzleMode.ZEN) return
    sound.playPickup(profile.value.soundEnabled)
    val fresh = PieceCatalog.randomTray()
    _boardState.update {
      it.copy(
        tray = fresh,
        selectedTrayIndex = 0,
        hoverAnchor = null,
        previewCells = emptySet(),
      )
    }
  }

  fun clearHover() {
    _boardState.update {
      it.copy(
        hoverAnchor = null,
        isHoverValid = false,
        previewCells = emptySet(),
        readyToClearRows = emptySet(),
        readyToClearCols = emptySet(),
      )
    }
  }

  fun undoLastMove() {
    if (undoStack.isEmpty()) return
    val snap = undoStack.removeAt(undoStack.lastIndex)
    sound.playUndo(profile.value.soundEnabled)
    _boardState.update {
      it.copy(
        grid = snap.grid,
        tray = snap.tray,
        selectedTrayIndex = snap.tray.indexOfFirst { p -> p != null }.takeIf { i -> i >= 0 },
        score = snap.score,
        combo = snap.combo,
        streak = snap.streak,
        linesCleared = snap.linesCleared,
        canUndo = undoStack.isNotEmpty(),
        isGameOver = false,
        isStageCleared = false,
        hoverAnchor = null,
        previewCells = emptySet(),
        readyToClearRows = emptySet(),
        readyToClearCols = emptySet(),
      )
    }
  }

  fun setPaused8x8(paused: Boolean) {
    _boardState.update { it.copy(isPaused = paused) }
  }

  fun toggleSound() {
    val next = !profile.value.soundEnabled
    viewModelScope.launch { prefs.setSoundEnabled(next) }
    if (next) sound.playPickup(true)
  }

  fun toggleFacetSymbols() {
    val next = !profile.value.facetSymbolsEnabled
    viewModelScope.launch { prefs.setFacetSymbolsEnabled(next) }
    sound.playPickup(profile.value.soundEnabled)
  }

  fun toggleHaptics() {
    val next = !profile.value.hapticsEnabled
    viewModelScope.launch { prefs.setHapticsEnabled(next) }
  }

  fun resetAllProgress() {
    viewModelScope.launch { prefs.resetProgress() }
  }

  // ---- Falling Blocks Arcade Mode ----
  fun startFallingBlocks() {
    pauseFallingLoop()
    val firstShape = FallingTetromino.entries.random()
    val nextShape = FallingTetromino.entries.random()
    _fallingState.value = FallingBlocksUiState(
      grid = List(FALLING_ROWS) { List(FALLING_COLS) { null } },
      activePiece = spawnFallingPiece(firstShape),
      nextShape = nextShape,
      score = 0,
      lines = 0,
      level = 1,
      isPaused = false,
      isGameOver = false,
    )
    _currentScreen.value = AppScreen.FALLING_BLOCKS
    startFallingLoop()
  }

  fun setFallingPaused(paused: Boolean) {
    _fallingState.update { it.copy(isPaused = paused) }
    if (paused) pauseFallingLoop() else startFallingLoop()
  }

  fun moveFallingHorizontal(dx: Int) {
    val state = _fallingState.value
    if (state.isPaused || state.isGameOver) return
    val active = state.activePiece ?: return
    val moved = active.copy(anchorCol = active.anchorCol + dx)
    if (isFallingPieceValid(state.grid, moved)) {
      _fallingState.update { it.copy(activePiece = moved) }
    }
  }

  fun rotateFallingPiece() {
    val state = _fallingState.value
    if (state.isPaused || state.isGameOver) return
    val active = state.activePiece ?: return
    if (active.shape == FallingTetromino.O) return
    val maxRow = active.cells.maxOf { it.row }
    val rotatedCells = active.cells.map { CellOffset(it.col, maxRow - it.row) }
    val minR = rotatedCells.minOf { it.row }
    val minC = rotatedCells.minOf { it.col }
    val normalized = rotatedCells.map { CellOffset(it.row - minR, it.col - minC) }

    // Wall kick offsets
    for (kick in listOf(0, -1, 1, -2, 2)) {
      val candidate = active.copy(cells = normalized, anchorCol = active.anchorCol + kick)
      if (isFallingPieceValid(state.grid, candidate)) {
        sound.playPickup(profile.value.soundEnabled)
        _fallingState.update { it.copy(activePiece = candidate) }
        return
      }
    }
  }

  fun stepFallingDown() {
    val state = _fallingState.value
    if (state.isPaused || state.isGameOver) return
    val active = state.activePiece ?: return
    val dropped = active.copy(anchorRow = active.anchorRow + 1)
    if (isFallingPieceValid(state.grid, dropped)) {
      _fallingState.update { it.copy(activePiece = dropped) }
    } else {
      lockFallingPiece(state, active)
    }
  }

  fun hardDropFallingPiece() {
    val state = _fallingState.value
    if (state.isPaused || state.isGameOver) return
    var current = state.activePiece ?: return
    var dropDist = 0
    while (true) {
      val next = current.copy(anchorRow = current.anchorRow + 1)
      if (isFallingPieceValid(state.grid, next)) {
        current = next
        dropDist++
      } else break
    }
    lockFallingPiece(state.copy(score = state.score + dropDist * 2), current)
  }

  private fun lockFallingPiece(state: FallingBlocksUiState, active: ActiveFallingPiece) {
    val mutableGrid = state.grid.map { it.toMutableList() }.toMutableList()
    active.cells.forEach { off ->
      val r = active.anchorRow + off.row
      val c = active.anchorCol + off.col
      if (r in 0 until FALLING_ROWS && c in 0 until FALLING_COLS) {
        mutableGrid[r][c] = active.shape.color
      }
    }
    // Clear full rows
    val remainingRows = mutableGrid.filter { row -> row.any { it == null } }.toMutableList()
    val cleared = FALLING_ROWS - remainingRows.size
    repeat(cleared) {
      remainingRows.add(0, MutableList(FALLING_COLS) { null })
    }

    if (cleared > 0) {
      sound.playClear(profile.value.soundEnabled, cleared)
    } else {
      sound.playPlace(profile.value.soundEnabled)
    }

    val linePoints = when (cleared) {
      1 -> 100
      2 -> 300
      3 -> 500
      4 -> 800
      else -> 0
    } * state.level
    val newScore = state.score + 15 + linePoints
    val newLines = state.lines + cleared
    val newLevel = 1 + (newLines / 6)

    val spawned = spawnFallingPiece(state.nextShape)
    val gameOver = !isFallingPieceValid(remainingRows, spawned)
    if (gameOver) {
      pauseFallingLoop()
    }

    _fallingState.value = FallingBlocksUiState(
      grid = remainingRows,
      activePiece = if (gameOver) null else spawned,
      nextShape = FallingTetromino.entries.random(),
      score = newScore,
      lines = newLines,
      level = newLevel,
      isPaused = false,
      isGameOver = gameOver,
    )

    viewModelScope.launch {
      prefs.recordFallingScore(newScore, cleared)
    }
  }

  private fun startFallingLoop() {
    fallingLoopJob?.cancel()
    fallingLoopJob = viewModelScope.launch {
      while (true) {
        val level = _fallingState.value.level
        val delayMs = (680L - (level - 1) * 65L).coerceAtLeast(180L)
        delay(delayMs)
        if (!_fallingState.value.isPaused && !_fallingState.value.isGameOver) {
          stepFallingDown()
        }
      }
    }
  }

  private fun pauseFallingLoop() {
    fallingLoopJob?.cancel()
    fallingLoopJob = null
  }

  private fun spawnFallingPiece(shape: FallingTetromino): ActiveFallingPiece {
    val width = (shape.cells.maxOf { it.col }) + 1
    return ActiveFallingPiece(
      shape = shape,
      cells = shape.cells,
      anchorRow = 0,
      anchorCol = (FALLING_COLS - width) / 2,
    )
  }

  private fun isFallingPieceValid(grid: List<List<GlassColor?>>, piece: ActiveFallingPiece): Boolean {
    return piece.cells.all { off ->
      val r = piece.anchorRow + off.row
      val c = piece.anchorCol + off.col
      r in 0 until FALLING_ROWS && c in 0 until FALLING_COLS && grid[r][c] == null
    }
  }

  private fun canAnyPieceFit(grid: List<List<GlassColor?>>, tray: List<BlockPiece?>): Boolean {
    val activePieces = tray.filterNotNull()
    if (activePieces.isEmpty()) return true
    for (piece in activePieces) {
      for (r in 0 until BOARD_SIZE) {
        for (c in 0 until BOARD_SIZE) {
          val fits = piece.offsets.all { off ->
            val nr = r + off.row
            val nc = c + off.col
            nr in 0 until BOARD_SIZE && nc in 0 until BOARD_SIZE && grid[nr][nc] == null
          }
          if (fits) return true
        }
      }
    }
    return false
  }

  private fun emptyGrid(): List<List<GlassColor?>> =
    List(BOARD_SIZE) { List(BOARD_SIZE) { null } }

  private fun todayKey(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

  private fun buildJourneyStages(): List<JourneyStage> {
    val colors = GlassColor.entries
    return (1..12).map { stage ->
      val presets = mutableMapOf<Pair<Int, Int>, GlassColor>()
      val rng = Random(stage * 1337L)
      val count = 4 + (stage % 5) * 2
      repeat(count) { i ->
        val r = 1 + ((i + stage) % 6)
        val c = abs((i * 3 + stage) % 8)
        presets[r to c] = colors[(i + stage) % colors.size]
      }
      val names = listOf(
        "Prism Gate", "Sapphire Spire", "Ruby Vault", "Amber Orbit",
        "Emerald Lattice", "Amethyst Crown", "Cyan Horizon", "Nebula Core",
        "Crystal Bastion", "Starlight Prism", "Eclipse Chamber", "Royal Apex",
      )
      JourneyStage(
        stageNumber = stage,
        title = names[stage - 1],
        targetScore = 450 + stage * 220,
        presetCells = presets,
      )
    }
  }

  override fun onCleared() {
    pauseFallingLoop()
    super.onCleared()
  }
}
