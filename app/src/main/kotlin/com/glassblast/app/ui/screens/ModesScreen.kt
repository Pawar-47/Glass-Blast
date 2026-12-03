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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.glassblast.app.game.GameViewModel
import com.glassblast.app.game.UiState
import com.glassblast.app.ui.components.BadgeTone
import com.glassblast.app.ui.components.GlassBadge
import com.glassblast.app.ui.components.GlassCard
import com.glassblast.app.ui.components.GlassIconButton
import com.glassblast.app.ui.glass.DailyCalendar3DIcon
import com.glassblast.app.ui.glass.JourneyPath3DIcon
import com.glassblast.app.ui.glass.LotusZen3DIcon
import com.glassblast.app.ui.glass.drawGlassCell
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.auroraBackground
import com.glassblast.app.ui.theme.glassFamilyOf
import com.glassblast.engine.fall.CascadeLibrary
import com.glassblast.engine.game.GameMode
import com.glassblast.engine.game.LevelLibrary
import com.glassblast.engine.glass.GlassColor

/**
 * Mode selection, as the upgraded export draws it: one pane of real glass per mode with the
 * mode's own glyph over it, the name beside it, one line saying what the mode is, and the
 * chevron that says it opens.
 *
 * Each tile is a single cell of the same glass the board uses — sapphire for Classic, ruby for
 * Falling Blocks, amethyst for the Journey, amber for the Daily and emerald for Zen — so the
 * glyph sits in coloured glass rather than on a flat swatch. Under each tagline the card also
 * carries the state that mode is actually in; the export has no such line, but a mode picker
 * that hides the player's progress is a picker that has to be opened one mode at a time.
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
            label = "Choose Your Play Style",
            title = "Game Modes",
            onBack = { viewModel.goHome() },
        )

        ModeCard(
            title = "Classic Blast",
            tagline = "8×8 strategy · Place 3-piece sets",
            detail = "Best ${formatScore(ui.stored.bestScore)}",
            tile = GlassColor.SAPPHIRE,
            leading = {
                Icon(
                    imageVector = Icons.Rounded.GridOn,
                    contentDescription = null,
                    tint = palette.onSurface,
                    modifier = Modifier.size(24.dp),
                )
            },
            onClick = { viewModel.startClassic() },
        )
        ModeCard(
            title = GameMode.CASCADE.displayName,
            tagline = "Gravity drop · Rotate & speed up",
            detail = "${ui.stored.cascadeHighestLevel} of " +
                "${CascadeLibrary.levels.size} descents cleared",
            tile = GlassColor.RUBY,
            leading = {
                Icon(
                    imageVector = Icons.Rounded.ArrowDownward,
                    contentDescription = null,
                    tint = palette.onSurface,
                    modifier = Modifier.size(24.dp),
                )
            },
            badge = "Arcade",
            onClick = { viewModel.openCascade() },
        )
        ModeCard(
            title = "Adventure Journey",
            tagline = "Level ${(ui.stored.highestLevelCompleted + 1).coerceAtMost(LevelLibrary.levels.size)}" +
                " · Frosted, prism & explosive glass",
            detail = "${ui.stored.highestLevelCompleted} of " +
                "${LevelLibrary.levels.size} levels cleared",
            tile = GlassColor.AMETHYST,
            leading = { JourneyPath3DIcon(modifier = Modifier.size(26.dp)) },
            onClick = { viewModel.openJourney() },
        )
        ModeCard(
            title = GameMode.DAILY.displayName,
            tagline = ui.dailyPlayedScore?.let { "Today's puzzle · played, $it points" }
                ?: "Today's puzzle · ${ui.stored.dailyStreak}-day streak",
            detail = ui.dailyPlayedScore?.let { "Today's score $it" } ?: "Not played yet today",
            tile = GlassColor.AMBER,
            leading = { DailyCalendar3DIcon(modifier = Modifier.size(24.dp)) },
            onClick = { viewModel.openDaily() },
        )
        ModeCard(
            title = "Zen Flow",
            tagline = "No timer · Calm lavender relaxation",
            detail = "No game over · unlimited undo",
            tile = GlassColor.EMERALD,
            leading = { LotusZen3DIcon(modifier = Modifier.size(26.dp)) },
            onClick = { viewModel.startZen() },
        )
    }
}

/**
 * The standard screen header of the export: a round back button, then the eyebrow and title
 * stacked beside it.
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
 * One mode's card: a pane of the mode's own glass with its glyph over it, the name (and the
 * Arcade badge, where the export puts one), the tagline and the mode's state.
 */
@Composable
private fun ModeCard(
    title: String,
    tagline: String,
    detail: String,
    tile: GlassColor,
    leading: @Composable () -> Unit,
    onClick: () -> Unit,
    badge: String? = null,
) {
    val palette = GlassTheme.palette
    GlassCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ModeTile(tile = tile, leading = leading)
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

/** A 48dp pane of the mode's own glass, with the mode's glyph drawn over it. */
@Composable
private fun ModeTile(
    tile: GlassColor,
    leading: @Composable () -> Unit,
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
            val cell = size.minDimension
            drawGlassCell(
                topLeft = Offset.Zero,
                size = Size(cell, cell),
                // The export gives the tile `rounded-sm` (6px) on 48px, scaled here.
                radius = cell * 0.12f,
                family = glassFamilyOf(tile, !palette.isLight),
                facet = com.glassblast.app.ui.glass.GlassSurface.facetFor(tile),
                showFacet = showFacets,
            )
        }
        leading()
    }
}
