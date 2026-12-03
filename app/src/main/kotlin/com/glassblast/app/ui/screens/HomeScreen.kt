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
            .height(150.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // The glowing orbital ring, lit from its left and brightest at its right.
            drawOval(
                brush = Brush.horizontalGradient(
                    listOf(
                        Color(0xFFE879F9).copy(alpha = 0.25f),
                        Color(0xFFF0ABFC).copy(alpha = 0.9f),
                        Color(0xFFC084FC).copy(alpha = 0.95f),
                        Color.White.copy(alpha = 0.85f),
                    ),
                ),
                topLeft = Offset(w * 0.03f, h * 0.44f),
                size = Size(w * 0.94f, h * 0.36f),
                style = Stroke(width = 3.dp.toPx()),
            )

            // The crystal crown, filled with the specular gradient of a cut stone.
            val crown = Path().apply {
                moveTo(w * 0.36f, h * 0.21f)
                lineTo(w * 0.32f, h * 0.03f)
                lineTo(w * 0.44f, h * 0.12f)
                lineTo(w * 0.50f, h * 0.01f)
                lineTo(w * 0.56f, h * 0.12f)
                lineTo(w * 0.68f, h * 0.03f)
                lineTo(w * 0.64f, h * 0.21f)
                close()
            }
            drawPath(
                path = crown,
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White, Color(0xFFDDD6FE), Color(0xFFA855F7)),
                    startY = 0f,
                    endY = h * 0.22f,
                ),
            )
            drawPath(
                path = crown,
                color = Color.White.copy(alpha = 0.9f),
                style = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Round),
            )

            // The jewel set in the crown, and the lens flare where the ring is brightest.
            drawCircle(
                color = Color(0xFF38BDF8),
                radius = 4.dp.toPx(),
                center = Offset(w * 0.50f, h * 0.155f),
            )
            drawCircle(
                color = Color.White,
                radius = 4.dp.toPx(),
                center = Offset(w * 0.50f, h * 0.155f),
                style = Stroke(width = 1.5.dp.toPx()),
            )
            val flare = Path().apply {
                moveTo(w * 0.93f, h * 0.26f)
                lineTo(w * 0.94f, h * 0.31f)
                lineTo(w * 0.98f, h * 0.33f)
                lineTo(w * 0.94f, h * 0.35f)
                lineTo(w * 0.93f, h * 0.40f)
                lineTo(w * 0.92f, h * 0.35f)
                lineTo(w * 0.88f, h * 0.33f)
                lineTo(w * 0.92f, h * 0.31f)
                close()
            }
            drawPath(path = flare, color = Color.White)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 30.dp),
        ) {
            Text(
                text = "GLASS",
                style = GlassTheme.type.display.copy(letterSpacing = 2.sp),
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "BLAST",
                style = GlassTheme.type.display.copy(letterSpacing = 2.sp),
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
