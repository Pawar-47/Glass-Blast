package com.glassblast.app.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.glassblast.app.game.GameViewModel
import com.glassblast.app.game.UiState
import com.glassblast.app.ui.components.BadgeTone
import com.glassblast.app.ui.components.GlassBadge
import com.glassblast.app.ui.components.GlassCard
import com.glassblast.app.ui.components.GlassIconButton
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.auroraBackground
import com.glassblast.app.ui.theme.glassFamilyOf
import com.glassblast.app.ui.glass.GlassSurface
import com.glassblast.app.ui.glass.drawGlassCell
import com.glassblast.engine.fall.CascadeLibrary
import com.glassblast.engine.game.GameMode
import com.glassblast.engine.game.LevelLibrary
import com.glassblast.engine.glass.GlassColor

/**
 * Mode selection, as the latest edition draws it: a glass tile per mode, the mode's name
 * beside it, one line saying what the mode is, and a chevron to say it opens.
 *
 * Each tile is real glass — the same `drawGlassCell` the board uses — so the four tones in
 * it are four families of the same material rather than four flat swatches. Under the
 * tagline each card carries the state that mode is actually in (best score, descents
 * cleared, today's result); the export has no such line, but a mode picker that hides the
 * player's progress is a picker that has to be opened one mode at a time to be useful.
 */
@Composable
fun ModesScreen(ui: UiState, viewModel: GameViewModel) {
    val palette = GlassTheme.palette

    Column(
        modifier = Modifier
            .fillMaxSize()
            .auroraBackground(palette)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = GlassSpacing.pageMargin, vertical = GlassSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(GlassSpacing.md),
    ) {
        ScreenHeader(
            label = "Choose your play style",
            title = "Game Modes",
            onBack = { viewModel.goHome() },
        )

        ModeCard(
            title = "Classic Blast",
            tagline = "8×8 strategy · Place 3-piece sets",
            detail = "Best ${formatScore(ui.stored.bestScore)}",
            colors = listOf(GlassColor.CYAN, GlassColor.SAPPHIRE, GlassColor.EMERALD, GlassColor.RUBY),
            icon = Icons.Rounded.GridOn,
            onClick = { viewModel.startClassic() },
        )
        ModeCard(
            title = GameMode.CASCADE.displayName,
            tagline = "Gravity drop · Rotate & speed up",
            detail = "${ui.stored.cascadeHighestLevel} of " +
                "${CascadeLibrary.levels.size} descents cleared",
            colors = listOf(GlassColor.CYAN, GlassColor.RUBY, GlassColor.CYAN, GlassColor.AMBER),
            icon = Icons.Rounded.ArrowDownward,
            badge = "Arcade",
            onClick = { viewModel.openCascade() },
        )
        ModeCard(
            title = "Adventure Journey",
            tagline = "Level ${(ui.stored.highestLevelCompleted + 1).coerceAtMost(LevelLibrary.levels.size)}" +
                " · Frosted, prism & explosive glass",
            detail = "${ui.stored.highestLevelCompleted} of " +
                "${LevelLibrary.levels.size} levels cleared",
            colors = listOf(GlassColor.AMBER, GlassColor.AMBER, GlassColor.EMERALD, GlassColor.EMERALD),
            icon = Icons.Rounded.Explore,
            onClick = { viewModel.openJourney() },
        )
        ModeCard(
            title = GameMode.DAILY.displayName,
            tagline = ui.dailyPlayedScore?.let { "Today's puzzle · played, $it points" }
                ?: "Today's puzzle · ${ui.stored.dailyStreak}-day streak",
            detail = ui.dailyPlayedScore?.let { "Today's score $it" } ?: "Not played yet today",
            colors = listOf(GlassColor.RUBY, GlassColor.AMETHYST, GlassColor.CYAN, GlassColor.SAPPHIRE),
            icon = Icons.Rounded.CalendarToday,
            onClick = { viewModel.openDaily() },
        )
        ModeCard(
            title = "Zen Flow",
            tagline = "No timer · Calm lavender relaxation",
            detail = "No game over · unlimited undo",
            colors = listOf(GlassColor.EMERALD, GlassColor.CYAN, GlassColor.SAPPHIRE, GlassColor.AMETHYST),
            icon = Icons.Rounded.Spa,
            onClick = { viewModel.startZen() },
        )
    }
}

/**
 * The standard screen header of the latest edition: a round back button, then the
 * eyebrow and title stacked beside it.
 */
@Composable
fun ScreenHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val palette = GlassTheme.palette
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassIconButton(
            icon = Icons.Rounded.ArrowBack,
            contentDescription = "Back",
            onClick = onBack,
        )
        Spacer(Modifier.width(GlassSpacing.md))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (label != null) {
                Text(
                    text = label,
                    style = GlassTheme.type.labelSmall,
                    color = palette.onSurface,
                )
            }
            Text(
                text = title,
                style = GlassTheme.type.headlineSmall,
                color = palette.onSurface,
            )
        }
        if (trailing != null) trailing()
    }
}

/**
 * One mode's card: a 2×2 tile of real glass cells with the mode's glyph over it, the
 * name (and the Arcade badge, where the export puts one), the tagline and the mode's state.
 */
@Composable
private fun ModeCard(
    title: String,
    tagline: String,
    detail: String,
    colors: List<GlassColor>,
    icon: ImageVector,
    onClick: () -> Unit,
    badge: String? = null,
) {
    val palette = GlassTheme.palette
    GlassCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ModeTile(colors = colors, icon = icon)
            Spacer(Modifier.width(GlassSpacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = GlassTheme.type.title,
                        color = palette.onSurface,
                    )
                    if (badge != null) {
                        Spacer(Modifier.width(GlassSpacing.sm))
                        GlassBadge(text = badge, tone = BadgeTone.NUMERIC)
                    }
                }
                Text(
                    text = tagline,
                    style = GlassTheme.type.bodySmall,
                    color = palette.onSurface,
                )
                Spacer(Modifier.height(GlassSpacing.xs))
                Text(
                    text = detail,
                    style = GlassTheme.type.labelSmall,
                    color = palette.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(GlassSpacing.sm))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = palette.onSurface,
            )
        }
    }
}

/** A 48dp tile of four glass cells with the mode's glyph drawn over them. */
@Composable
private fun ModeTile(
    colors: List<GlassColor>,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    val palette = GlassTheme.palette
    // Read during composition; a @Composable getter cannot be read inside the draw lambda.
    val showFacets = GlassTheme.facetSymbols
    Box(
        modifier = modifier.size(48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gap = 2.dp.toPx()
            val cell = (size.width - gap) / 2f
            // The export gives each tile `rounded-sm` (6px) on a 48px tile, scaled here.
            val radius = cell * 0.12f
            colors.take(4).forEachIndexed { index, color ->
                drawGlassCell(
                    topLeft = Offset((index % 2) * (cell + gap), (index / 2) * (cell + gap)),
                    size = Size(cell, cell),
                    radius = radius,
                    family = glassFamilyOf(color, !palette.isLight),
                    facet = GlassSurface.facetFor(color),
                    showFacet = showFacets,
                )
            }
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.onSurface,
            modifier = Modifier.size(22.dp),
        )
    }
}
