package com.glassblast.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.glassblast.app.game.GameViewModel
import com.glassblast.app.game.UiState
import com.glassblast.app.ui.components.BadgeTone
import com.glassblast.app.ui.components.GlassBadge
import com.glassblast.app.ui.components.GlassIconButton
import com.glassblast.app.ui.components.GlassPrimaryButton
import com.glassblast.app.ui.glass.Map3DIcon
import com.glassblast.app.ui.glass.Star3DIcon
import com.glassblast.app.ui.theme.GlassRadii
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.auroraBackground
import com.glassblast.app.ui.theme.glassPanelFill
import com.glassblast.app.ui.theme.glassPanelRim
import com.glassblast.engine.game.LevelDef
import com.glassblast.engine.game.LevelLibrary

/** Where one level sits on the winding path, as fractions of the map panel. */
internal data class MapNode(val x: Float, val y: Float)

/**
 * The winding path's layout, as arithmetic.
 *
 * Nodes alternate left and right so the connector winds, and the vertical spacing is even so a
 * window of five levels fills the panel. Free of Compose so the same positions both place the
 * nodes and draw the path behind them: one source of truth, no drift between a node and the
 * curve that reaches it.
 */
internal object JourneyMap {

    fun nodes(count: Int): List<MapNode> {
        if (count <= 0) return emptyList()
        return List(count) { index ->
            val t = if (count == 1) 0.5f else index.toFloat() / (count - 1).toFloat()
            val side = when (index % 4) {
                0 -> 0.30f
                1 -> 0.72f
                2 -> 0.34f
                else -> 0.68f
            }
            MapNode(side, 0.12f + 0.76f * t)
        }
    }
}

/**
 * The Adventure map, following the design's connected progression path.
 *
 * A window of levels around the one being played: the next levels above, the current stage in
 * the middle with its name, and the finished levels below with their stars. The window moves
 * as the player advances, so the map never squeezes twelve nodes into a phone screen — and
 * every node it draws is one the player can reach from here.
 */
@Composable
fun JourneyMapScreen(ui: UiState, viewModel: GameViewModel) {
    val palette = GlassTheme.palette
    val highest = ui.stored.highestLevelCompleted
    val stars = ui.stored.levelStars
    val total = LevelLibrary.levels.size

    val activeId = (highest + 1).coerceIn(1, total)
    val active = LevelLibrary.level(activeId) ?: LevelLibrary.first
    val chapter = chapterOf(activeId)
    val window = LevelLibrary.levels
        .filter { it.id in (activeId - 1)..(activeId + 2) }
        .sortedByDescending { it.id }
    val starsEarned = stars.values.sum()
    val activeIndex = window.indexOfFirst { it.id == activeId }
    val chapterLevels = LevelLibrary.levels.filter { chapterOf(it.id).first == chapter.first }
    val chapterDone = chapterLevels.count { it.id <= highest }
    val percent = if (chapterLevels.isEmpty()) 0 else chapterDone * 100 / chapterLevels.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .auroraBackground(palette)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = GlassSpacing.pageMargin, vertical = GlassSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(GlassSpacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIconButton(
                icon = Icons.Rounded.ArrowBack,
                contentDescription = "Back to game modes",
                onClick = { viewModel.openModes() },
            )
            Spacer(Modifier.width(GlassSpacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Chapter ${chapter.first} · ${chapter.second}",
                    style = GlassTheme.type.labelSmall,
                    color = palette.onSurface,
                )
                Text(
                    text = "Adventure Map",
                    style = GlassTheme.type.headlineSmall,
                    color = palette.onSurface,
                )
            }
            GlassBadge(
                text = "$starsEarned/${total * 3}",
                tone = BadgeTone.NUMERIC,
                leading = { Star3DIcon(modifier = Modifier.size(16.dp)) },
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(GlassRadii.lg),
            color = glassPanelFill(palette),
            border = BorderStroke(1.dp, glassPanelRim(palette)),
        ) {
            Row(
                modifier = Modifier.padding(GlassSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(palette.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Map3DIcon(modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(GlassSpacing.sm))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = chapter.second,
                        style = GlassTheme.type.titleSmall,
                        color = palette.onSurface,
                    )
                    Text(
                        text = "Levels ${chapterLevels.firstOrNull()?.id ?: 1}-" +
                            "${chapterLevels.lastOrNull()?.id ?: total} · " +
                            "${chapterLevels.size} levels",
                        style = GlassTheme.type.bodySmall,
                        color = palette.onPrimaryContainer,
                    )
                }
                Text(
                    text = "$percent%",
                    style = GlassTheme.type.label,
                    color = palette.onTertiaryContainer,
                    modifier = Modifier
                        .background(palette.tertiaryContainer, CircleShape)
                        .padding(horizontal = GlassSpacing.sm, vertical = GlassSpacing.xs),
                )
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(GlassRadii.xl),
            color = glassPanelFill(palette),
            border = BorderStroke(1.dp, glassPanelRim(palette)),
            shadowElevation = 12.dp,
        ) {
            BoxWithConstraints(modifier = Modifier.padding(GlassSpacing.lg)) {
                val panelWidth = maxWidth
                val panelHeight = maxHeight
                val positions = JourneyMap.nodes(window.size)

                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (positions.size < 2) return@Canvas
                    val points = positions.map {
                        Offset(size.width * it.x, size.height * it.y)
                    }
                    val stroke = (size.minDimension * 0.020f).coerceAtLeast(2f)
                    val future = Path()
                    val done = Path()
                    points.forEachIndexed { index, point ->
                        if (index == 0) {
                            future.moveTo(point.x, point.y)
                            done.moveTo(point.x, point.y)
                        } else {
                            val previous = points[index - 1]
                            val controlY = (previous.y + point.y) / 2f
                            future.cubicTo(
                                previous.x,
                                controlY,
                                point.x,
                                controlY,
                                point.x,
                                point.y,
                            )
                            if (index >= activeIndex) {
                                done.cubicTo(
                                    previous.x,
                                    controlY,
                                    point.x,
                                    controlY,
                                    point.x,
                                    point.y,
                                )
                            }
                        }
                    }
                    drawPath(
                        path = future,
                        color = palette.primary.copy(alpha = 0.45f),
                        style = Stroke(
                            width = stroke,
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(stroke * 1.8f, stroke * 1.4f),
                            ),
                        ),
                    )
                    drawPath(
                        path = done,
                        color = palette.success.copy(alpha = 0.9f),
                        style = Stroke(width = stroke),
                    )
                }

                for ((index, level) in window.withIndex()) {
                    val node = positions.getOrNull(index) ?: continue
                    MapLevelNode(
                        level = level,
                        stars = stars[level.id] ?: 0,
                        active = level.id == activeId,
                        unlocked = LevelLibrary.isUnlocked(level.id, highest),
                        onPlay = { viewModel.openJourneyIntro(level.id) },
                        x = panelWidth * node.x,
                        y = panelHeight * node.y,
                        modifier = Modifier.align(Alignment.TopStart),
                    )
                }
            }
        }

        GlassPrimaryButton(
            label = "Enter Level $activeId",
            icon = Icons.Rounded.PlayArrow,
            onClick = { viewModel.openJourneyIntro(activeId) },
        )
    }
}

/**
 * One node on the path, and — for the current stage — a card naming it. The card is drawn
 * above the node rather than beside it, so the node stays exactly on the curve the path draws.
 */
@Composable
private fun MapLevelNode(
    level: LevelDef,
    stars: Int,
    active: Boolean,
    unlocked: Boolean,
    onPlay: () -> Unit,
    x: Dp,
    y: Dp,
    modifier: Modifier = Modifier,
) {
    val palette = GlassTheme.palette
    val nodeSize = if (active) 64.dp else 56.dp

    Box(
        modifier = modifier
            .offset(x = x - nodeSize / 2, y = y - nodeSize / 2)
            .size(nodeSize),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.radialGradient(
                        listOf(
                            (if (active) palette.primary else palette.success).copy(
                                alpha = if (active) 0.30f else 0.14f,
                            ),
                            Color.Transparent,
                        ),
                    ),
                    shape = CircleShape,
                ),
            shape = CircleShape,
            color = when {
                active -> palette.primaryContainer
                stars > 0 -> palette.secondaryContainer
                unlocked -> palette.surfaceLowest.copy(alpha = 0.75f)
                else -> glassPanelFill(palette)
            },
            border = BorderStroke(
                if (active) 2.dp else 1.dp,
                when {
                    active -> palette.primary
                    stars > 0 -> palette.success
                    else -> glassPanelRim(palette)
                },
            ),
            shadowElevation = if (active) 12.dp else 3.dp,
            // A locked node stays a real, announced control: it is the clickable Surface
            // that carries the enabled state, rather than the callback being nullable.
            onClick = onPlay,
            enabled = unlocked,
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                // The export draws a padlock on a stage that is still closed; the number stays
                // for every stage the player has reached.
                if (!unlocked) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = palette.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    Text(
                        text = "${level.id}",
                        style = if (active) GlassTheme.type.score else GlassTheme.type.scoreSmall,
                        color = if (active) palette.onPrimaryContainer else palette.onSecondaryContainer,
                    )
                }
            }
        }

        // The export's label under every node: the stage's number, or that it is still
        // locked, and the stars it was cleared with.
        Column(
            modifier = Modifier.offset(y = nodeSize / 2 + 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (unlocked) "Lv. ${level.id}" else "Lv. ${level.id} · Locked",
                style = GlassTheme.type.labelSmall,
                color = palette.onSurface,
            )
            if (stars > 0 && !active) {
                Text(
                    text = "★".repeat(stars),
                    style = GlassTheme.type.labelSmall,
                    color = palette.onTertiaryContainer,
                )
            }
        }

        if (active) {
            Column(
                modifier = Modifier
                    .offset(y = -(nodeSize / 2 + 46.dp))
                    .width(170.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = RoundedCornerShape(GlassRadii.md),
                    color = palette.surfaceLowest.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, glassPanelRim(palette)),
                ) {
                    Column(
                        modifier = Modifier.padding(
                            horizontal = GlassSpacing.md,
                            vertical = GlassSpacing.xs,
                        ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "Current stage",
                            style = GlassTheme.type.labelSmall,
                            color = palette.onPrimaryContainer,
                        )
                        Text(
                            text = level.name,
                            style = GlassTheme.type.titleSmall,
                            color = palette.onSurface,
                        )
                    }
                }
            }
        }
    }
}

/** The chapter a Glass Journey level belongs to, and its name. */
internal fun chapterOf(levelId: Int): Pair<Int, String> = when {
    levelId <= 4 -> 1 to "First Light"
    levelId <= 8 -> 2 to "Tempered Glass"
    levelId <= 11 -> 3 to "Prismatic Rift"
    else -> 4 to "Final Frame"
}
