package com.glassblast.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.glassblast.app.game.GameViewModel
import com.glassblast.app.game.UiState
import com.glassblast.app.ui.components.BadgeTone
import com.glassblast.app.ui.components.GlassBadge
import com.glassblast.app.ui.components.GlassIconButton
import com.glassblast.app.ui.components.GlassPrimaryButton
import com.glassblast.app.ui.glass.GlassSurface
import com.glassblast.app.ui.glass.drawGlassCell
import com.glassblast.app.ui.theme.GlassRadii
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.auroraBackground
import com.glassblast.app.ui.theme.glassFamilyOf
import com.glassblast.app.ui.theme.glassPanelFill
import com.glassblast.app.ui.theme.glassPanelRim
import com.glassblast.engine.fall.CascadeLevel
import com.glassblast.engine.fall.CascadeLibrary
import com.glassblast.engine.game.ObjectiveKind
import com.glassblast.engine.glass.GlassColor

/**
 * The level briefing, following the design's Level Introduction screen.
 *
 * It exists for one reason: a level that adds a void or a pane layout should say so before
 * it starts. The player sees the chapter, the objective, the obstacle — named, sized and
 * explained — and the reward, and then starts the level on purpose.
 */
@Composable
fun CascadeIntroScreen(ui: UiState, viewModel: GameViewModel) {
    val palette = GlassTheme.palette
    val levelId = ui.cascadeIntroLevel ?: CascadeLibrary.first.id
    val level = CascadeLibrary.level(levelId) ?: CascadeLibrary.first
    val stars = level.starThresholds.size

    Box(
        modifier = Modifier
            .fillMaxSize()
            .auroraBackground(palette)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = GlassSpacing.pageMargin, vertical = GlassSpacing.lg),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(GlassRadii.xl),
            color = glassPanelFill(palette),
            border = BorderStroke(1.dp, glassPanelRim(palette)),
            shadowElevation = 24.dp,
        ) {
            Column(
                modifier = Modifier.padding(GlassSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(GlassSpacing.lg),
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = level.chapter(),
                            style = GlassTheme.type.labelSmall,
                            color = palette.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(GlassSpacing.xs))
                        Text(
                            text = "Level $levelId",
                            style = GlassTheme.type.headlineSmall,
                            color = palette.onSurface,
                        )
                    }
                    GlassIconButton(
                        icon = Icons.Rounded.ArrowBack,
                        contentDescription = "Close the level briefing",
                        onClick = { viewModel.openCascade() },
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(GlassSpacing.sm)) {
                    Text(
                        text = "Level objective",
                        style = GlassTheme.type.labelSmall,
                        color = palette.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm)) {
                        ObjectiveTile(
                            count = level.objective.target.toString(),
                            label = objectiveLabel(level),
                            color = level.objective.color ?: GlassColor.RUBY,
                            modifier = Modifier.weight(1f),
                        )
                        ObstacleTile(
                            level = level,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                val hole = level.blackHole
                if (hole != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                palette.surfaceLow.copy(alpha = 0.7f),
                                RoundedCornerShape(GlassRadii.lg),
                            )
                            .padding(GlassSpacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(GlassSpacing.md),
                    ) {
                        VoidOrb(modifier = Modifier.size(44.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Central Black Hole",
                                style = GlassTheme.type.titleSmall,
                                color = palette.onSurface,
                            )
                            Text(
                                text = "Seals the centre ${hole.width}×${hole.height} cells. " +
                                    "A row crossing it can never clear.",
                                style = GlassTheme.type.bodySmall,
                                color = palette.onSurfaceVariant,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            palette.tertiaryContainer.copy(alpha = 0.6f),
                            RoundedCornerShape(GlassRadii.md),
                        )
                        .padding(horizontal = GlassSpacing.md, vertical = GlassSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Completion reward",
                        style = GlassTheme.type.labelSmall,
                        color = palette.onTertiaryContainer,
                    )
                    Text(
                        text = "$stars ★ · +${formatScore(level.starThresholds.lastOrNull() ?: 0)} pts",
                        style = GlassTheme.type.label,
                        color = palette.tertiary,
                    )
                }

                GlassPrimaryButton(
                    label = "Start Level $levelId",
                    icon = Icons.Rounded.PlayArrow,
                    onClick = { viewModel.startCascadeLevel(levelId) },
                )
            }
        }
    }
}

private fun objectiveLabel(level: CascadeLevel): String = when (level.objective.kind) {
    ObjectiveKind.CLEAR_LINES -> "Lines"
    ObjectiveKind.REACH_SCORE -> "Points"
    ObjectiveKind.CLEAR_COLOR -> (level.objective.color ?: GlassColor.RUBY).displayName
    ObjectiveKind.SURVIVE_MOVES -> "Moves"
}

/** One objective tile: a single glass cell of the objective's own colour, then its count. */
@Composable
private fun ObjectiveTile(
    count: String,
    label: String,
    color: GlassColor,
    modifier: Modifier = Modifier,
) {
    val palette = GlassTheme.palette
    val showFacets = GlassTheme.facetSymbols
    Row(
        modifier = modifier
            .background(palette.surfaceLow.copy(alpha = 0.7f), RoundedCornerShape(GlassRadii.lg))
            .padding(GlassSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
    ) {
        Canvas(modifier = Modifier.size(32.dp)) {
            drawGlassCell(
                topLeft = Offset.Zero,
                size = Size(size.width, size.height),
                radius = size.width * 0.16f,
                family = glassFamilyOf(color, !palette.isLight),
                facet = GlassSurface.facetFor(color),
                showFacet = showFacets,
            )
        }
        Column {
            Text(
                text = count,
                style = GlassTheme.type.scoreSmall,
                color = palette.onSurface,
            )
            Text(
                text = label,
                style = GlassTheme.type.labelSmall,
                color = palette.onSurfaceVariant,
            )
        }
    }
}

/** The second tile states the field's obstacle: panes, or the void, or neither. */
@Composable
private fun ObstacleTile(level: CascadeLevel, modifier: Modifier = Modifier) {
    val palette = GlassTheme.palette
    // A local, because a property declared in another module cannot be smart-cast here.
    val hole = level.blackHole
    val panes = level.obstacles
    val count = when {
        panes.isNotEmpty() -> panes.size.toString()
        hole != null -> hole.cells().size.toString()
        else -> "0"
    }
    val label = when {
        panes.isNotEmpty() -> "Panes"
        hole != null -> "Void cells"
        else -> "Open field"
    }
    Row(
        modifier = modifier
            .background(palette.surfaceLow.copy(alpha = 0.7f), RoundedCornerShape(GlassRadii.lg))
            .padding(GlassSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(palette.surfaceHighest, RoundedCornerShape(GlassRadii.xs)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(palette.primary, CircleShape),
            )
        }
        Column {
            Text(
                text = count,
                style = GlassTheme.type.scoreSmall,
                color = palette.onSurface,
            )
            Text(
                text = label,
                style = GlassTheme.type.labelSmall,
                color = palette.onSurfaceVariant,
            )
        }
    }
}

/** The design's black-hole orb: a dark core, a violet rim and a cyan halo. */
@Composable
private fun VoidOrb(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val centre = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF020617),
                    Color(0xFF4C1D95),
                    Color(0xFF38BDF8),
                ),
                center = centre,
                radius = size.width / 2f,
            ),
            radius = size.width / 2f,
            center = centre,
        )
        drawCircle(
            color = Color(0xFF38BDF8).copy(alpha = 0.8f),
            radius = size.width * 0.17f,
            center = centre,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f),
        )
    }
}
