package com.glassblast.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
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
import com.glassblast.app.ui.components.GlassPrimaryButton
import com.glassblast.app.ui.components.GlassSecondaryButton
import com.glassblast.app.ui.game.DockSizing
import com.glassblast.app.ui.game.ScoreHud
import com.glassblast.app.ui.glass.CelebrationOverlay
import com.glassblast.app.ui.glass.GlassSurface
import com.glassblast.app.ui.glass.ShatterQuality
import com.glassblast.app.ui.glass.drawGlassCell
import com.glassblast.app.ui.theme.GlassRadii
import com.glassblast.app.ui.theme.GlassMotion
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.auroraBackground
import com.glassblast.app.ui.theme.glassFamilyOf
import com.glassblast.app.ui.theme.glassPanelFill
import com.glassblast.app.ui.theme.glassPanelRim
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
            haptics.shatter(step.clearedRows.size)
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
            // --- the Classic Blast scoreboard, with the queue and pause beside it -----
            // The preview sits in the scoreboard's own row rather than in a row of its own:
            // a separate row costs about sixty dp of height, and every dp the top gives up
            // is a dp the board cannot use for its twelve rows.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
                verticalAlignment = Alignment.Top,
            ) {
                ScoreHud(
                    score = state.score,
                    best = ui.stored.cascadeBest,
                    // This mode counts a combo, not a run of consecutive clears, and the
                    // level is what its own header states — both are real values here.
                    streak = state.combo,
                    streakLabel = "Combo",
                    // No score milestone exists in this mode, so the bar is left out rather
                    // than drawn as a progress the player can never fill.
                    milestone = 0,
                    trailingLabel = "Level",
                    trailingValue = state.level.toString(),
                    // The side rail is only 84dp wide, so the read-out is the compact one.
                    compact = true,
                    modifier = Modifier.weight(1f),
                )
                Column(
                    modifier = Modifier.width(84.dp),
                    verticalArrangement = Arrangement.spacedBy(GlassSpacing.xs),
                    horizontalAlignment = Alignment.End,
                ) {
                    NextPieces(queue = state.upcoming, modifier = Modifier.fillMaxWidth())
                    GlassBadge(
                        text = CascadeSpeed.multiplier(state.level),
                        tone = BadgeTone.NUMERIC,
                    )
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

            // --- the arena: the board takes every pixel the rest does not -----------
            // No side column and no weight split: the board is given the whole box that is
            // left, and sizes its cells to the largest grid that fits inside it.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                CascadeBoard(
                    state = state,
                    ghost = ui.cascadeGhost,
                    landingRows = ui.cascadeLandingRows,
                    shatterCells = ui.cascadeShatter,
                    shatterTrigger = ui.cascadeTrigger,
                    shatterQuality = quality,
                    onMove = {
                        audio.play(GlassSound.MOVE, volume = 0.5f)
                        viewModel.cascadeMove(it)
                    },
                    onRotate = {
                        audio.play(GlassSound.MOVE, volume = 0.5f)
                        viewModel.cascadeRotate()
                    },
                    onSoftDrop = { viewModel.cascadeSoftDrop() },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // --- arcade controls --------------------------------------------------
            // A fixed height, deliberately: a footer that is free to fill the remaining
            // height takes it from the weighted arena above, which leaves the board measured
            // at zero and therefore invisible.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Five compact controls, including both a soft and a hard drop.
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
                    CascadeControl(Icons.Rounded.KeyboardArrowDown, "Nudge the piece down") {
                        viewModel.cascadeSoftDrop()
                    },
                    CascadeControl(Icons.Rounded.ArrowDownward, "Drop to the floor") {
                        viewModel.cascadeHardDrop()
                    },
                )
                val ordered = if (leftHanded) controls.reversed() else controls
                for (control in ordered) {
                    ArcadeButton(
                        icon = control.icon,
                        label = control.label,
                        primary = control.label == "Hard drop",
                        onClick = {
                            audio.play(GlassSound.UI, volume = 0.6f)
                            control.onPress()
                        },
                        // Compact, never stretched: four controls must not become the
                        // content of the screen.
                        modifier = Modifier.size(48.dp),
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
 * One arcade button of the falling footer: a 56dp liquid-glass tile, filled primary for the
 * hard drop.
 *
 * Written here rather than reusing the 48dp icon button because the design's footer tiles
 * stretch across the row: a fixed 48dp square in each quarter leaves gaps that read as a
 * broken row rather than as four controls.
 */
@Composable
private fun ArcadeButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
) {
    val palette = GlassTheme.palette
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = tween(GlassMotion.StateChangeMs),
        label = "arcade-press",
    )
    // Bind the label to a differently named local: the semantics receiver also has a
    // `contentDescription` property, and the parameter would otherwise be shadowed.
    val description = label

    Surface(
        modifier = modifier
            .scale(scale)
            .semantics {
                role = Role.Button
                this.contentDescription = description
            },
        shape = RoundedCornerShape(GlassRadii.lg),
        color = if (primary) palette.primary else glassPanelFill(palette),
        border = if (primary) null else BorderStroke(1.dp, glassPanelRim(palette)),
        shadowElevation = if (primary) 8.dp else 2.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (primary) palette.onPrimary else palette.onSurface,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

/**
 * The next three pieces.
 *
 * Each glyph is laid out by the same [DockSizing] the placement dock uses, in one slot of its
 * own, so a wide piece and a tall piece are both drawn inside their third of the strip and no
 * piece can overflow it.
 */
@Composable
private fun NextPieces(queue: List<CascadePiece>, modifier: Modifier = Modifier) {
    val palette = GlassTheme.palette
    val showFacets = GlassTheme.facetSymbols
    val dark = !palette.isLight
    val shown = queue.take(3)

    BoxWithConstraints(
        modifier = modifier
            .height(56.dp)
            .background(glassPanelFill(palette), RoundedCornerShape(GlassRadii.lg))
            .border(1.dp, glassPanelRim(palette), RoundedCornerShape(GlassRadii.lg)),
    ) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (shown.isEmpty() || width <= 0f || height <= 0f) return@Canvas
            val gap = width * 0.03f
            val slotWidth = (width - gap * 2f) / 3f
            shown.forEachIndexed { index, piece ->
                val form = piece.form
                val layout = DockSizing.layout(
                    shapeWidth = form.width,
                    shapeHeight = form.height,
                    containerWidth = slotWidth,
                    containerHeight = height,
                    preferredCellPx = DockSizing.preferredCell(height * 0.42f),
                )
                if (layout.isEmpty) return@forEachIndexed
                val slotLeft = index * (slotWidth + gap)
                for (offset in form.offsets) {
                    val (left, top) = layout.cellTopLeft(offset.dx, offset.dy)
                    drawGlassCell(
                        topLeft = Offset(slotLeft + left, top),
                        size = Size(layout.cellPx, layout.cellPx),
                        radius = layout.cellPx * 0.2f,
                        family = glassFamilyOf(piece.color, dark),
                        facet = GlassSurface.facetFor(piece.color),
                        showFacet = showFacets,
                    )
                }
            }
        }
    }
}
