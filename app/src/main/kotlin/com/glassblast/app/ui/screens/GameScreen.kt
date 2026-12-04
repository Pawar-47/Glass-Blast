package com.glassblast.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.glassblast.app.audio.GlassHaptics
import com.glassblast.app.audio.GlassSound
import com.glassblast.app.audio.GlassAudio
import com.glassblast.app.game.GameViewModel
import com.glassblast.app.game.UiState
import com.glassblast.app.ui.components.BadgeTone
import com.glassblast.app.ui.components.GlassBadge
import com.glassblast.app.ui.components.GlassIconButton
import com.glassblast.app.ui.components.GlassModal
import com.glassblast.app.ui.components.GlassPanel
import com.glassblast.app.ui.components.GlassPrimaryButton
import com.glassblast.app.ui.components.GlassQuickToggle
import com.glassblast.app.ui.components.GlassSecondaryButton
import com.glassblast.app.ui.components.GlassToggleRow
import com.glassblast.app.ui.game.ScoreHud
import com.glassblast.app.ui.game.GameplayTable
import com.glassblast.app.ui.glass.CelebrationOverlay
import com.glassblast.app.ui.glass.DailyCalendar3DIcon
import com.glassblast.app.ui.glass.LotusZen3DIcon
import com.glassblast.app.ui.glass.Map3DIcon
import com.glassblast.app.ui.glass.PlayTriangle3DIcon
import com.glassblast.app.ui.glass.ShatterQuality
import com.glassblast.app.ui.glass.Star3DIcon
import com.glassblast.app.ui.glass.Trophy3DIcon
import com.glassblast.app.ui.theme.GlassRadii
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.auroraBackground
import com.glassblast.app.ui.theme.glassPanelBrush
import com.glassblast.app.ui.theme.glassPanelFill
import com.glassblast.app.ui.theme.glassPanelRim
import com.glassblast.engine.game.GameMode
import com.glassblast.engine.game.GameStatus
import kotlinx.coroutines.delay

/**
 * The gameplay screen: HUD, board, dock, and the pause and game-over sheets.
 *
 * The screen owns no rules. It reacts to [UiState] and forwards intents, which is why a
 * paused game can be restored from disk with every counter intact.
 */
@Composable
fun GameScreen(
    ui: UiState,
    viewModel: GameViewModel,
    audio: GlassAudio,
    haptics: GlassHaptics,
) {
    val palette = GlassTheme.palette
    val session = ui.session

    if (session == null) {
        LaunchedEffect(Unit) { viewModel.goHome() }
        return
    }

    val state = session.state
    val config = state.config

    // Fragment budget follows the device's own heap class rather than a guess.
    val quality = remember {
        val heapMb = Runtime.getRuntime().maxMemory() / (1024L * 1024L)
        when {
            heapMb >= 256 -> ShatterQuality.HIGH
            heapMb >= 128 -> ShatterQuality.MEDIUM
            else -> ShatterQuality.LOW
        }
    }

    LaunchedEffect(ui.toast) {
        if (ui.toast != null) {
            delay(2200)
            viewModel.clearToast()
        }
    }
    LaunchedEffect(ui.awardVisible) {
        if (ui.awardVisible) {
            delay(1400)
            viewModel.dismissAward()
        }
    }

    Box(modifier = Modifier.fillMaxSize().auroraBackground(palette)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = GlassSpacing.pageMargin, vertical = GlassSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
        ) {
            // --- top HUD ---------------------------------------------------------
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassBadge(
                    // The export's level header names the stage and its level together; on
                    // the endless modes the mode's own title is what belongs there.
                    text = when {
                        config.mode == GameMode.JOURNEY && config.levelId != null ->
                            "Level ${config.levelId} · ${config.title}"
                        else -> config.title.ifEmpty { config.mode.displayName }
                    },
                    icon = null,
                    // Each mode announces itself with its own glyph rather than its own
                    // colour: identity through iconography inside one universal system.
                    leading = {
                        when (config.mode) {
                            GameMode.ZEN -> LotusZen3DIcon(modifier = Modifier.size(16.dp))
                            GameMode.JOURNEY -> Map3DIcon(modifier = Modifier.size(16.dp))
                            GameMode.DAILY -> DailyCalendar3DIcon(modifier = Modifier.size(16.dp))
                            else -> PlayTriangle3DIcon(modifier = Modifier.size(14.dp))
                        }
                    },
                )
                Spacer(Modifier.width(GlassSpacing.sm))
                if (config.mode == GameMode.ZEN) {
                    // The design's zen header: the mode says outright that nothing here is
                    // timed, so the player can see the promise before the first piece.
                    GlassBadge(text = "No timer", tone = BadgeTone.SUCCESS)
                    Spacer(Modifier.width(GlassSpacing.sm))
                }
                if (state.combo > 1) {
                    GlassBadge(
                        text = "Combo ×${state.combo}",
                        tone = BadgeTone.NUMERIC,
                        icon = Icons.Rounded.Refresh,
                    )
                }
                Spacer(Modifier.weight(1f))
                GlassIconButton(
                    icon = Icons.Rounded.Pause,
                    contentDescription = "Pause game",
                    onClick = {
                        audio.play(GlassSound.UI)
                        viewModel.pause()
                    },
                )
            }

            // --- trophy HUD, or the zen flow counter ---------------------------------
            if (config.mode == GameMode.ZEN) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        // The same panel as the board and the drawer beneath it.
                        .background(
                            brush = glassPanelBrush(palette),
                            shape = RoundedCornerShape(GlassRadii.lg),
                        )
                        .border(1.dp, glassPanelRim(palette), RoundedCornerShape(GlassRadii.lg))
                        .padding(horizontal = GlassSpacing.lg, vertical = GlassSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lines Cleared",
                            style = GlassTheme.type.labelSmall,
                            color = palette.onSurfaceVariant,
                        )
                        Text(
                            text = state.linesCleared.toString(),
                            style = GlassTheme.type.score,
                            color = palette.onSurface,
                        )
                    }
                    Text(
                        text = "Endless · Lavender Calm",
                        style = GlassTheme.type.bodySmall,
                        color = palette.onSurfaceVariant,
                    )
                }
            } else {
                ScoreHud(
                    score = state.score,
                    best = ui.stored.bestScore,
                    streak = ui.streak,
                    milestone = ui.milestone,
                    trailingLabel = when (config.mode) {
                        GameMode.JOURNEY -> "Moves left"
                        GameMode.DAILY -> "Daily best"
                        else -> "Best"
                    },
                    trailingValue = when (config.mode) {
                        GameMode.JOURNEY -> (state.moveLimitRemaining ?: 0).toString()
                        else -> formatScore(ui.stored.bestScore)
                    },
                )
            }

            // --- objective -------------------------------------------------------
            val objective = state.objectiveProgress
            if (objective != null) {
                // The export's objective strip: one glass panel, the goal on the left and
                // the moves left in the level's amber on the right, over the progress.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = glassPanelBrush(palette),
                            shape = RoundedCornerShape(GlassRadii.lg),
                        )
                        .border(1.dp, glassPanelRim(palette), RoundedCornerShape(GlassRadii.lg))
                        .padding(horizontal = GlassSpacing.md, vertical = GlassSpacing.sm),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = objective.title,
                                style = GlassTheme.type.labelSmall,
                                color = palette.onSurface,
                            )
                            Text(
                                text = objective.detail,
                                style = GlassTheme.type.scoreSmall,
                                color = palette.onSurface,
                            )
                        }
                        val movesLeft = state.moveLimitRemaining
                        if (movesLeft != null) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Moves left",
                                    style = GlassTheme.type.labelSmall,
                                    color = palette.onSurface,
                                )
                                Text(
                                    text = movesLeft.toString(),
                                    style = GlassTheme.type.scoreSmall,
                                    color = palette.warning,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(GlassSpacing.xs))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .background(palette.surfaceHigh, RoundedCornerShape(GlassRadii.full)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(objective.fraction)
                                .fillMaxHeight()
                                .background(palette.success, RoundedCornerShape(GlassRadii.full)),
                        )
                    }
                }
            }

            // --- board + dock ----------------------------------------------------
            GameplayTable(
                state = state,
                onPlace = { placement ->
                    viewModel.clearHint()
                    viewModel.place(placement)
                },
                onPickup = {
                    audio.play(GlassSound.PICKUP, volume = 0.7f)
                    haptics.pickup()
                },
                onSelect = {
                    audio.play(GlassSound.PICKUP, volume = 0.5f)
                    haptics.select()
                },
                onInvalidDrop = {
                    audio.play(GlassSound.INVALID, volume = 0.6f)
                    haptics.invalid()
                },
                shatterCells = ui.shatterCells,
                shatterTrigger = ui.shatterTrigger,
                shatterQuality = quality,
                // The same tier that decides the words, the sound and the haptic decides how
                // hard the glass breaks.
                shatterBoost = ui.celebrationTier / 4f,
                modifier = Modifier.weight(1f),
            )

            // --- bottom controls -------------------------------------------------
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassSecondaryButton(
                    label = "Undo",
                    icon = Icons.Rounded.Undo,
                    onClick = {
                        audio.play(GlassSound.UI)
                        viewModel.undo()
                    },
                    enabled = session.canUndo,
                    modifier = Modifier.weight(1f),
                )
                GlassIconButton(
                    icon = if (ui.stored.soundEnabled) {
                        Icons.Rounded.VolumeUp
                    } else {
                        Icons.Rounded.VolumeOff
                    },
                    contentDescription = "Toggle sound effects",
                    active = ui.stored.soundEnabled,
                    onClick = {
                        viewModel.setSound(!ui.stored.soundEnabled)
                        audio.play(GlassSound.UI)
                    },
                )
            }

            // The two quick switches the player reaches for mid-game, in the footer's own
            // space rather than a new panel: compact labelled capsules, each half the row.
            // They write the same settings the Settings screen writes, so the two can never
            // disagree, and the choice survives the app being closed.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassQuickToggle(
                    icon = if (ui.stored.musicEnabled) {
                        Icons.Rounded.MusicNote
                    } else {
                        Icons.Rounded.MusicOff
                    },
                    label = "Music",
                    checked = ui.stored.musicEnabled,
                    onCheckedChange = viewModel::setMusic,
                    modifier = Modifier.weight(1f),
                )
                GlassQuickToggle(
                    icon = Icons.Rounded.Vibration,
                    label = "Haptics",
                    checked = ui.stored.hapticsEnabled,
                    onCheckedChange = viewModel::setHaptics,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // The celebration sits above the board's top edge and never over the cells the player
        // is still reading, so a burst cannot hide the move it is celebrating.
        CelebrationOverlay(
            trigger = ui.celebrationTrigger,
            tier = ui.celebrationTier,
            label = ui.celebrationLabel,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.46f)
                .align(Alignment.TopCenter)
                .padding(top = 96.dp),
            enabled = !GlassTheme.reducedMotion,
        )

        // --- award toast ---------------------------------------------------------
        AnimatedVisibility(
            visible = ui.awardVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 120.dp),
        ) {
            val award = ui.scoreAward
            if (award != null) {
                val headline = award.headline
                Row(
                    modifier = Modifier
                        .background(palette.inverseSurface, RoundedCornerShape(GlassRadii.full))
                        .padding(horizontal = GlassSpacing.lg, vertical = GlassSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = headline?.label ?: "Points",
                        style = GlassTheme.type.label,
                        color = palette.inverseOnSurface,
                    )
                    Spacer(Modifier.width(GlassSpacing.sm))
                    Text(
                        text = "+${formatScore(award.total)}",
                        style = GlassTheme.type.scoreSmall,
                        color = Color(0xFF6EE7B7),
                    )
                }
            }
        }

        // --- toast message -------------------------------------------------------
        AnimatedVisibility(
            visible = ui.toast != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 140.dp),
        ) {
            Text(
                text = ui.toast.orEmpty(),
                style = GlassTheme.type.labelSmall,
                color = palette.inverseOnSurface,
                modifier = Modifier
                    .background(palette.inverseSurface, RoundedCornerShape(GlassRadii.full))
                    .padding(horizontal = GlassSpacing.lg, vertical = GlassSpacing.sm),
            )
        }

        // --- pause sheet, following the design's floating pause modal -------------
        if (ui.paused) {
            GlassModal(onDismiss = { viewModel.resume() }) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    // The export's pause-badge-glow: a lit lilac disc with its own halo.
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .shadow(
                                elevation = 20.dp,
                                shape = RoundedCornerShape(GlassRadii.full),
                            )
                            .background(
                                brush = Brush.verticalGradient(
                                    listOf(
                                        palette.secondary,
                                        palette.primary,
                                        palette.primaryContainer,
                                    ),
                                ),
                                shape = RoundedCornerShape(GlassRadii.full),
                            )
                            .border(
                                2.dp,
                                palette.accent.copy(alpha = 0.55f),
                                RoundedCornerShape(GlassRadii.full),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = null,
                            tint = palette.onSurface,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
                Spacer(Modifier.height(GlassSpacing.md))
                Text(
                    text = "Game Paused",
                    style = GlassTheme.type.headlineSmall,
                    color = palette.onSurface,
                )
                Spacer(Modifier.height(GlassSpacing.xs))
                Text(
                    text = "Take a break and come back soon!",
                    style = GlassTheme.type.bodySmall,
                    color = palette.onSurface,
                )
                Spacer(Modifier.height(GlassSpacing.md))
                // The run's own numbers, in the same panel as the rest of the game rather
                // than as a line of small print: a paused player is checking exactly these.
                GlassPanel(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = GlassSpacing.md, vertical = GlassSpacing.sm),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        StatBlock("Score", formatScore(state.score))
                        StatBlock("Moves", state.moves.toString())
                    }
                }
                Spacer(Modifier.height(GlassSpacing.lg))
                // One button system: all three actions are the same component at the same
                // height with the same type. Resume is the emphasised fill; the other two are
                // the card ramp, which is a state, not a different colour scheme.
                GlassSecondaryButton(
                    label = "Resume",
                    icon = Icons.Rounded.PlayArrow,
                    emphasis = true,
                    onClick = { viewModel.resume() },
                )
                Spacer(Modifier.height(GlassSpacing.sm))
                // The edition keeps the three quick toggles in the pause sheet itself, so a
                // player can quiet the game without leaving it.
                GlassToggleRow(
                    title = "Sound effects",
                    checked = ui.stored.soundEnabled,
                    onCheckedChange = { viewModel.setSound(it) },
                )
                GlassToggleRow(
                    title = "Music",
                    checked = ui.stored.musicEnabled,
                    onCheckedChange = { viewModel.setMusic(it) },
                )
                GlassToggleRow(
                    title = "Haptics",
                    checked = ui.stored.hapticsEnabled,
                    onCheckedChange = { viewModel.setHaptics(it) },
                )
                Spacer(Modifier.height(GlassSpacing.sm))
                GlassSecondaryButton(
                    label = "Restart",
                    icon = Icons.Rounded.RestartAlt,
                    onClick = { viewModel.restartCurrent() },
                )
                Spacer(Modifier.height(GlassSpacing.sm))
                GlassSecondaryButton(
                    label = "Home",
                    icon = Icons.Rounded.Home,
                    onClick = {
                        viewModel.leaveGame()
                        viewModel.goHome()
                    },
                )
            }
        }

        // --- game over sheet, following the design's game-over screen -------------
        if (state.status == GameStatus.LOST) {
            GlassModal(onDismiss = { viewModel.goHome() }, dismissible = false) {
                // The export's celebration: a jewel star, a glowing trophy trophy and a star.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Star3DIcon(modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(GlassSpacing.sm))
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .background(
                                palette.surfaceContainer,
                                RoundedCornerShape(GlassRadii.full),
                            )
                            .border(
                                1.dp,
                                glassPanelRim(palette),
                                RoundedCornerShape(GlassRadii.full),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Trophy3DIcon(modifier = Modifier.size(46.dp))
                    }
                    Spacer(Modifier.width(GlassSpacing.sm))
                    Star3DIcon(modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.height(GlassSpacing.sm))
                if (ui.lastGameBest) {
                    GlassBadge(text = "New personal best ★", tone = BadgeTone.NUMERIC)
                    Spacer(Modifier.height(GlassSpacing.xs))
                }
                Text(
                    text = if (config.mode == GameMode.JOURNEY) "No More Moves" else "Board Full",
                    style = GlassTheme.type.headlineSmall,
                    color = palette.onSurface,
                )
                Spacer(Modifier.height(GlassSpacing.xs))
                Text(
                    text = "${config.title.ifEmpty { config.mode.displayName }} · " +
                        "no piece in the dock fits anywhere. That is a fair ending — the " +
                        "door was closing for a while.",
                    style = GlassTheme.type.bodySmall,
                    color = palette.onSurfaceVariant,
                )
                Spacer(Modifier.height(GlassSpacing.lg))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Final score",
                        style = GlassTheme.type.labelSmall,
                        color = palette.onSurfaceVariant,
                    )
                    Text(
                        text = formatScore(state.score),
                        style = GlassTheme.type.headline,
                        color = palette.onSurface,
                    )
                }
                Spacer(Modifier.height(GlassSpacing.md))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    StatBlock("Lines", state.linesCleared.toString())
                    StatBlock("Max combo", "×${state.bestCombo}")
                    StatBlock("Crystals", state.cellsCleared.toString())
                }
                Spacer(Modifier.height(GlassSpacing.xl))
                GlassPrimaryButton(
                    label = "Play Again",
                    icon = Icons.Rounded.Refresh,
                    onClick = { viewModel.restartCurrent() },
                )
                Spacer(Modifier.height(GlassSpacing.sm))
                GlassSecondaryButton(
                    label = "Back to Home",
                    onClick = { viewModel.goHome() },
                )
            }
        }
    }
}

@Composable
internal fun StatBlock(label: String, value: String) {
    val palette = GlassTheme.palette
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = GlassTheme.type.scoreSmall, color = palette.onSurface)
        Text(text = label, style = GlassTheme.type.labelSmall, color = palette.onSurfaceVariant)
    }
}
