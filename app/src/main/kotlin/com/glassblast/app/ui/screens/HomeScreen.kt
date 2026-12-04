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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.glassblast.app.game.GameViewModel
import com.glassblast.app.game.UiState
import com.glassblast.app.ui.components.GlassModal
import com.glassblast.app.ui.components.GlassPrimaryButton
import com.glassblast.app.ui.components.GlassSecondaryButton
import com.glassblast.app.ui.glass.DailyCalendar3DIcon
import com.glassblast.app.ui.glass.FallingBlocksMiniIcon
import com.glassblast.app.ui.glass.FloatingJewelCluster3D
import com.glassblast.app.ui.glass.GlassEmblem3D
import com.glassblast.app.ui.glass.JourneyPath3DIcon
import com.glassblast.app.ui.glass.LotusZen3DIcon
import com.glassblast.app.ui.glass.PlayTriangle3DIcon
import com.glassblast.app.ui.glass.Star3DIcon
import com.glassblast.app.ui.glass.Trophy3DIcon
import com.glassblast.app.ui.theme.GlassRadii
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.auroraBackground
import com.glassblast.app.ui.theme.glassPanelBrush
import com.glassblast.app.ui.theme.glassPanelFill
import com.glassblast.app.ui.theme.glassPanelRim
import com.glassblast.app.ui.theme.glassWellFill
import com.glassblast.engine.game.LevelLibrary

/**
 * The home screen, following the upgraded export: two crystal pills stating the best score and
 * the level reached, the crowned wordmark over its orbital ring, the jewel cluster on its glowing
 * pedestal, Play Classic, the 2×2 crystal mode grid and the three-tab dock.
 *
 * The wordmark and the cluster are the design's own renders, drawn with the export's blend —
 * the wordmark with `Screen`, which turns its black backdrop into nothing, and the cluster with
 * a radial `DstIn` mask, so neither arrives as a rectangle on the violet canvas. Every glyph
 * beside them is the export's own jewel drawing: gold trophy, faceted star, crystal path with a
 * pennant, gold calendar, lotus and glass play triangle. The screen scrolls rather than
 * compressing, so the full composition fits a 640dp phone as well as an 884dp reference.
 *
 * One control the export does not draw is kept below the grid: the full mode list, where each
 * mode's progress is one tap away without opening the mode itself.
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
                .padding(horizontal = GlassSpacing.pageMargin)
                .padding(top = GlassSpacing.md, bottom = GlassSpacing.sm),
        ) {
            // Everything above the dock scrolls inside the space that is left, so the dock sits
            // at the bottom of the screen instead of floating over empty space.
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
            ) {
            // --- the two crystal pills ------------------------------------------
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HeaderPill(
                    label = "Best Score",
                    value = formatScore(stored.bestScore),
                    leading = { Trophy3DIcon() },
                )
                HeaderPill(
                    label = "Level",
                    // The export states the level as one number; "Lv." belongs on the map.
                    value = levelsDone.toString(),
                    alignEnd = true,
                    leading = { Star3DIcon() },
                )
            }

            // --- the crowned wordmark, the cluster and the tagline -----------------
            // The cluster tucks under the wordmark's own bottom fade, so the two renders meet
            // as one picture instead of two; the tagline sits beneath the pair.
            GlassEmblem3D()
            FloatingJewelCluster3D(modifier = Modifier.offset(y = (-26).dp))
            HomeTagline()

            if (ui.resumeAvailable) {
                GlassSecondaryButton(
                    label = "Resume game",
                    onClick = { viewModel.resumeSaved() },
                )
            }

            GlassPrimaryButton(
                label = "Play Classic",
                onClick = { viewModel.startClassic() },
                leading = { PlayTriangle3DIcon(modifier = Modifier.size(22.dp)) },
            )

            // --- the 2×2 crystal mode grid -------------------------------------
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
            ) {
                HomeModeTile(
                    line1 = "Glass",
                    line2 = "Journey",
                    onClick = { viewModel.openJourney() },
                    leading = { JourneyPath3DIcon(modifier = Modifier.size(26.dp)) },
                    modifier = Modifier.weight(1f),
                )
                HomeModeTile(
                    line1 = "Daily",
                    line2 = "Challenge",
                    onClick = { viewModel.openDaily() },
                    leading = { DailyCalendar3DIcon(modifier = Modifier.size(24.dp)) },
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
                    onClick = { viewModel.openCascade() },
                    leading = { FallingBlocksMiniIcon(modifier = Modifier.size(24.dp)) },
                    modifier = Modifier.weight(1f),
                )
                HomeModeTile(
                    line1 = "Zen",
                    line2 = "Glass",
                    onClick = { viewModel.startZen() },
                    leading = { LotusZen3DIcon(modifier = Modifier.size(26.dp)) },
                    modifier = Modifier.weight(1f),
                )
            }

            GlassSecondaryButton(
                label = "All game modes (5)",
                onClick = { viewModel.openModes() },
            )
            Spacer(Modifier.height(GlassSpacing.xs))
            }

            HomeDock(
                onHome = { },
                onAchievements = { showStats = true },
                onSettings = { viewModel.openSettings() },
            )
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

/** One of the export's two header pills: jewel art, a label and a score. */
@Composable
private fun HeaderPill(
    label: String,
    value: String,
    leading: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    alignEnd: Boolean = false,
) {
    val palette = GlassTheme.palette
    Row(
        modifier = modifier
            // The card colour itself, with no white rim and no second shape behind it.
            .background(glassPanelBrush(palette), CircleShape)
            .padding(horizontal = GlassSpacing.md, vertical = GlassSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
    ) {
        leading()
        Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
            Text(
                text = label,
                style = GlassTheme.type.labelSmall,
                color = palette.onSurfaceVariant,
            )
            Text(
                // The export pairs a 12sp eyebrow with a 16sp number, not a 12sp label with an
                // 18sp score, which is what made "Lv. 0" look oversized.
                text = value,
                style = GlassTheme.type.titleSmall,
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
    leading: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = GlassTheme.palette
    Surface(
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(GlassRadii.lg),
        color = glassPanelFill(palette),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = GlassSpacing.sm, vertical = GlassSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The export's halo well, so a gold glyph has its own light behind it.
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(glassWellFill(palette), RoundedCornerShape(GlassRadii.md)),
                contentAlignment = Alignment.Center,
            ) {
                leading()
            }
            Spacer(Modifier.size(GlassSpacing.xs))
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
            // The export's chevron: a glass arrowhead, drawn as a stroke so it stays crisp.
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = palette.onSurface,
                modifier = Modifier.size(18.dp),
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
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = GlassSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DockTab(
                label = "Home",
                icon = Icons.Rounded.Home,
                onClick = onHome,
                modifier = Modifier.weight(1f),
            )
            DockDivider()
            DockTab(
                label = "Achievements",
                onClick = onAchievements,
                leading = { Trophy3DIcon(modifier = Modifier.size(22.dp)) },
                modifier = Modifier.weight(1f),
            )
            DockDivider()
            DockTab(
                label = "Settings",
                icon = Icons.Rounded.Settings,
                onClick = onSettings,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DockDivider() {
    Box(
        modifier = Modifier
            .size(width = 1.dp, height = 28.dp)
            // A violet hairline matched to the dock, not a white line across it.
            .background(glassPanelRim(GlassTheme.palette)),
    )
}

@Composable
private fun DockTab(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    val palette = GlassTheme.palette
    Column(
        modifier = modifier
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = GlassSpacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when {
            leading != null -> leading()
            icon != null -> Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.onSurface,
                modifier = Modifier.size(22.dp),
            )
        }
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

/** The tagline, between its two rules, beneath the wordmark and the cluster. */
@Composable
private fun HomeTagline(modifier: Modifier = Modifier) {
    val palette = GlassTheme.palette
    Row(
        modifier = modifier.offset(y = (-18).dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
    ) {
        Box(modifier = Modifier.size(width = 28.dp, height = 1.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(color = palette.onSurface.copy(alpha = 0.65f))
            }
        }
        Text(
            text = "Shape. Clear. Shatter.",
            style = GlassTheme.type.bodySmall,
            color = palette.onSurface,
        )
        Box(modifier = Modifier.size(width = 28.dp, height = 1.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(color = palette.onSurface.copy(alpha = 0.65f))
            }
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
