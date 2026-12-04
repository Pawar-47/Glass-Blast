package com.glassblast.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.glassblast.app.audio.GlassSound
import com.glassblast.app.audio.GlassHaptics
import com.glassblast.app.audio.HapticStrength
import com.glassblast.app.audio.LocalGlassHaptics
import com.glassblast.app.audio.rememberGlassAmbient
import com.glassblast.app.audio.rememberGlassAudio
import com.glassblast.app.game.GameViewModel
import com.glassblast.app.game.UiState
import com.glassblast.app.game.VictoryVoice
import com.glassblast.app.ui.nav.Screen
import com.glassblast.app.ui.screens.CascadeGameScreen
import com.glassblast.app.ui.screens.CascadeIntroScreen
import com.glassblast.app.ui.screens.CascadeScreen
import com.glassblast.app.ui.screens.DailyScreen
import com.glassblast.app.ui.screens.GameScreen
import com.glassblast.app.ui.screens.HomeScreen
import com.glassblast.app.ui.screens.JourneyIntroScreen
import com.glassblast.app.ui.screens.JourneyMapScreen
import com.glassblast.app.ui.screens.ModesScreen
import com.glassblast.app.ui.screens.ResultsScreen
import com.glassblast.app.ui.screens.SettingsScreen
import com.glassblast.app.ui.screens.TutorialScreen
import com.glassblast.app.ui.glass.SplashHost
import com.glassblast.app.ui.theme.GlassBlastTheme
import com.glassblast.app.ui.theme.GlassMotion
import com.glassblast.engine.game.GameStatus

private val EnterEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private val ExitEasing = CubicBezierEasing(0.3f, 0f, 1f, 1f)

/**
 * The application root.
 *
 * Screen transitions use the design system's own easing and duration, and collapse to a
 * crossfade when reduced motion is on. Sound and haptics are driven from here by watching
 * the engine's results, so no screen has to remember to play anything.
 */
@Composable
fun GlassBlastApp(
    viewModel: GameViewModel,
    haptics: GlassHaptics,
    /** Closes the application. Handed in by the Activity, which is the only owner of it. */
    onExit: () -> Unit = {},
) {
    val ui: UiState by viewModel.ui.collectAsStateWithLifecycle()

    GlassBlastTheme(
        darkTheme = ui.isDarkTheme ?: androidx.compose.foundation.isSystemInDarkTheme(),
        reducedMotion = ui.stored.reducedMotion,
        facetSymbols = ui.stored.facetSymbols,
        leftHanded = ui.stored.leftHanded,
    ) {
        val audio = rememberGlassAudio(ui.stored.soundEnabled)
        // The player is remembered at this root, so it outlives every screen: the switch only
        // starts and pauses it.
        rememberGlassAmbient(ui.stored.musicEnabled)
        // One haptics engine, driven by two settings that mean exactly what they say: the
        // switch silences every pattern, the strength scales every amplitude.
        haptics.enabled = ui.stored.hapticsEnabled
        haptics.strength = HapticStrength.fromIndex(ui.stored.hapticStrength)

        // One place decides what a move sounds and feels like.
        LaunchedEffect(ui.shatterTrigger, ui.lastMove) {
            val move = ui.lastMove ?: return@LaunchedEffect
            when {
                move.resolution.prismActivations > 0 -> audio.play(GlassSound.PRISM)
                move.resolution.explosiveActivations > 0 -> audio.play(GlassSound.EXPLOSIVE)
                move.comboAfter >= 3 -> audio.play(GlassSound.COMBO)
                move.resolution.waves > 1 -> audio.play(GlassSound.CHAIN)
                move.resolution.totalLines > 0 -> audio.play(GlassSound.LINE)
                else -> audio.play(GlassSound.PLACE)
            }
            if (move.resolution.shatteredCount > 0) {
                audio.play(GlassSound.SHATTER, volume = 0.9f)
                // The heaviest clear in the game gets the heavy impact: an explosive pane, or
                // two or more lines at once. One pane is the ordinary shatter, so the two
                // never feel alike.
                if (move.resolution.explosiveActivations > 0 ||
                    move.resolution.totalLines >= 2
                ) {
                    haptics.impact()
                } else {
                    haptics.shatter(move.resolution.totalLines)
                }
            } else {
                haptics.place()
            }
            when (move.status) {
                GameStatus.WON -> {
                    audio.play(GlassSound.LEVEL_COMPLETE)
                    haptics.win()
                }
                GameStatus.LOST -> audio.play(GlassSound.GAME_OVER)
                else -> Unit
            }
        }

        // A celebration is heard and felt only when it was earned, and the tier decides how
        // loud: one stinger per tier, and a haptic pattern that matches it. Tier 4 is reserved
        // for the biggest things a player can do, so it gets the longest sound.
        LaunchedEffect(ui.celebrationTrigger) {
            if (ui.celebrationTrigger == 0) return@LaunchedEffect
            when (ui.celebrationTier) {
                4 -> audio.play(
                    if (ui.celebrationLabel == "NEW BEST!") GlassSound.BEST else GlassSound.PERFECT,
                )
                3 -> audio.play(GlassSound.MILESTONE)
                2 -> audio.play(GlassSound.GREAT)
                1 -> audio.play(GlassSound.NICE, volume = 0.85f)
            }
            // A milestone is the tier-3 celebration, and it has its own three-beat pattern;
            // every other tier gets the shorter celebration of its size.
            if (ui.celebrationTier > 0) {
                if (ui.celebrationTier == 3) {
                    haptics.milestone()
                } else {
                    haptics.celebrate(ui.celebrationTier)
                }
            }
            // The words are spoken as well as drawn, through the platform's own engine, at the
            // same tier that chose the sound. Silent when Sound Effects is off.
            audio.speak(VictoryVoice.lineFor(ui.celebrationLabel))
        }

        val reduced = ui.stored.reducedMotion
        // AnimatedContent declares its transitions against its own scope, so the receiver type
        // is stated explicitly. A plain () -> ContentTransform does not convert to it, and
        // guessing wrong also hides the content lambda from the compiler, which is why a type
        // error here surfaced as a wall of "composable invocations" errors below.
        val transitionSpec:
            androidx.compose.animation.AnimatedContentTransitionScope<Screen>.() -> androidx.compose.animation.ContentTransform =
            if (reduced) {
            {
                fadeIn(tween(GlassMotion.ReducedFadeMs)) togetherWith
                    fadeOut(tween(GlassMotion.ReducedFadeMs))
            }
        } else {
            {
                (
                    slideInHorizontally(tween(GlassMotion.SurfaceEnterMs, easing = EnterEasing)) {
                        it / 8
                    } + fadeIn(tween(GlassMotion.SurfaceEnterMs))
                    ) togetherWith (
                    slideOutHorizontally(tween(GlassMotion.SurfaceExitMs, easing = ExitEasing)) {
                        -it / 12
                    } + fadeOut(tween(GlassMotion.SurfaceExitMs))
                    )
            }
        }

        // The splash sits above the whole tree, so the home screen is composed and laid out
        // underneath it before it fades: the transition is a fade of one layer rather than a jump
        // between two screens. It is skipped when a game is waiting to be resumed.
        //
        // The haptics engine is provided to the whole tree here, so every button — home,
        // settings, a sheet, a game — gets the same subtle press without a screen handing one
        // down, and the switch that silences it is the one setting.
        CompositionLocalProvider(LocalGlassHaptics provides haptics) {
            SplashHost(enabled = ui.stored.gamesPlayed == 0 && !ui.resumeAvailable) {
                AnimatedContent(
                    targetState = ui.screen,
                    transitionSpec = transitionSpec,
                    label = "screen",
                    modifier = Modifier.fillMaxSize(),
                ) { screen ->
                    when (screen) {
                        Screen.Home -> HomeScreen(ui = ui, viewModel = viewModel, onExit = onExit)
                        Screen.Modes -> ModesScreen(ui = ui, viewModel = viewModel)
                        Screen.Journey -> JourneyMapScreen(ui = ui, viewModel = viewModel)
                        Screen.JourneyIntro -> JourneyIntroScreen(ui = ui, viewModel = viewModel)
                        Screen.Daily -> DailyScreen(ui = ui, viewModel = viewModel)
                        Screen.Settings ->
                            SettingsScreen(ui = ui, viewModel = viewModel, onExit = onExit)
                        Screen.Tutorial -> TutorialScreen(ui = ui, viewModel = viewModel)
                        Screen.Game -> GameScreen(
                            ui = ui,
                            viewModel = viewModel,
                            audio = audio,
                            haptics = haptics,
                        )
                        Screen.Results -> ResultsScreen(ui = ui, viewModel = viewModel)
                        Screen.Cascade -> CascadeScreen(ui = ui, viewModel = viewModel)
                        Screen.CascadeIntro -> CascadeIntroScreen(ui = ui, viewModel = viewModel)
                        Screen.CascadeGame -> CascadeGameScreen(
                            ui = ui,
                            viewModel = viewModel,
                            audio = audio,
                            haptics = haptics,
                        )
                    }
                }
            }
        }
    }
}
