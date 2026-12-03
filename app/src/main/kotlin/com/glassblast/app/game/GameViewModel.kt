package com.glassblast.app.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.glassblast.app.data.GameRepository
import com.glassblast.app.data.StoredState
import com.glassblast.app.ui.nav.Screen
import com.glassblast.engine.core.Coord
import com.glassblast.engine.game.DailyChallenge
import com.glassblast.engine.game.GameConfig
import com.glassblast.engine.game.GameEngine
import com.glassblast.engine.game.GameMode
import com.glassblast.engine.game.GameSession
import com.glassblast.engine.game.GameStatus
import com.glassblast.engine.game.LevelLibrary
import com.glassblast.engine.game.MoveResult
import com.glassblast.engine.piece.Placement
import com.glassblast.engine.rules.ScoreBreakdown
import com.glassblast.engine.rules.ShatteredCell
import com.glassblast.engine.save.SaveFormatException
import com.glassblast.engine.save.StateCodec
import com.glassblast.engine.solver.Solver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.random.Random

/** Everything the UI draws, in one immutable snapshot. */
data class UiState(
    val screen: Screen = Screen.Home,
    val stored: StoredState = StoredState(),
    val session: GameSession? = null,
    val lastMove: MoveResult? = null,
    val shatterCells: List<ShatteredCell> = emptyList(),
    val shatterTrigger: Int = 0,
    val scoreAward: ScoreBreakdown? = null,
    val awardVisible: Boolean = false,
    val toast: String? = null,
    val paused: Boolean = false,
    val resumeAvailable: Boolean = false,
    val lastGameScore: Int = 0,
    val lastGameBest: Boolean = false,
    val lastGameStars: Int = 0,
    val lastGameLevel: Int? = null,
    val lastGameCleared: Boolean = false,
    val dailyDate: LocalDate = DailyChallenge.today(),
    val dailyPlayedScore: Int? = null,
    val hintCells: Set<Coord> = emptySet(),
    val totalShatteredThisGame: Int = 0,
) {
    val board get() = session?.state?.board

    val isDarkTheme: Boolean? = when (stored.themeChoice) {
        0 -> false
        1 -> true
        else -> null
    }
}

/**
 * The presenter between the engine and Compose.
 *
 * It owns exactly one rule of its own: after every move the position is written to disk.
 * Everything else is a translation — engine results in, UI state out. No game logic lives
 * here, which is why every one of those rules is testable without this class.
 */
class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val engine = GameEngine()
    private val repository = GameRepository(application)

    private val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    /** Counts how many moves have been made this game, for the results screen. */
    private var shatteredThisGame: Int = 0

    init {
        viewModelScope.launch {
            repository.state.collect { stored ->
                _ui.update { current ->
                    current.copy(
                        stored = stored,
                        dailyPlayedScore = stored.dailyScores[DailyChallenge.keyFor(DailyChallenge.today())],
                        resumeAvailable = stored.savedSession != null,
                    )
                }
            }
        }
    }

    // --- navigation --------------------------------------------------------------

    fun navigate(screen: Screen) {
        _ui.update { it.copy(screen = screen) }
    }

    fun openModes() = navigate(Screen.Modes)

    fun openJourney() = navigate(Screen.Journey)

    fun openDaily() {
        _ui.update { it.copy(screen = Screen.Daily, dailyDate = DailyChallenge.today()) }
    }

    fun openSettings() = navigate(Screen.Settings)

    fun openTutorial() = navigate(Screen.Tutorial)

    fun finishTutorial() {
        viewModelScope.launch { repository.markTutorialSeen() }
        navigate(Screen.Home)
    }

    fun goHome() {
        _ui.update { it.copy(screen = Screen.Home, paused = false, awardVisible = false) }
    }

    // --- starting games ----------------------------------------------------------

    fun startClassic() {
        startGame(GameConfig.classic(seed = Random.nextLong(), boardSize = 8))
    }

    fun startZen() {
        startGame(GameConfig.zen(seed = Random.nextLong(), boardSize = 8))
    }

    fun startDaily() {
        val date = DailyChallenge.today()
        _ui.update { it.copy(dailyDate = date) }
        startGame(DailyChallenge.configFor(date))
    }

    fun startLevel(levelId: Int) {
        val level = LevelLibrary.level(levelId) ?: return
        startGame(level.toConfig())
    }

    fun restartCurrent() {
        val config = _ui.value.session?.state?.config ?: return
        startGame(config)
    }

    /** Resumes the game that was interrupted by the process being killed. */
    fun resumeSaved() {
        val encoded = _ui.value.stored.savedSession ?: return
        val restored = try {
            StateCodec.decode(encoded)
        } catch (error: SaveFormatException) {
            viewModelScope.launch { repository.saveSession(null) }
            _ui.update { it.copy(toast = "That saved game could not be restored") }
            return
        }
        shatteredThisGame = restored.state.cellsCleared
        _ui.update {
            it.copy(
                session = restored,
                screen = Screen.Game,
                paused = false,
                resumeAvailable = true,
                shatterCells = emptyList(),
                lastMove = null,
                awardVisible = false,
                hintCells = emptySet(),
            )
        }
    }

    private fun startGame(config: GameConfig) {
        val session = engine.newGame(config)
        shatteredThisGame = 0
        _ui.update {
            it.copy(
                session = session,
                screen = Screen.Game,
                paused = false,
                lastMove = null,
                shatterCells = emptyList(),
                scoreAward = null,
                awardVisible = false,
                toast = null,
                hintCells = emptySet(),
                totalShatteredThisGame = 0,
                lastGameLevel = config.levelId,
            )
        }
        persist(session)
    }

    // --- gameplay ----------------------------------------------------------------

    fun place(placement: Placement) {
        val session = _ui.value.session ?: return
        if (!session.state.isPlaying || _ui.value.paused) return

        val result = try {
            engine.place(session, placement)
        } catch (error: IllegalArgumentException) {
            _ui.update { it.copy(toast = "That placement is not legal") }
            return
        }

        shatteredThisGame += result.resolution.shatteredCount

        _ui.update { state ->
            state.copy(
                session = result.session,
                lastMove = result,
                shatterCells = result.resolution.shattered,
                shatterTrigger = state.shatterTrigger + 1,
                scoreAward = result.breakdown.takeIf { !it.isEmpty },
                awardVisible = !result.breakdown.isEmpty,
                totalShatteredThisGame = shatteredThisGame,
                toast = null,
            )
        }

        persist(result.session)
        handleOutcome(result)
    }

    private fun handleOutcome(result: MoveResult) {
        when (result.status) {
            GameStatus.WON -> recordWin(result)
            GameStatus.LOST -> recordLoss(result)
            else -> Unit
        }
    }

    private fun recordWin(result: MoveResult) {
        val state = result.state
        val config = state.config
        val stars = config.levelId?.let { LevelLibrary.level(it)?.starsFor(state.score) } ?: 3
        val best = state.score > _ui.value.stored.bestScore

        _ui.update {
            it.copy(
                lastGameScore = state.score,
                lastGameBest = best,
                lastGameStars = stars,
                lastGameLevel = config.levelId,
                lastGameCleared = true,
                screen = Screen.Results,
                awardVisible = false,
            )
        }

        viewModelScope.launch {
            when (config.mode) {
                GameMode.JOURNEY -> config.levelId?.let { levelId ->
                    repository.recordLevelComplete(levelId, stars, state.score)
                }
                GameMode.DAILY -> {
                    val key = DailyChallenge.keyFor(_ui.value.dailyDate)
                    repository.recordDaily(key, state.score, streakAfterToday())
                }
                else -> repository.recordClassicRun(state.score, state.linesCleared, shatteredThisGame)
            }
            repository.saveSession(null)
        }
    }

    private fun recordLoss(result: MoveResult) {
        val state = result.state
        val best = state.score > _ui.value.stored.bestScore
        _ui.update {
            it.copy(
                lastGameScore = state.score,
                lastGameBest = best,
                lastGameStars = 0,
                lastGameLevel = state.config.levelId,
                lastGameCleared = false,
                awardVisible = false,
            )
        }
        viewModelScope.launch {
            when (state.config.mode) {
                GameMode.JOURNEY -> repository.saveSession(null)
                GameMode.DAILY -> {
                    val key = DailyChallenge.keyFor(_ui.value.dailyDate)
                    repository.recordDaily(key, state.score, streakAfterToday())
                }
                else -> repository.recordClassicRun(state.score, state.linesCleared, shatteredThisGame)
            }
        }
    }

    fun undo() {
        val session = _ui.value.session ?: return
        val undone = engine.undo(session) ?: run {
            _ui.update { it.copy(toast = "No undo left in this game") }
            return
        }
        _ui.update {
            it.copy(
                session = undone,
                shatterCells = emptyList(),
                awardVisible = false,
                paused = false,
            )
        }
        persist(undone)
    }

    /** Asks the solver for one legal move and highlights it on the board. */
    fun showHint() {
        val session = _ui.value.session ?: return
        val placement = engine.hint(session) ?: run {
            _ui.update { it.copy(toast = "No move is available") }
            return
        }
        val piece = session.state.slots[placement.slot] ?: return
        val cells = com.glassblast.engine.piece.PlacementRules
            .absoluteCells(piece.shape, placement.x, placement.y)
            .toSet()
        _ui.update { it.copy(hintCells = cells, toast = "Try slot ${placement.slot + 1}") }
    }

    fun clearHint() {
        _ui.update { it.copy(hintCells = emptySet()) }
    }

    fun clearToast() {
        _ui.update { it.copy(toast = null) }
    }

    fun dismissAward() {
        _ui.update { it.copy(awardVisible = false) }
    }

    fun pause() {
        val session = _ui.value.session ?: return
        _ui.update { it.copy(paused = true, session = session.copy(state = session.state.withStatus(GameStatus.PAUSED))) }
        persist(_ui.value.session)
    }

    fun resume() {
        val session = _ui.value.session ?: return
        _ui.update {
            it.copy(
                paused = false,
                session = session.copy(state = session.state.withStatus(GameStatus.PLAYING)),
            )
        }
        persist(_ui.value.session)
    }

    /** Leaves the current game, keeping the saved position so it can be resumed. */
    fun leaveGame() {
        _ui.update { it.copy(screen = Screen.Home, paused = false) }
    }

    fun abandonGame() {
        _ui.update {
            it.copy(
                screen = Screen.Home,
                session = null,
                paused = false,
                resumeAvailable = false,
            )
        }
        viewModelScope.launch { repository.saveSession(null) }
    }

    // --- settings ----------------------------------------------------------------

    fun setSound(enabled: Boolean) = launchSetting { repository.setSound(enabled) }

    fun setMusic(enabled: Boolean) = launchSetting { repository.setMusic(enabled) }

    fun setHaptics(enabled: Boolean) = launchSetting { repository.setHaptics(enabled) }

    fun setReducedMotion(enabled: Boolean) = launchSetting { repository.setReducedMotion(enabled) }

    fun setFacetSymbols(enabled: Boolean) = launchSetting { repository.setFacetSymbols(enabled) }

    fun setLeftHanded(enabled: Boolean) = launchSetting { repository.setLeftHanded(enabled) }

    fun setTheme(choice: Int) = launchSetting { repository.setTheme(choice) }

    private fun launchSetting(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    // --- helpers -----------------------------------------------------------------

    private fun persist(session: GameSession?) {
        val encoded = if (session == null) null else StateCodec.encode(session)
        viewModelScope.launch { repository.saveSession(encoded) }
    }

    private fun streakAfterToday(): Int {
        val stored = _ui.value.stored
        val today = DailyChallenge.keyFor(DailyChallenge.today())
        if (stored.dailyScores.containsKey(today)) return stored.dailyStreak
        val yesterday = DailyChallenge.keyFor(DailyChallenge.today().minusDays(1))
        return if (stored.dailyScores.containsKey(yesterday)) stored.dailyStreak + 1 else 1
    }

    /** Used by the results screen to know whether the next level exists. */
    fun nextLevel(): Int? {
        val levelId = _ui.value.lastGameLevel ?: return null
        return LevelLibrary.level(levelId + 1)?.id
    }

    fun hasMoveAvailable(): Boolean {
        val session = _ui.value.session ?: return false
        return Solver.hasAnyMove(session.state.board, session.state.slots)
    }
}
