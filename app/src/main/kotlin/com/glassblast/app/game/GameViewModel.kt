package com.glassblast.app.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.glassblast.app.data.GameRepository
import com.glassblast.app.data.StoredState
import com.glassblast.app.ui.nav.Screen
import com.glassblast.engine.core.Coord
import com.glassblast.engine.fall.ActivePiece
import com.glassblast.engine.fall.CascadeCodec
import com.glassblast.engine.fall.CascadeEngine
import com.glassblast.engine.fall.CascadeLibrary
import com.glassblast.engine.fall.CascadeState
import com.glassblast.engine.fall.CascadeStep
import com.glassblast.engine.fall.FallStatus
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
    /** The falling mode's position, and everything the falling screen animates. */
    val cascade: CascadeState? = null,
    val cascadeGhost: ActivePiece? = null,
    /** Rows that would clear if the piece were dropped now, for the board's highlight. */
    val cascadeLandingRows: List<Int> = emptyList(),
    val cascadeLast: CascadeStep? = null,
    val cascadeShatter: List<ShatteredCell> = emptyList(),
    val cascadeTrigger: Int = 0,
    val cascadeAward: ScoreBreakdown? = null,
    val cascadeAwardVisible: Boolean = false,
    val cascadePaused: Boolean = false,
    val cascadeStars: Int = 0,
    val cascadeCleared: Boolean = false,
    val cascadeResumeAvailable: Boolean = false,
    /** The level whose briefing is open, or null when none is. */
    val cascadeIntroLevel: Int? = null,
    val journeyIntroLevel: Int? = null,
    /** The celebration currently earned: 0 none, 1 combo, 2 multi-line, 3 streak, 4 level. */
    val celebrationTier: Int = 0,
    val celebrationLabel: String = "",
    val celebrationTrigger: Int = 0,
    /** The next score milestone, and the consecutive-clearing streak. */
    val milestone: Int = MilestoneStep,
    val streak: Int = 0,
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
                        cascadeResumeAvailable = stored.savedCascade != null,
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

    fun openJourney() {
        _ui.update { it.copy(screen = Screen.Journey, journeyIntroLevel = null) }
    }

    /** The Glass Journey briefing: where a level states its limit, its objective and its reward. */
    fun openJourneyIntro(levelId: Int) {
        if (LevelLibrary.level(levelId) == null) return
        _ui.update {
            it.copy(
                screen = Screen.JourneyIntro,
                journeyIntroLevel = levelId,
                paused = false,
            )
        }
    }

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
        // A save is a position, not a status: one written while the pause sheet was open
        // restores paused, and one whose dock has no legal move restores unplayable. Both
        // are resolved here, before the board is shown, so a restored game never sits
        // frozen with no legal drop and no game over.
        val live = engine.checkStatus(restored)
        _ui.update {
            it.copy(
                session = live,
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
                celebrationTier = 0,
                celebrationLabel = "",
                streak = 0,
                milestone = MilestoneStep,
                journeyIntroLevel = null,
            )
        }
        persist(session)
    }

    // --- gameplay ----------------------------------------------------------------

    fun place(placement: Placement) {
        val session = _ui.value.session ?: return
        if (!session.state.isPlaying || _ui.value.paused) return

        val previousScore = session.state.score
        val result = try {
            engine.place(session, placement)
        } catch (error: IllegalArgumentException) {
            _ui.update { it.copy(toast = "That placement is not legal") }
            return
        }

        shatteredThisGame += result.resolution.shatteredCount

        // The celebration is decided from real events only: a completed objective, a personal
        // best just passed, a score milestone crossed by this move, a streak, or the size of
        // the clear. Nothing here fires on a guess, so the burst always matches what the player
        // just did — and the words name the thing that earned them.
        val crossed = result.state.score / MilestoneStep > previousScore / MilestoneStep
        val bestBefore = _ui.value.stored.bestScore
        val newBest = bestBefore > 0 && previousScore <= bestBefore &&
            result.state.score > bestBefore
        val streakAfter = if (result.didClear) _ui.value.streak + 1 else 0
        val clear = clearAchievement(result.totalLines, result.comboAfter)
        val (tier, label) = when {
            result.status == GameStatus.WON -> 4 to "LEVEL CLEAR!"
            newBest -> 4 to "NEW BEST!"
            clear != null -> clear
            crossed -> 3 to "MILESTONE!"
            else -> 0 to ""
        }

        _ui.update { state ->
            state.copy(
                session = result.session,
                lastMove = result,
                shatterCells = result.resolution.shattered,
                shatterTrigger = state.shatterTrigger + 1,
                scoreAward = result.breakdown.takeIf { !it.isEmpty },
                awardVisible = !result.breakdown.isEmpty,
                totalShatteredThisGame = shatteredThisGame,
                celebrationTier = tier,
                celebrationLabel = label,
                celebrationTrigger = if (tier > 0) {
                    state.celebrationTrigger + 1
                } else {
                    state.celebrationTrigger
                },
                milestone = milestoneAfter(result.state.score),
                streak = streakAfter,
                toast = null,
            )
        }

        persist(result.session)
        handleOutcome(result)
    }

    /** The next multiple of [MilestoneStep] at or after [score]. */
    private fun milestoneAfter(score: Int): Int =
        ((score / MilestoneStep) + 1) * MilestoneStep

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
        // The restored position is checked as well: undo puts the pieces back, and if the
        // restored dock somehow has no legal move the game ends rather than freezing until
        // the process is killed.
        val live = engine.checkStatus(undone)
        _ui.update {
            it.copy(
                session = live,
                shatterCells = emptyList(),
                awardVisible = false,
                paused = false,
                // An undone move has not happened, so nothing it earned is still celebrated.
                celebrationTier = 0,
                streak = 0,
            )
        }
        persist(live)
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
        val playing = session.copy(state = session.state.withStatus(GameStatus.PLAYING))
        // A paused game is not necessarily a playable one: the dock may have run out while
        // the sheet was open, or the session may have been restored paused. Resuming
        // therefore re-checks the position instead of blindly unfreezing it.
        val live = engine.checkStatus(playing)
        _ui.update { it.copy(paused = false, session = live) }
        persist(live)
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

    // --- glass cascade ------------------------------------------------------------

    /**
     * The falling mode.
     *
     * The engine is driven by elapsed time handed in from the screen's own frame clock, so
     * nothing here starts a timer of its own and a paused game costs nothing. The position is
     * written to disk after every lock, which is the same promise the placement mode keeps.
     */

    private val cascadeEngine = CascadeEngine()

    fun openCascade() {
        _ui.update { it.copy(screen = Screen.Cascade, cascadePaused = false, cascadeIntroLevel = null) }
    }

    /** The level briefing, which is where a level with a void or a new pane layout explains itself. */
    fun openCascadeIntro(levelId: Int) {
        _ui.update {
            it.copy(
                screen = Screen.CascadeIntro,
                cascadeIntroLevel = levelId,
                cascadePaused = false,
            )
        }
    }

    fun startCascadeLevel(levelId: Int) {
        val level = CascadeLibrary.level(levelId) ?: return
        val state = cascadeEngine.newGame(level.toConfig())
        _ui.update {
            it.copy(
                cascade = state,
                cascadeGhost = cascadeEngine.ghost(state),
                cascadeLandingRows = cascadeEngine.rowsAtLanding(state),
                cascadeLast = null,
                cascadeShatter = emptyList(),
                cascadeTrigger = 0,
                cascadeAward = null,
                cascadeAwardVisible = false,
                cascadePaused = false,
                cascadeStars = 0,
                cascadeCleared = false,
                cascadeIntroLevel = null,
                screen = Screen.CascadeGame,
                toast = null,
            )
        }
        persistCascade(state)
    }

    fun restartCascade() {
        val config = _ui.value.cascade?.config ?: return
        val state = cascadeEngine.newGame(config)
        _ui.update {
            it.copy(
                cascade = state,
                cascadeGhost = cascadeEngine.ghost(state),
                cascadeLandingRows = cascadeEngine.rowsAtLanding(state),
                cascadeLast = null,
                cascadeShatter = emptyList(),
                cascadeAward = null,
                cascadeAwardVisible = false,
                cascadePaused = false,
                cascadeStars = 0,
                cascadeCleared = false,
            )
        }
        persistCascade(state)
    }

    fun resumeSavedCascade() {
        val encoded = _ui.value.stored.savedCascade ?: return
        val restored = try {
            CascadeCodec.decode(encoded)
        } catch (error: SaveFormatException) {
            viewModelScope.launch { repository.saveCascade(null) }
            _ui.update { it.copy(toast = "That saved run could not be restored") }
            return
        }
        _ui.update {
            it.copy(
                cascade = restored,
                cascadeGhost = cascadeEngine.ghost(restored),
                cascadeLandingRows = cascadeEngine.rowsAtLanding(restored),
                cascadeLast = null,
                cascadeShatter = emptyList(),
                cascadeAward = null,
                cascadeAwardVisible = false,
                cascadePaused = restored.status == FallStatus.PAUSED,
                cascadeStars = 0,
                cascadeCleared = false,
                screen = Screen.CascadeGame,
            )
        }
    }

    /** One frame of falling play. The screen calls this with its own frame delta. */
    fun cascadeTick(elapsedMs: Long) {
        val state = _ui.value.cascade ?: return
        if (!state.isPlaying || _ui.value.cascadePaused) return
        applyCascadeStep(cascadeEngine.advance(state, elapsedMs))
    }

    fun cascadeMove(dx: Int) {
        val state = _ui.value.cascade ?: return
        if (!state.isPlaying || _ui.value.cascadePaused) return
        val input = cascadeEngine.move(state, dx)
        if (input.accepted) adoptCascade(input.state)
    }

    fun cascadeRotate(clockwise: Boolean = true) {
        val state = _ui.value.cascade ?: return
        if (!state.isPlaying || _ui.value.cascadePaused) return
        val input = cascadeEngine.rotate(state, clockwise)
        if (input.accepted) adoptCascade(input.state) else _ui.update { it.copy(toast = "No room to turn") }
    }

    fun cascadeSoftDrop() {
        val state = _ui.value.cascade ?: return
        if (!state.isPlaying || _ui.value.cascadePaused) return
        val input = cascadeEngine.softDrop(state)
        if (input.accepted) adoptCascade(input.state)
    }

    fun cascadeHardDrop() {
        val state = _ui.value.cascade ?: return
        if (!state.isPlaying || _ui.value.cascadePaused) return
        applyCascadeStep(cascadeEngine.hardDrop(state))
    }

    fun pauseCascade() {
        val state = _ui.value.cascade ?: return
        if (!state.isPlaying) return
        val paused = cascadeEngine.pause(state)
        _ui.update { it.copy(cascade = paused, cascadePaused = true) }
        persistCascade(paused)
    }

    fun resumeCascade() {
        val state = _ui.value.cascade ?: return
        val playing = cascadeEngine.resume(state)
        _ui.update { it.copy(cascade = playing, cascadePaused = false) }
        persistCascade(playing)
    }

    /** Back to the level map, keeping the saved position so the run can be resumed. */
    fun leaveCascade() {
        _ui.update { it.copy(screen = Screen.Cascade, cascadePaused = false) }
    }

    fun abandonCascade() {
        _ui.update {
            it.copy(
                screen = Screen.Cascade,
                cascade = null,
                cascadeGhost = null,
                cascadeLast = null,
                cascadeShatter = emptyList(),
                cascadeAwardVisible = false,
                cascadePaused = false,
            )
        }
        viewModelScope.launch { repository.saveCascade(null) }
    }

    fun dismissCascadeAward() {
        _ui.update { it.copy(cascadeAwardVisible = false) }
    }

    fun nextCascadeLevel(): Int? {
        val levelId = _ui.value.cascade?.config?.levelId ?: return null
        return CascadeLibrary.level(levelId + 1)?.id
    }

    private fun adoptCascade(state: CascadeState) {
        _ui.update {
            it.copy(
                cascade = state,
                cascadeGhost = cascadeEngine.ghost(state),
                cascadeLandingRows = cascadeEngine.rowsAtLanding(state),
            )
        }
    }

    private fun applyCascadeStep(step: CascadeStep) {
        val next = step.state
        // A falling clear earns the same achievements as a placement clear, and a level-up or
        // a won run earns the biggest one — decided from the engine's own step.
        val clear = clearAchievement(
            lines = step.clearedRows.size,
            combo = if (step.didClear) next.combo else 0,
        )
        val (tier, label) = when {
            next.status == FallStatus.WON -> 4 to "DESCENT COMPLETE!"
            step.levelUp -> 3 to "LEVEL ${next.level}!"
            clear != null -> clear
            else -> 0 to ""
        }
        _ui.update {
            it.copy(
                cascade = next,
                cascadeGhost = cascadeEngine.ghost(next),
                cascadeLandingRows = cascadeEngine.rowsAtLanding(next),
                celebrationTier = if (tier > 0) tier else it.celebrationTier,
                celebrationLabel = if (tier > 0) label else it.celebrationLabel,
                celebrationTrigger = if (tier > 0) {
                    it.celebrationTrigger + 1
                } else {
                    it.celebrationTrigger
                },
                // Only a lock is an event worth animating: a gravity frame that merely moved
                // the piece would otherwise restart the sound effect every frame.
                cascadeLast = if (step.locked > 0) step else it.cascadeLast,
                cascadeShatter = step.shattered,
                cascadeTrigger = if (step.shattered.isEmpty()) {
                    it.cascadeTrigger
                } else {
                    it.cascadeTrigger + 1
                },
                cascadeAward = if (step.awards.isEmpty()) {
                    it.cascadeAward
                } else {
                    step.latestAward?.breakdown?.takeIf { award -> !award.isEmpty }
                },
                // A frame with no lock must not dismiss the award it is already showing.
                cascadeAwardVisible = if (step.awards.isEmpty()) {
                    it.cascadeAwardVisible
                } else {
                    step.latestAward != null
                },
            )
        }
        if (step.locked > 0) persistCascade(next)
        when (next.status) {
            FallStatus.WON -> recordCascadeWin(next)
            FallStatus.LOST -> recordCascadeLoss(next)
            else -> Unit
        }
    }

    private fun recordCascadeWin(state: CascadeState) {
        val levelId = state.config.levelId
        val stars = levelId?.let { CascadeLibrary.level(it)?.starsFor(state.score) } ?: 3
        _ui.update {
            it.copy(
                cascadeStars = stars,
                cascadeCleared = true,
                cascadeAwardVisible = false,
                cascadePaused = false,
            )
        }
        viewModelScope.launch {
            if (levelId != null) repository.recordCascadeLevel(levelId, stars, state.score)
            repository.recordCascadeRun(state.score, state.linesCleared, state.shatteredCells)
            repository.saveCascade(null)
        }
    }

    private fun recordCascadeLoss(state: CascadeState) {
        _ui.update {
            it.copy(
                cascadeStars = 0,
                cascadeCleared = false,
                cascadeAwardVisible = false,
                cascadePaused = false,
            )
        }
        viewModelScope.launch {
            repository.recordCascadeRun(state.score, state.linesCleared, state.shatteredCells)
            repository.saveCascade(null)
        }
    }

    private fun persistCascade(state: CascadeState?) {
        val encoded = if (state == null) null else CascadeCodec.encode(state)
        viewModelScope.launch { repository.saveCascade(encoded) }
    }

    // --- settings ----------------------------------------------------------------

    fun setSound(enabled: Boolean) = launchSetting { repository.setSound(enabled) }

    fun setMusic(enabled: Boolean) = launchSetting { repository.setMusic(enabled) }

    fun setHaptics(enabled: Boolean) = launchSetting { repository.setHaptics(enabled) }

    fun setHapticStrength(strength: Int) =
        launchSetting { repository.setHapticStrength(strength) }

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


/**
 * How far apart the score milestones are.
 *
 * A milestone is a score the player can actually reach inside a session — a step of 2,500 is
 * roughly two clean clears — so the trophy HUD's bar moves often enough to mean something,
 * and a celebration does not fire so rarely that it reads as noise.
 */
private const val MilestoneStep: Int = 2500


/**
 * The achievement a clear earned, from the two things the player actually did: how many lines
 * went at once, and how many clears in a row that was.
 *
 * The thresholds are reachable from the real rules — a move can clear at most a handful of
 * lines, and the combo counter only rises while clears keep landing — so every label can be
 * earned and a routine placement earns none. A long streak outranks a line count, because
 * keeping a run alive is the harder thing to do; a big simultaneous clear outranks a short
 * streak, because it is rarer.
 */
internal fun clearAchievement(lines: Int, combo: Int): Pair<Int, String>? = when {
    combo >= 8 -> 4 to "LEGENDARY!"
    lines >= 5 -> 4 to "FANTASTIC!"
    lines == 4 -> 4 to "PERFECT!"
    combo >= 6 -> 3 to "AWESOME!"
    combo >= 4 -> 3 to "EXCELLENT!"
    lines == 3 -> 3 to "WELL DONE!"
    combo >= 3 -> 2 to "GREAT JOB!"
    lines == 2 -> 2 to "VERY GOOD!"
    lines == 1 -> 1 to "NICE!"
    else -> null
}

/**
 * A short phoneme table, played through the device's own text-to-speech engine.
 *
 * The brief asks for spoken achievements and forbids paid services and unlicensed samples, so
 * the middle road is the platform's own synthesiser with an **earcon** in front of it: a short
 * rising sparkle that lands the announcement in the game's own sound world before the words
 * arrive, and keeps the celebration cheerful even where no speech engine is installed.
 *
 * The table is a preference for a bright, encouraging delivery — words that are short and
 * exclamatory read better from a synthetic voice than long sentences — and falls back to the
 * label itself where a line is missing.
 */
internal object VictoryVoice {
    fun lineFor(label: String): String = when (label) {
        "NICE!" -> "Nice!"
        "VERY GOOD!" -> "Very good!"
        "GREAT JOB!" -> "Great job!"
        "WELL DONE!" -> "Well done!"
        "EXCELLENT!" -> "Excellent!"
        "AWESOME!" -> "Awesome!"
        "PERFECT!" -> "Perfect!"
        "FANTASTIC!" -> "Fantastic!"
        "LEGENDARY!" -> "Legendary!"
        "NEW BEST!" -> "New best score!"
        "LEVEL CLEAR!" -> "Level clear!"
        "DESCENT COMPLETE!" -> "Descent complete!"
        "MILESTONE!" -> "Milestone!"
        else -> label.trimEnd('!').lowercase().replaceFirstChar { it.uppercase() }
    }
}

