package com.glassblast.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassblast.app.game.GameViewModel
import com.glassblast.app.game.UiState
import com.glassblast.app.ui.components.GlassModal
import com.glassblast.app.ui.components.GlassPrimaryButton
import com.glassblast.app.ui.components.GlassSecondaryButton
import com.glassblast.app.ui.glass.drawGlassCell
import com.glassblast.app.ui.theme.GlassRadii
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.auroraBackground
import com.glassblast.app.ui.theme.glassFamilyOf
import com.glassblast.app.ui.theme.glassPanelFill
import com.glassblast.app.ui.theme.glassPanelRim
import com.glassblast.engine.game.LevelLibrary
import com.glassblast.engine.glass.GlassColor

/**
 * The home screen, following the latest export: two crystal pills across the top stating the
 * best score and the level reached, the crowned glass wordmark under its orbital ring, the
 * primary Play action, the 2×2 crystal mode grid, and the three-tab dock beneath it.
 *
 * The export also draws a photographic cluster of jewels between the wordmark and the Play
 * button. That is a bitmap of a prop, not a piece of the game, so the screen keeps the
 * wordmark's own glass — the ring, the crown and the four mode tiles — instead, and nothing
 * on the screen is a picture the app cannot draw itself. One control the export does not
 * draw is kept below the grid: the full mode list, where each mode's progress is one tap
 * away without opening the mode itself.
 */
@Composable
fun HomeScreen(ui: UiState, viewModel: GameViewModel) {
    val palette = GlassTheme.palette
    val stored = ui.stored
    val levelsDone = stored.highestLevelCompleted

    var showStats by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .auroraBackground(palette)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = GlassSpacing.pageMargin, vertical = GlassSpacing.md),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // --- the two crystal pills ------------------------------------------
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HeaderPill(
                    icon = Icons.Rounded.EmojiEvents,
                    label = "Best Score",
                    value = formatScore(stored.bestScore),
                )
                HeaderPill(
                    icon = Icons.Rounded.Star,
                    label = "Level",
                    value = "Lv. $levelsDone",
                    alignEnd = true,
                )
            }

            // --- crowned wordmark ------------------------------------------------
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                GlassEmblem()
                Spacer(Modifier.height(GlassSpacing.xs))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
                ) {
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(1.dp)
                            .background(palette.onSurface.copy(alpha = 0.6f)),
                    )
                    Text(
                        text = "Shape. Clear. Shatter.",
                        style = GlassTheme.type.bodySmall,
                        color = palette.onSurface,
                    )
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(1.dp)
                            .background(palette.onSurface.copy(alpha = 0.6f)),
                    )
                }
            }

            // --- Play, the mode grid and the mode list ---------------------------
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
            ) {
                if (ui.resumeAvailable) {
                    GlassSecondaryButton(
                        label = "Resume game",
                        onClick = { viewModel.resumeSaved() },
                    )
                }

                GlassPrimaryButton(
                    label = "Play Classic",
                    icon = Icons.Rounded.PlayArrow,
                    onClick = { viewModel.startClassic() },
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
                ) {
                    HomeModeTile(
                        line1 = "Glass",
                        line2 = "Journey",
                        icon = Icons.Rounded.Flag,
                        onClick = { viewModel.openJourney() },
                        modifier = Modifier.weight(1f),
                    )
                    HomeModeTile(
                        line1 = "Daily",
                        line2 = "Challenge",
                        icon = Icons.Rounded.CalendarMonth,
                        onClick = { viewModel.openDaily() },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
                ) {
                    HomeModeTile(
                        line1 = "Falling",
                        line2 = "Blocks",
                        cluster = true,
                        onClick = { viewModel.openCascade() },
                        modifier = Modifier.weight(1f),
                    )
                    HomeModeTile(
                        line1 = "Zen",
                        line2 = "Glass",
                        icon = Icons.Rounded.Spa,
                        onClick = { viewModel.startZen() },
                        modifier = Modifier.weight(1f),
                    )
                }

                GlassSecondaryButton(
                    label = "All game modes (5)",
                    onClick = { viewModel.openModes() },
                )

                HomeDock(
                    onHome = { },
                    onAchievements = { showStats = true },
                    onSettings = { viewModel.openSettings() },
                )
            }
        }

        if (showStats) {
            GlassModal(onDismiss = { showStats = false }) {
                Text(
                    text = "Achievements and statistics",
                    style = GlassTheme.type.title,
                    color = palette.onSurface,
                )
                Spacer(Modifier.height(GlassSpacing.md))
                StatLine("Personal best", formatScore(stored.bestScore))
                StatLine("Runs played", stored.gamesPlayed.toString())
                StatLine("Lines cleared", stored.totalLines.toString())
                StatLine("Glass shattered", stored.totalShattered.toString())
                StatLine(
                    "Journey",
                    "${stored.highestLevelCompleted} of ${LevelLibrary.levels.size} levels",
                )
                StatLine("Stars", stored.levelStars.values.sum().toString())
                StatLine("Falling Blocks", "${stored.cascadeHighestLevel} of 12 levels")
                StatLine("Daily streak", "${stored.dailyStreak} days")
                Spacer(Modifier.height(GlassSpacing.lg))
                GlassPrimaryButton(label = "Close", onClick = { showStats = false })
            }
        }
    }
}

/** One of the export's two header pills: a jewel icon, a label and a score. */
@Composable
private fun HeaderPill(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    alignEnd: Boolean = false,
) {
    val palette = GlassTheme.palette
    Row(
        modifier = modifier
            .background(glassPanelFill(palette), CircleShape)
            .border(1.dp, glassPanelRim(palette), CircleShape)
            .padding(horizontal = GlassSpacing.md, vertical = GlassSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.tertiary,
            modifier = Modifier.size(22.dp),
        )
        Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
            Text(
                text = label,
                style = GlassTheme.type.labelSmall,
                color = palette.onSurface,
            )
            Text(
                text = value,
                style = GlassTheme.type.scoreSmall,
                color = palette.onSurface,
            )
        }
    }
}

/** One crystal tile of the export's 2×2 mode grid. */
@Composable
private fun HomeModeTile(
    line1: String,
    line2: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    cluster: Boolean = false,
) {
    val palette = GlassTheme.palette
    Surface(
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(GlassRadii.lg),
        color = glassPanelFill(palette),
        border = BorderStroke(1.dp, glassPanelRim(palette)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = GlassSpacing.sm, vertical = GlassSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(
                        palette.background.copy(alpha = 0.35f),
                        RoundedCornerShape(GlassRadii.md),
                    )
                    .border(
                        1.dp,
                        palette.onSurface.copy(alpha = 0.5f),
                        RoundedCornerShape(GlassRadii.md),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (cluster) {
                    MiniCluster()
                } else if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = palette.tertiary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(Modifier.width(GlassSpacing.xs))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = line1,
                    style = GlassTheme.type.labelSmall,
                    color = palette.onSurface,
                )
                Text(
                    text = line2,
                    style = GlassTheme.type.labelSmall,
                    color = palette.onSurface,
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = palette.onSurface,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** The falling mode's three-block cluster, drawn from the same glass as the board. */
@Composable
private fun MiniCluster() {
    val palette = GlassTheme.palette
    // Read during composition; a @Composable getter cannot be read inside the draw lambda.
    val showFacets = GlassTheme.facetSymbols
    Canvas(modifier = Modifier.size(20.dp)) {
        val gap = 1.5.dp.toPx()
        val cell = (size.width - gap) / 2f
        val scheme = listOf(GlassColor.SAPPHIRE, GlassColor.SAPPHIRE, GlassColor.AMBER)
        scheme.forEachIndexed { index, color ->
            drawGlassCell(
                topLeft = Offset((index % 2) * (cell + gap), (index / 2) * (cell + gap)),
                size = Size(cell, cell),
                radius = cell * 0.18f,
                family = glassFamilyOf(color, !palette.isLight),
                showFacet = showFacets,
            )
        }
    }
}

/** The export's bottom dock: three tabs separated by hairlines, in one glass capsule. */
@Composable
private fun HomeDock(
    onHome: () -> Unit,
    onAchievements: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = GlassTheme.palette
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CircleShape,
        color = glassPanelFill(palette),
        border = BorderStroke(1.dp, glassPanelRim(palette)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = GlassSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DockTab("Home", Icons.Rounded.Home, onHome, Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(palette.onSurface.copy(alpha = 0.3f)),
            )
            DockTab("Achievements", Icons.Rounded.EmojiEvents, onAchievements, Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(palette.onSurface.copy(alpha = 0.3f)),
            )
            DockTab("Settings", Icons.Rounded.Settings, onSettings, Modifier.weight(1f))
        }
    }
}

@Composable
private fun DockTab(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = GlassTheme.palette
    Column(
        modifier = modifier
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = GlassSpacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.onSurface,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            style = GlassTheme.type.labelSmall,
            color = palette.onSurface,
        )
    }
}

/** One labelled statistic row, for the home screen's achievements sheet. */
@Composable
private fun StatLine(label: String, value: String) {
    val palette = GlassTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = GlassTheme.type.labelSmall, color = palette.onSurfaceVariant)
        Text(text = value, style = GlassTheme.type.scoreSmall, color = palette.onSurface)
    }
}

/**
 * The wordmark the export draws as one SVG: an orbital ring, a crystal crown above it and the
 * two-tone name across it.
 *
 * Drawn rather than shipped as a bitmap, so the ring and the crown are the same glass as the
 * board and scale with the type instead of blurring. "GLASS" stays in the surface ink and
 * "BLAST" takes the hydrogen amber, which is the export's own split.
 */
@Composable
fun GlassEmblem(modifier: Modifier = Modifier) {
    val palette = GlassTheme.palette
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(178.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f

            // A soft radial light field gives the jewel cluster a lit environment rather
            // than the old flat crown-and-orbit logo.
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFC084FC).copy(alpha = 0.34f),
                        Color(0xFF7C3AED).copy(alpha = 0.14f),
                        Color.Transparent,
                    ),
                    center = Offset(cx, h * 0.36f),
                    radius = h * 0.58f,
                ),
                radius = h * 0.58f,
                center = Offset(cx, h * 0.36f),
            )

            fun polygon(points: List<Offset>) = Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
                close()
            }

            fun crystal(
                centerX: Float,
                centerY: Float,
                radiusX: Float,
                radiusY: Float,
                bright: Color,
                middle: Color,
                deep: Color,
                scale: Float = 1f,
            ) {
                val top = Offset(centerX, centerY - radiusY)
                val upperRight = Offset(centerX + radiusX * 0.72f, centerY - radiusY * 0.48f)
                val right = Offset(centerX + radiusX, centerY + radiusY * 0.12f)
                val lowerRight = Offset(centerX + radiusX * 0.55f, centerY + radiusY * 0.76f)
                val bottom = Offset(centerX, centerY + radiusY)
                val lowerLeft = Offset(centerX - radiusX * 0.55f, centerY + radiusY * 0.76f)
                val left = Offset(centerX - radiusX, centerY + radiusY * 0.12f)
                val upperLeft = Offset(centerX - radiusX * 0.72f, centerY - radiusY * 0.48f)
                val outline = polygon(listOf(top, upperRight, right, lowerRight, bottom, lowerLeft, left, upperLeft))

                // Deep cast shadow and the main cut-stone body.
                drawPath(
                    path = outline,
                    color = deep.copy(alpha = 0.58f),
                    style = Stroke(width = 5.dp.toPx()),
                )
                drawPath(
                    path = outline,
                    brush = Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.94f), bright, middle, deep),
                        start = Offset(centerX - radiusX, centerY - radiusY),
                        end = Offset(centerX + radiusX, centerY + radiusY),
                    ),
                )

                // Large triangular facets make the stone read as a cut crystal.
                drawPath(
                    path = polygon(listOf(top, upperLeft, Offset(centerX, centerY + radiusY * 0.12f))),
                    brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.82f), bright.copy(alpha = 0.72f))),
                )
                drawPath(
                    path = polygon(listOf(top, Offset(centerX, centerY + radiusY * 0.12f), upperRight)),
                    brush = Brush.linearGradient(listOf(bright.copy(alpha = 0.72f), Color.White.copy(alpha = 0.28f))),
                )
                drawPath(
                    path = polygon(listOf(upperLeft, left, bottom, Offset(centerX, centerY + radiusY * 0.12f))),
                    brush = Brush.linearGradient(listOf(middle.copy(alpha = 0.58f), deep.copy(alpha = 0.94f))),
                )
                drawPath(
                    path = polygon(listOf(upperRight, Offset(centerX, centerY + radiusY * 0.12f), bottom, right)),
                    brush = Brush.linearGradient(listOf(bright.copy(alpha = 0.52f), deep.copy(alpha = 0.92f))),
                )
                drawPath(
                    path = polygon(listOf(Offset(centerX, centerY + radiusY * 0.12f), lowerLeft, bottom, lowerRight)),
                    brush = Brush.linearGradient(listOf(middle.copy(alpha = 0.62f), deep)),
                )
                drawPath(
                    path = outline,
                    color = Color.White.copy(alpha = 0.78f),
                    style = Stroke(width = (1.25f * scale).dp.toPx()),
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.72f),
                    start = top,
                    end = Offset(centerX, centerY + radiusY * 0.12f),
                    strokeWidth = 1.dp.toPx(),
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.42f),
                    start = Offset(centerX, centerY + radiusY * 0.12f),
                    end = bottom,
                    strokeWidth = 1.dp.toPx(),
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.48f),
                    start = upperLeft,
                    end = upperRight,
                    strokeWidth = 1.dp.toPx(),
                )
            }

            // Three interlocking jewels create a fuller, more recognisable game emblem.
            crystal(cx, h * 0.31f, w * 0.105f, h * 0.29f, Color(0xFFD8B4FE), Color(0xFF8B5CF6), Color(0xFF3B0764), 1.2f)
            crystal(w * 0.355f, h * 0.43f, w * 0.072f, h * 0.19f, Color(0xFFBAE6FD), Color(0xFF3B82F6), Color(0xFF1E3A8A))
            crystal(w * 0.645f, h * 0.43f, w * 0.072f, h * 0.19f, Color(0xFFFDE68A), Color(0xFFF59E0B), Color(0xFF92400E))

            // Small specular stars and glints around the stones.
            val glints = listOf(
                Offset(w * 0.22f, h * 0.20f),
                Offset(w * 0.77f, h * 0.23f),
                Offset(w * 0.25f, h * 0.60f),
                Offset(w * 0.75f, h * 0.58f),
            )
            glints.forEachIndexed { index, point ->
                val radius = if (index % 2 == 0) 2.4.dp.toPx() else 1.6.dp.toPx()
                drawCircle(Color.White.copy(alpha = 0.88f), radius, point)
                drawLine(Color.White.copy(alpha = 0.72f), Offset(point.x - radius * 2.2f, point.y), Offset(point.x + radius * 2.2f, point.y), 1.dp.toPx())
                drawLine(Color.White.copy(alpha = 0.72f), Offset(point.x, point.y - radius * 2.2f), Offset(point.x, point.y + radius * 2.2f), 1.dp.toPx())
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 108.dp),
        ) {
            Text(
                text = "GLASS",
                style = GlassTheme.type.display.copy(letterSpacing = 2.4.sp),
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "BLAST",
                style = GlassTheme.type.display.copy(letterSpacing = 2.4.sp),
                color = palette.tertiary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Groups a score into thousands, e.g. 98750 → "98,750". */
internal fun formatScore(value: Int): String {
    val digits = value.toString()
    if (digits.length <= 3) return digits
    val builder = StringBuilder()
    digits.reversed().forEachIndexed { index, char ->
        if (index > 0 && index % 3 == 0) builder.append(',')
        builder.append(char)
    }
    return builder.reverse().toString()
}

/** The one-line statement of a level's objective, from the level's own data. */
internal fun levelObjectiveLine(levelId: Int): String {
    val level = LevelLibrary.level(levelId) ?: return ""
    return level.objective.title()
}
