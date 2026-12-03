package com.glassblast.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.glassblast.app.game.GameViewModel
import com.glassblast.app.game.UiState
import com.glassblast.app.ui.components.GlassBadge
import com.glassblast.app.ui.components.GlassCard
import com.glassblast.app.ui.components.GlassIconButton
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.auroraBackground
import com.glassblast.app.ui.theme.glassFamilyOf
import com.glassblast.app.ui.glass.drawGlassCell
import com.glassblast.engine.fall.CascadeLibrary
import com.glassblast.engine.game.GameMode
import com.glassblast.engine.game.LevelLibrary
import com.glassblast.engine.glass.GlassColor

/** Mode selection. Each card states what the mode is and what state it is in. */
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
        ScreenHeader(title = "Game modes", onBack = { viewModel.goHome() })

        ModeCard(
            title = GameMode.CLASSIC.displayName,
            tagline = "8×8 strategy · Place 3-piece sets",
            detail = "Best ${formatScore(ui.stored.bestScore)}",
            colors = listOf(GlassColor.CYAN, GlassColor.SAPPHIRE, GlassColor.EMERALD, GlassColor.RUBY),
            onClick = { viewModel.startClassic() },
        )
        ModeCard(
            title = GameMode.CASCADE.displayName,
            tagline = "Gravity drop · Rotate & speed up",
            detail = "${ui.stored.cascadeHighestLevel} of " +
                "${CascadeLibrary.levels.size} descents cleared",
            colors = listOf(GlassColor.CYAN, GlassColor.RUBY, GlassColor.CYAN, GlassColor.AMBER),
            onClick = { viewModel.openCascade() },
        )
        ModeCard(
            title = "Adventure Journey",
            tagline = "${ui.stored.highestLevelCompleted} of ${LevelLibrary.levels.size} levels · " +
                "Black Hole & Ice stages",
            detail = "${ui.stored.highestLevelCompleted} of ${LevelLibrary.levels.size} levels cleared",
            colors = listOf(GlassColor.AMBER, GlassColor.AMBER, GlassColor.EMERALD, GlassColor.EMERALD),
            onClick = { viewModel.openJourney() },
        )
        ModeCard(
            title = GameMode.DAILY.displayName,
            tagline = ui.dailyPlayedScore?.let { "Today's puzzle · played, $it points" }
                ?: "Today's puzzle · ${ui.stored.dailyStreak}-day streak",
            detail = ui.dailyPlayedScore?.let { "Today's score $it" } ?: "Not played yet today",
            colors = listOf(GlassColor.RUBY, GlassColor.AMETHYST, GlassColor.CYAN, GlassColor.SAPPHIRE),
            onClick = { viewModel.openDaily() },
        )
        ModeCard(
            title = "Zen Flow",
            tagline = "No timer · Calm lavender relaxation",
            detail = "No game over · unlimited undo",
            colors = listOf(GlassColor.EMERALD, GlassColor.CYAN, GlassColor.SAPPHIRE, GlassColor.AMETHYST),
            onClick = { viewModel.startZen() },
        )
    }
}

@Composable
fun ScreenHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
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
        Text(
            text = title,
            style = GlassTheme.type.title,
            color = GlassTheme.palette.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) trailing()
    }
}

@Composable
private fun ModeCard(
    title: String,
    tagline: String,
    detail: String,
    colors: List<GlassColor>,
    onClick: () -> Unit,
) {
    val palette = GlassTheme.palette
    // Read during composition; a @Composable getter cannot be read inside the draw lambda.
    val showFacets = GlassTheme.facetSymbols
    GlassCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(modifier = Modifier.size(56.dp)) {
                val gap = 4.dp.toPx()
                val cell = (size.width - gap) / 2f
                colors.forEachIndexed { index, color ->
                    drawGlassCell(
                        topLeft = Offset((index % 2) * (cell + gap), (index / 2) * (cell + gap)),
                        size = Size(cell, cell),
                        radius = cell * 0.2f,
                        family = glassFamilyOf(color, !palette.isLight),
                        facet = com.glassblast.app.ui.glass.GlassSurface.facetFor(color),
                        showFacet = showFacets,
                    )
                }
            }
            Spacer(Modifier.width(GlassSpacing.lg))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = GlassTheme.type.title, color = palette.onSurface)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = tagline,
                    style = GlassTheme.type.bodySmall,
                    color = palette.onSurfaceVariant,
                )
                Spacer(Modifier.height(GlassSpacing.sm))
                GlassBadge(text = detail, tone = com.glassblast.app.ui.components.BadgeTone.NEUTRAL)
            }
        }
    }
}
