package com.glassblast.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassblast.app.audio.GlassAudio
import com.glassblast.app.audio.GlassHaptics
import com.glassblast.app.audio.GlassSound
import com.glassblast.app.game.GameViewModel
import com.glassblast.app.game.UiState
import com.glassblast.app.ui.cascade.CascadeBoard
import com.glassblast.app.ui.components.BadgeTone
import com.glassblast.app.ui.components.GlassBadge
import com.glassblast.app.ui.components.GlassIconButton
import com.glassblast.app.ui.components.GlassModal
import com.glassblast.app.ui.components.GlassPanel
import com.glassblast.app.ui.components.GlassPrimaryButton
import com.glassblast.app.ui.components.GlassQuickToggle
import com.glassblast.app.ui.components.GlassSecondaryButton
import com.glassblast.app.ui.game.DockSizing
import com.glassblast.app.ui.game.ScoreHud
import com.glassblast.app.ui.glass.CelebrationOverlay
import com.glassblast.app.ui.glass.GlassSurface
import com.glassblast.app.ui.glass.ShatterQuality
import com.glassblast.app.ui.glass.Trophy3DIcon
import com.glassblast.app.ui.glass.drawGlassCell
import com.glassblast.app.ui.theme.GlassRadii
import com.glassblast.app.ui.theme.GlassMotion
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.auroraBackground
import com.glassblast.app.ui.theme.glassCtaBrush
import com.glassblast.app.ui.theme.glassFamilyOf
import com.glassblast.app.ui.theme.glassPanelFill
import com.glassblast.app.ui.theme.glassPanelRim
import com.glassblast.app.ui.theme.glassPillBrush
import com.glassblast.engine.fall.CascadePiece
import com.glassblast.engine.fall.CascadeSpeed
import com.glassblast.engine.fall.CascadeState
import com.glassblast.engine.fall.FallStatus
import kotlinx.coroutines.delay

/**
 * The falling gameplay screen: HUD, field, the queue, controls, and the sheets.
 *
 * This screen owns exactly one thing the engine cannot: the clock. A frame loop asks the view
 * model to advance gravity by the frame's own delta, so the engine never reads a stopwatch and a
 * paused or finished game costs nothing. Pausing simply stops asking.
 *
 * Everything else is a translation of [UiState]: the board, the ghost, the rows that would
 * clear, the queue and the awards are all decided by the engine and only drawn here.
 */
@Composable
fun CascadeGameScreen(
    ui: UiState,
    viewModel: GameViewModel,
    audio: GlassAudio,
    haptics: GlassHaptics,
) {
    val palette = GlassTheme.palette
    val state = ui.cascade

    if (state == null) {
        LaunchedEffect(Unit) { viewModel.openCascade() }
        return
    }

    val quality = remember {
        val heapMb = Runtime.getRuntime().maxMemory() / (1024L * 1024L)
        when {
            heapMb >= 256 -> ShatterQuality.HIGH
            heapMb >= 128 -> ShatterQuality.MEDIUM
            else -> ShatterQuality.LOW
        }
    }
    val leftHanded = GlassTheme.leftHanded

    // The only clock in the falling mode. It asks for frames while the run is live and stops
    // asking the moment the run is paused, won or lost.
    LaunchedEffect(state.config.levelId, state.status) {
        if (state.status != FallStatus.PLAYING) return@LaunchedEffect
        var previous = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val deltaMs = (now - previous) / 1_000_000L
            previous = now
            viewModel.cascadeTick(deltaMs.coerceIn(0L, 120L))
        }
    }

    // Sound and haptics follow the engine's own events, never a guess about what happened.
    LaunchedEffect(ui.cascadeLast) {
        val step = ui.cascadeLast ?: return@LaunchedEffect
        if (step.locked > 0) audio.play(GlassSound.PLACE, volume = 0.7f)
        if (step.destroyedObstacles.isNotEmpty()) audio.play(GlassSound.CRACK)
        if (step.didClear) {
            audio.play(GlassSound.SHATTER, volume = 0.9f)
            // Two rows or more is the heavy impact, exactly as a multi-line clear is in the
            // placement mode: the two modes break with the same vocabulary.
            if (step.clearedRows.size >= 2) {
                haptics.impact()
            } else {
                haptics.shatter(step.clearedRows.size)
            }
        }
        if (step.levelUp) {
            audio.play(GlassSound.COMBO)
            haptics.combo()
        }
        when (step.state.status) {
            FallStatus.WON -> {
                audio.play(GlassSound.LEVEL_COMPLETE)
                haptics.win()
            }
            FallStatus.LOST -> audio.play(GlassSound.GAME_OVER)
            else -> Unit
        }
    }

    LaunchedEffect(ui.cascadeAwardVisible) {
        if (ui.cascadeAwardVisible) {
            delay(1200)
            viewModel.dismissCascadeAward()
        }
    }

    LaunchedEffect(ui.toast) {
        if (ui.toast != null) {
            delay(1600)
            viewModel.clearToast()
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
            // --- the HUD: one cluster of score, level, combo and pause ----------------
            // Score, level, speed, combo and pause used to be three separate surfaces at three
            // sizes, which is why the top of this screen never read as a HUD. They are now one
            // panel: the score at display size on the left, the compact indicators stacked on
            // the right, and the pause control inside the same surface.
            val shownScore by animateIntAsState(
                targetValue = state.score,
                animationSpec = tween(GlassMotion.ScoreTickMs * 2),
                label = "cascade-score",
            )
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = GlassSpacing.md,
                            vertical = GlassSpacing.sm,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Trophy3DIcon(modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(GlassSpacing.sm))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SCORE",
                            style = GlassTheme.type.labelSmall,
                            color = palette.onSurfaceVariant,
                            letterSpacing = 1.2.sp,
                        )
                        Text(
                            text = formatScore(shownScore),
                            style = GlassTheme.type.score.copy(
                                brush = Brush.verticalGradient(
                                    listOf(palette.onSurface, palette.accent),
                                ),
                            ),
                            maxLines = 1,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Lv ${state.level} · ${CascadeSpeed.multiplier(state.level)}",
                            style = GlassTheme.type.label,
                            color = palette.onSurface,
                            modifier = Modifier
                                .background(
                                    palette.primaryContainer,
                                    RoundedCornerShape(GlassRadii.full),
                                )
                                .padding(horizontal = GlassSpacing.sm, vertical = 2.dp),
                        )
                        Spacer(Modifier.height(GlassSpacing.xs))
                        Text(
                            text = if (state.combo > 1) "COMBO ×${state.combo}" else "COMBO —",
                            style = GlassTheme.type.labelSmall,
                            color = if (state.combo > 1) palette.warning else palette.onSurfaceVariant,
                            modifier = if (state.combo > 1) {
                                Modifier
                                    .background(
                                        palette.warning.copy(alpha = 0.16f),
                                        RoundedCornerShape(GlassRadii.full),
                                    )
                                    .padding(horizontal = GlassSpacing.sm, vertical = 2.dp)
                            } else {
                                Modifier
                            },
                        )
                    }
                    Spacer(Modifier.width(GlassSpacing.xs))
                    GlassIconButton(
                        icon = Icons.Rounded.Pause,
                        contentDescription = "Pause the falling blocks",
                        onClick = {
                            audio.play(GlassSound.UI)
                            viewModel.pauseCascade()
                        },
                    )
                }
            }

            // --- the next pieces -------------------------------------------------------
            NextPieces(queue = state.upcoming, modifier = Modifier.fillMaxWidth())

            // --- the arena: the board takes every pixel the rest does not -----------
            // No side column and no weight split: the board is given the whole box that is
            // left, and sizes its cells to the largest grid that fits inside it. It sits in
            // the same panel as the HUD and the queue, so the play area is framed rather than
            // floating as a bare grid.
            GlassPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(GlassRadii.xl),
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CascadeBoard(
                    state = state,
                    ghost = ui.cascadeGhost,
                    landingRows = ui.cascadeLandingRows,
                    shatterCells = ui.cascadeShatter,
                    shatterTrigger = ui.cascadeTrigger,
                    shatterQuality = quality,
                    onMove = {
                        audio.play(GlassSound.MOVE, volume = 0.5f)
                        haptics.move()
                        viewModel.cascadeMove(it)
                    },
                    onRotate = {
                        audio.play(GlassSound.MOVE, volume = 0.5f)
                        haptics.move()
                        viewModel.cascadeRotate()
                    },
                    onSoftDrop = { viewModel.cascadeSoftDrop() },
                    shatterBoost = ui.celebrationTier / 4f,
                    modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // The same two quick switches the placement mode has, in the same place above
            // the arcade controls: the player can silence the music or the haptics without
            // leaving the fall, and both write the settings the Settings screen shows.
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

            // --- arcade controls --------------------------------------------------
            // A fixed height, deliberately: a footer that is free to fill the remaining
            // height takes it from the weighted arena above, which leaves the board measured
            // at zero and therefore invisible.
            //
            // Every control shares one weight and one height, so the row is five equal targets
            // rather than five small squares with gaps between them. The two drops are told
            // apart by their glyph and by which one is filled: the hard drop is the commit.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val controls = listOf(
                    CascadeControl(Icons.Rounded.KeyboardArrowLeft, "Move left") {
                        viewModel.cascadeMove(-1)
                    },
                    CascadeControl(Icons.Rounded.Refresh, "Turn the piece clockwise") {
                        viewModel.cascadeRotate(true)
                    },
                    CascadeControl(Icons.Rounded.KeyboardArrowRight, "Move right") {
                        viewModel.cascadeMove(1)
                    },
                    CascadeControl(
                        icon = Icons.Rounded.KeyboardArrowDown,
                        label = "Nudge the piece down",
                        soft = true,
                    ) {
                        viewModel.cascadeSoftDrop()
                    },
                    CascadeControl(
                        icon = Icons.Rounded.ArrowDownward,
                        label = "Drop to the floor",
                        emphasis = true,
                    ) {
                        viewModel.cascadeHardDrop()
                    },
                )
                val ordered = if (leftHanded) controls.reversed() else controls
                for (control in ordered) {
                    ArcadeButton(
                        icon = control.icon,
                        label = control.label,
                        soft = control.soft,
                        emphasis = control.emphasis,
                        onClick = {
                            audio.play(GlassSound.UI, volume = 0.6f)
                            control.onPress()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }

        // The celebration stays above the arena, so a burst never hides the field a player is
        // still steering into.
        CelebrationOverlay(
            trigger = ui.celebrationTrigger,
            tier = ui.celebrationTier,
            label = ui.celebrationLabel,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.34f)
                .align(Alignment.TopCenter)
                .padding(top = 56.dp),
            enabled = !GlassTheme.reducedMotion,
        )

        // --- award toast ---------------------------------------------------------
        AnimatedVisibility(
            visible = ui.cascadeAwardVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 130.dp),
        ) {
            val award = ui.cascadeAward
            if (award != null) {
                Row(
                    modifier = Modifier
                        .background(palette.inverseSurface, RoundedCornerShape(GlassRadii.full))
                        .padding(horizontal = GlassSpacing.lg, vertical = GlassSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = award.headline?.label ?: "Points",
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

        // --- pause sheet ---------------------------------------------------------
        if (ui.cascadePaused || state.status == FallStatus.PAUSED) {
            GlassModal(onDismiss = { viewModel.resumeCascade() }) {
                Text(
                    text = "Paused",
                    style = GlassTheme.type.headlineSmall,
                    color = palette.onSurface,
                )
                Spacer(Modifier.height(GlassSpacing.xs))
                Text(
                    text = "${formatScore(state.score)} points · ${state.linesCleared} lines · " +
                        "level ${state.level}",
                    style = GlassTheme.type.bodySmall,
                    color = palette.onSurfaceVariant,
                )
                Spacer(Modifier.height(GlassSpacing.xl))
                GlassPrimaryButton(
                    label = "Resume the fall",
                    onClick = { viewModel.resumeCascade() },
                )
                Spacer(Modifier.height(GlassSpacing.sm))
                GlassSecondaryButton(
                    label = "Restart",
                    icon = Icons.Rounded.Refresh,
                    onClick = { viewModel.restartCascade() },
                )
                Spacer(Modifier.height(GlassSpacing.sm))
                GlassSecondaryButton(
                    label = "Back to the map",
                    onClick = { viewModel.leaveCascade() },
                )
            }
        }

        // --- won ---------------------------------------------------------------
        if (state.status == FallStatus.WON) {
            GlassModal(onDismiss = { viewModel.openCascade() }, dismissible = false) {
                Text(
                    text = "Descent complete",
                    style = GlassTheme.type.headlineSmall,
                    color = palette.onSurface,
                )
                Spacer(Modifier.height(GlassSpacing.xs))
                Text(
                    text = "The objective is met with the field still standing.",
                    style = GlassTheme.type.bodySmall,
                    color = palette.onSurfaceVariant,
                )
                Spacer(Modifier.height(GlassSpacing.lg))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    StatBlock("Score", formatScore(state.score))
                    StatBlock("Lines", state.linesCleared.toString())
                    StatBlock("Shattered", state.shatteredCells.toString())
                }
                Spacer(Modifier.height(GlassSpacing.sm))
                Text(
                    text = "★".repeat(ui.cascadeStars.coerceIn(0, 3)) +
                        "☆".repeat((3 - ui.cascadeStars).coerceIn(0, 3)),
                    style = GlassTheme.type.title,
                    color = palette.warning,
                )
                Spacer(Modifier.height(GlassSpacing.xl))
                val next = viewModel.nextCascadeLevel()
                if (next != null) {
                    GlassPrimaryButton(
                        label = "Next descent",
                        onClick = { viewModel.startCascadeLevel(next) },
                    )
                    Spacer(Modifier.height(GlassSpacing.sm))
                }
                GlassSecondaryButton(
                    label = "Back to the map",
                    onClick = { viewModel.openCascade() },
                )
            }
        }

        // --- lost ---------------------------------------------------------------
        if (state.status == FallStatus.LOST) {
            GlassModal(onDismiss = { viewModel.openCascade() }, dismissible = false) {
                Text(
                    text = "The fall is over",
                    style = GlassTheme.type.headlineSmall,
                    color = palette.onSurface,
                )
                Spacer(Modifier.height(GlassSpacing.xs))
                Text(
                    text = "The next piece had nowhere to appear. That is a fair ending — " +
                        "the field was full before it arrived.",
                    style = GlassTheme.type.bodySmall,
                    color = palette.onSurfaceVariant,
                )
                Spacer(Modifier.height(GlassSpacing.lg))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    StatBlock("Score", formatScore(state.score))
                    StatBlock("Lines", state.linesCleared.toString())
                    StatBlock("Level", state.level.toString())
                }
                Spacer(Modifier.height(GlassSpacing.xl))
                GlassPrimaryButton(
                    label = "Try again",
                    onClick = { viewModel.restartCascade() },
                )
                Spacer(Modifier.height(GlassSpacing.sm))
                GlassSecondaryButton(
                    label = "Back to the map",
                    onClick = { viewModel.openCascade() },
                )
            }
        }

        // --- toast ---------------------------------------------------------------
        AnimatedVisibility(
            visible = ui.toast != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 120.dp),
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
    }
}

private data class CascadeControl(
    val icon: ImageVector,
    val label: String,
    /** A gentler action, drawn on the secondary surface with a dimmer glyph. */
    val soft: Boolean = false,
    /** The committing action: the one filled control in the row. */
    val emphasis: Boolean = false,
    val onPress: () -> Unit,
)

/**
 * One HUD pod: the design's liquid-glass tile with a label above and a value below.
 *
 * The score pod is centered on purpose — the design's side column is a narrow stack of three
 * tiles, and a left-aligned number in a 100dp tile reads as a list item rather than a dial.
 */
@Composable
private fun HudPod(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    valueColor: Color? = null,
) {
    val palette = GlassTheme.palette
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(GlassRadii.lg),
        color = glassPanelFill(palette),
        border = BorderStroke(1.dp, glassPanelRim(palette)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = GlassSpacing.sm, vertical = GlassSpacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(GlassSpacing.xs),
        ) {
            Text(
                text = label,
                style = GlassTheme.type.labelSmall,
                color = palette.onSurfaceVariant,
            )
            Text(
                text = value,
                style = GlassTheme.type.scoreSmall,
                color = valueColor ?: palette.onSurface,
            )
            if (detail != null) {
                Text(
                    text = detail,
                    style = GlassTheme.type.labelSmall,
                    color = palette.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ScorePod(score: Int, best: Int, modifier: Modifier = Modifier) {
    HudPod(
        label = "Score",
        value = formatScore(score),
        detail = "Best ${formatScore(best)}",
        modifier = modifier,
    )
}

@Composable
private fun LevelPod(level: Int, lines: Int, modifier: Modifier = Modifier) {
    HudPod(
        label = "Level",
        value = if (level < 10) "0$level" else level.toString(),
        detail = "$lines lines",
        valueColor = GlassTheme.palette.primary,
        modifier = modifier,
    )
}

/**
 * One arcade control of the falling footer.
 *
 * A full-height tile that fills its fifth of the row, filled with the panel ramp — or with the
 * primary action's fill for the hard drop, which is the one control that commits a move. The
 * press scale is 0.94 over 80ms: fast enough that repeated taps never feel queued, because this
 * row is held and hammered rather than pressed once.
 */
@Composable
private fun ArcadeButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    soft: Boolean = false,
    emphasis: Boolean = false,
) {
    val palette = GlassTheme.palette
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = tween(GlassMotion.PickupMs),
        label = "arcade-press",
    )
    // Bind the label to a differently named local: the semantics receiver also has a
    // `contentDescription` property, and the parameter would otherwise be shadowed.
    val description = label
    val shape = RoundedCornerShape(GlassRadii.lg)
    val fill = when {
        emphasis -> glassCtaBrush(palette)
        soft -> Brush.verticalGradient(listOf(palette.surfaceContainer, palette.surfaceLow))
        else -> glassPillBrush(palette)
    }
    val ink = when {
        emphasis -> palette.onPrimary
        soft -> palette.onSurfaceVariant
        else -> palette.onSurface
    }

    Box(
        modifier = modifier
            .scale(scale)
            .background(fill, shape)
            .border(
                width = 1.dp,
                color = if (emphasis) {
                    palette.accent.copy(alpha = 0.45f)
                } else {
                    glassPanelRim(palette)
                },
                shape = shape,
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                role = Role.Button
                this.contentDescription = description
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ink,
            modifier = Modifier.size(if (emphasis) 30.dp else 26.dp),
        )
    }
}

/**
 * The next three pieces, as a dedicated strip.
 *
 * It used to be a 56dp box wedged beside the score at 84dp wide, which is why the upcoming
 * pieces were unreadable. It now has its own full-width panel under the HUD: a "next" label,
 * then three slots — the piece about to fall drawn full strength and larger, the two behind it
 * smaller and dimmer. The queue is the engine's own, so the first slot is always the piece that
 * spawns next.
 */
@Composable
private fun NextPieces(queue: List<CascadePiece>, modifier: Modifier = Modifier) {
    val palette = GlassTheme.palette
    val showFacets = GlassTheme.facetSymbols
    val dark = !palette.isLight
    val shown = queue.take(3)

    GlassPanel(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = GlassSpacing.md, vertical = GlassSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "NEXT",
                style = GlassTheme.type.labelSmall,
                color = palette.onSurfaceVariant,
                letterSpacing = 1.6.sp,
            )
            Spacer(Modifier.width(GlassSpacing.sm))
            for (index in 0 until 3) {
                val piece = shown.getOrNull(index)
                Box(
                    modifier = Modifier
                        .weight(if (index == 0) 1.5f else 1f)
                        .height(if (index == 0) 64.dp else 52.dp)
                        .padding(horizontal = GlassSpacing.xs),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        if (piece == null || size.width <= 0f || size.height <= 0f) {
                            return@Canvas
                        }
                        val form = piece.form
                        val layout = DockSizing.layout(
                            shapeWidth = form.width,
                            shapeHeight = form.height,
                            containerWidth = size.width,
                            containerHeight = size.height,
                            preferredCellPx = DockSizing.preferredCell(size.height * 0.46f),
                        )
                        if (layout.isEmpty) return@Canvas
                        for (offset in form.offsets) {
                            val (left, top) = layout.cellTopLeft(offset.dx, offset.dy)
                            drawGlassCell(
                                topLeft = Offset(left, top),
                                size = Size(layout.cellPx, layout.cellPx),
                                radius = layout.cellPx * 0.2f,
                                family = glassFamilyOf(piece.color, dark),
                                alpha = if (index == 0) 1f else 0.62f,
                                facet = GlassSurface.facetFor(piece.color),
                                showFacet = showFacets,
                            )
                        }
                    }
                }
            }
        }
    }
}
