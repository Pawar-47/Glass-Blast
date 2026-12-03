package com.glassblast.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.glassblast.app.game.GameViewModel
import com.glassblast.app.game.UiState
import com.glassblast.app.ui.components.BadgeTone
import com.glassblast.app.ui.components.GlassBadge
import com.glassblast.app.ui.components.GlassCard
import com.glassblast.app.ui.components.GlassIconButton
import com.glassblast.app.ui.components.GlassModal
import com.glassblast.app.ui.components.GlassPrimaryButton
import com.glassblast.app.ui.components.GlassSecondaryButton
import com.glassblast.app.ui.components.StatusDot
import com.glassblast.app.ui.glass.drawGlassCell
import com.glassblast.app.ui.theme.GlassRadii
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.auroraBackground
import com.glassblast.app.ui.theme.glassFamilyOf
import com.glassblast.engine.game.DailyChallenge
import com.glassblast.engine.game.LevelLibrary
import com.glassblast.engine.glass.GlassColor

/**
 * The home screen, following the approved Stitch layout: a status pill and settings button,
 * the optical glass emblem, the wordmark, a two-column stats card, the two primary actions,
 * and the daily-challenge card.
 */
@Composable
fun HomeScreen(ui: UiState, viewModel: GameViewModel) {
    val palette = GlassTheme.palette
    val stored = ui.stored
    val levelsDone = stored.highestLevelCompleted
    val stars = stored.levelStars.values.sum()

    var showStats by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .auroraBackground(palette)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = GlassSpacing.pageMargin, vertical = GlassSpacing.xl),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .background(palette.surfaceLow, CircleShape)
                    .border(1.dp, palette.outlineVariant, CircleShape)
                    .padding(horizontal = GlassSpacing.md, vertical = GlassSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusDot(color = palette.success, contentDescription = null)
                Spacer(Modifier.width(GlassSpacing.sm))
                Text(
                    text = "Offline ready",
                    style = GlassTheme.type.labelSmall,
                    color = palette.onSurfaceVariant,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(
                    icon = Icons.Rounded.Star,
                    contentDescription = "Achievements and statistics",
                    onClick = { showStats = true },
                )
                Spacer(Modifier.width(GlassSpacing.sm))
                GlassIconButton(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "Open settings",
                    onClick = { viewModel.openSettings() },
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            GlassEmblem()

            Spacer(Modifier.height(GlassSpacing.xl))

            Text(
                text = "GLASS BLAST",
                style = GlassTheme.type.display,
                color = palette.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(GlassSpacing.xs))
            Text(
                text = "Shape. Clear. Shatter.",
                style = GlassTheme.type.bodySmall,
                color = palette.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(GlassSpacing.lg),
        ) {
            GlassCard {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Personal best",
                            style = GlassTheme.type.labelSmall,
                            color = palette.onSurfaceVariant,
                        )
                        Text(
                            text = formatScore(stored.bestScore),
                            style = GlassTheme.type.score,
                            color = palette.onSurface,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(44.dp)
                            .background(palette.outlineVariant),
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = GlassSpacing.md),
                    ) {
                        Text(
                            text = "Glass Journey",
                            style = GlassTheme.type.labelSmall,
                            color = palette.onSurfaceVariant,
                        )
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "Lv. $levelsDone",
                                style = GlassTheme.type.scoreSmall,
                                color = palette.primary,
                            )
                            Spacer(Modifier.width(GlassSpacing.xs))
                            Text(
                                text = "· $stars ★",
                                style = GlassTheme.type.labelSmall,
                                color = palette.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (ui.resumeAvailable) {
                GlassSecondaryButton(
                    label = "Resume game",
                    onClick = { viewModel.resumeSaved() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            GlassPrimaryButton(
                label = "Play Classic",
                icon = Icons.Rounded.PlayArrow,
                onClick = { viewModel.startClassic() },
            )
            GlassSecondaryButton(
                label = "All Game Modes (5)",
                onClick = { viewModel.openModes() },
            )
        }

        // The edition puts the modes on the home screen itself, as a 2×2 grid of crystal
        // tiles, and keeps navigation in a three-tab dock beneath them.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
        ) {
            ModeTile(
                title = "Glass",
                subtitle = "Journey",
                onClick = { viewModel.openJourney() },
                modifier = Modifier.weight(1f),
            )
            ModeTile(
                title = "Daily",
                subtitle = "Challenge",
                onClick = { viewModel.openDaily() },
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
        ) {
            ModeTile(
                title = "Falling",
                subtitle = "Blocks",
                onClick = { viewModel.openCascade() },
                modifier = Modifier.weight(1f),
            )
            ModeTile(
                title = "Zen",
                subtitle = "Glass",
                onClick = { viewModel.startZen() },
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
        ) {
            GlassSecondaryButton(
                label = "Home",
                onClick = { },
                modifier = Modifier.weight(1f),
            )
            GlassSecondaryButton(
                label = "Achievements",
                onClick = { showStats = true },
                modifier = Modifier.weight(1f),
            )
            GlassSecondaryButton(
                label = "Settings",
                onClick = { viewModel.openSettings() },
                modifier = Modifier.weight(1f),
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

/** One crystal mode tile of the home screen's grid. */
@Composable
private fun ModeTile(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = GlassTheme.palette
    GlassCard(onClick = onClick, modifier = modifier) {
        Text(
            text = title,
            style = GlassTheme.type.labelSmall,
            color = palette.onSurfaceVariant,
        )
        Text(
            text = subtitle,
            style = GlassTheme.type.titleSmall,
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

/** The 2×2 optical glass emblem from the design. Drawn, not a bitmap. */
@Composable
fun GlassEmblem(modifier: Modifier = Modifier) {
    val palette = GlassTheme.palette
    // Read during composition: GlassTheme.facetSymbols is a @Composable getter and cannot be
    // called from inside a Canvas draw lambda.
    val showFacets = GlassTheme.facetSymbols
    val colors = listOf(GlassColor.CYAN, GlassColor.SAPPHIRE, GlassColor.EMERALD, GlassColor.AMBER)
    Box(
        modifier = modifier
            .background(palette.surfaceLow, RoundedCornerShape(GlassRadii.xl))
            .border(1.dp, palette.outlineVariant, RoundedCornerShape(GlassRadii.xl))
            .padding(GlassSpacing.md),
    ) {
        Canvas(modifier = Modifier.size(104.dp)) {
            val gap = 6.dp.toPx()
            val cell = (size.width - gap) / 2f
            colors.forEachIndexed { index, color ->
                val x = (index % 2) * (cell + gap)
                val y = (index / 2) * (cell + gap)
                drawGlassCell(
                    topLeft = Offset(x, y),
                    size = Size(cell, cell),
                    radius = cell * 0.18f,
                    family = glassFamilyOf(color, !palette.isLight),
                    facet = com.glassblast.app.ui.glass.GlassSurface.facetFor(color),
                    showFacet = showFacets,
                )
            }
        }
    }
}

@Composable
private fun GlassMiniCluster() {
    val palette = GlassTheme.palette
    Canvas(modifier = Modifier.size(44.dp)) {
        val gap = 3.dp.toPx()
        val cell = (size.width - gap) / 2f
        listOf(GlassColor.AMBER, GlassColor.RUBY, GlassColor.AMETHYST, GlassColor.EMERALD)
            .forEachIndexed { index, color ->
                drawGlassCell(
                    topLeft = Offset((index % 2) * (cell + gap), (index / 2) * (cell + gap)),
                    size = Size(cell, cell),
                    radius = cell * 0.22f,
                    family = glassFamilyOf(color, !palette.isLight),
                )
            }
    }
}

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

internal fun levelObjectiveLine(levelId: Int): String {
    val level = LevelLibrary.level(levelId) ?: return ""
    return level.objective.title()
}
