package com.glassblast.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import com.glassblast.app.ui.components.GlassSecondaryButton
import com.glassblast.app.ui.glass.GlassSurface
import com.glassblast.app.ui.glass.drawGlassCell
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.auroraBackground
import com.glassblast.app.ui.theme.glassFamilyOf
import com.glassblast.engine.fall.CascadeLibrary
import com.glassblast.engine.fall.CascadeLevel
import com.glassblast.engine.fall.CascadeSpeed
import com.glassblast.engine.game.GameMode
import com.glassblast.engine.glass.GlassColor

/**
 * The Cascade map: twelve descents, each one a single new idea.
 *
 * A card states what a level adds — its objective, its starting speed, its panes and whether it
 * has a void — so a player can see the next challenge before starting it, and a locked level
 * says plainly that it is locked rather than failing silently when tapped.
 */
@Composable
fun CascadeScreen(ui: UiState, viewModel: GameViewModel) {
    val palette = GlassTheme.palette
    val stored = ui.stored

    Column(
        modifier = Modifier
            .fillMaxSize()
            .auroraBackground(palette)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = GlassSpacing.pageMargin, vertical = GlassSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(GlassSpacing.md),
    ) {
        ScreenHeader(title = GameMode.CASCADE.displayName, onBack = { viewModel.goHome() })

        GlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Best fall",
                        style = GlassTheme.type.labelSmall,
                        color = palette.onSurfaceVariant,
                    )
                    Text(
                        text = formatScore(stored.cascadeBest),
                        style = GlassTheme.type.score,
                        color = palette.onSurface,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Descended",
                        style = GlassTheme.type.labelSmall,
                        color = palette.onSurfaceVariant,
                    )
                    Text(
                        text = "${stored.cascadeHighestLevel} of ${CascadeLibrary.levels.size}",
                        style = GlassTheme.type.scoreSmall,
                        color = palette.primary,
                    )
                }
            }
            Spacer(Modifier.height(GlassSpacing.sm))
            Text(
                text = "Blocks fall from above. Steer them, turn them, and complete rows. " +
                    "Speed rises inside every level, panes and the void arrive one at a time.",
                style = GlassTheme.type.bodySmall,
                color = palette.onSurfaceVariant,
            )
        }

        if (ui.cascadeResumeAvailable) {
            GlassSecondaryButton(
                label = "Resume the last run",
                onClick = { viewModel.resumeSavedCascade() },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        for (level in CascadeLibrary.levels) {
            CascadeLevelCard(
                level = level,
                unlocked = CascadeLibrary.isUnlocked(level.id, stored.cascadeHighestLevel),
                stars = stored.cascadeStars[level.id] ?: 0,
                onPlay = { viewModel.openCascadeIntro(level.id) },
            )
        }
    }
}

@Composable
private fun CascadeLevelCard(
    level: CascadeLevel,
    unlocked: Boolean,
    stars: Int,
    onPlay: () -> Unit,
) {
    val palette = GlassTheme.palette
    val detail = buildString {
        append(CascadeSpeed.label(level.startLevel))
        append(" fall")
        if (level.obstacles.isNotEmpty()) {
            append(" · ${level.obstacles.size} panes")
        }
        if (level.blackHole != null) {
            append(" · void")
        }
    }

    GlassCard(onClick = if (unlocked) onPlay else null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CascadeCluster(seed = level.id)
            Spacer(Modifier.width(GlassSpacing.lg))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Lv. ${level.id}",
                        style = GlassTheme.type.labelSmall,
                        color = palette.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(GlassSpacing.sm))
                    Text(
                        text = level.name,
                        style = GlassTheme.type.titleSmall,
                        color = palette.onSurface,
                    )
                }
                Text(
                    text = level.objective.title(),
                    style = GlassTheme.type.bodySmall,
                    color = palette.onSurfaceVariant,
                )
                Spacer(Modifier.height(GlassSpacing.xs))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassBadge(text = detail, tone = BadgeTone.NEUTRAL)
                    Spacer(Modifier.width(GlassSpacing.sm))
                    if (unlocked) {
                        Text(
                            text = if (stars > 0) "★".repeat(stars) else "Not cleared",
                            style = GlassTheme.type.labelSmall,
                            color = if (stars > 0) palette.warning else palette.onSurfaceVariant,
                        )
                    } else {
                        GlassBadge(text = "Locked", tone = BadgeTone.DOT)
                    }
                }
            }
        }
    }
}

/** Four glass cells, coloured from the level's own id, so no level looks like another. */
@Composable
private fun CascadeCluster(seed: Int, modifier: Modifier = Modifier) {
    val palette = GlassTheme.palette
    val showFacets = GlassTheme.facetSymbols
    Canvas(modifier = modifier.size(44.dp)) {
        val gap = 3.dp.toPx()
        val cell = (size.width - gap) / 2f
        for (index in 0 until 4) {
            val color = GlassColor.all[(seed + index) % GlassColor.all.size]
            drawGlassCell(
                topLeft = Offset((index % 2) * (cell + gap), (index / 2) * (cell + gap)),
                size = Size(cell, cell),
                radius = cell * 0.22f,
                family = glassFamilyOf(color, !palette.isLight),
                facet = GlassSurface.facetFor(color),
                showFacet = showFacets,
            )
        }
    }
}
