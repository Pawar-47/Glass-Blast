package com.glassblast.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.glassblast.app.game.GameViewModel
import com.glassblast.app.game.UiState
import com.glassblast.app.ui.components.GlassIconButton
import com.glassblast.app.ui.components.GlassPrimaryButton
import com.glassblast.app.ui.components.SectionTitle
import com.glassblast.app.ui.glass.GlassSurface
import com.glassblast.app.ui.glass.drawGlassCell
import com.glassblast.app.ui.theme.GlassRadii
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.auroraBackground
import com.glassblast.app.ui.theme.glassFamilyOf
import com.glassblast.app.ui.theme.glassPanelFill
import com.glassblast.app.ui.theme.glassPanelRim
import com.glassblast.engine.game.LevelDef
import com.glassblast.engine.game.LevelLibrary
import com.glassblast.engine.game.ObjectiveKind
import com.glassblast.engine.glass.GlassColor

/**
 * The Glass Journey level briefing, laid out as the latest edition lays it out: the chapter
 * and the level's number, its stage objectives as glass tiles, one callout for the glass the
 * level adds, the star target, then Start.
 *
 * A level that asks for a colour clear or limits the player's moves says so before it starts,
 * and the reward is stated with the score thresholds it will be judged by — so the three
 * stars a player can see on the results screen were known before the first move. The export's
 * callout names a central black hole, which belongs to the falling mode; here the same
 * callout states the special glass the level actually deals instead.
 */
@Composable
fun JourneyIntroScreen(ui: UiState, viewModel: GameViewModel) {
    val palette = GlassTheme.palette
    val levelId = ui.journeyIntroLevel ?: LevelLibrary.first.id
    val level = LevelLibrary.level(levelId) ?: LevelLibrary.first
    val chapter = chapterOf(levelId)
    val stars = level.starThresholds
    val target = level.starThresholds.lastOrNull() ?: 0
    val specials = level.specials.materialWeights.keys
        .filter { it.id > 1 }
        .joinToString(", ") { it.displayName.ifEmpty { "Glass" } }
        .ifEmpty { "Normal glass only" }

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
                // --- header --------------------------------------------------
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(GlassSpacing.xs),
                    ) {                        Text(
                            text = "Chapter ${chapter.first} · ${chapter.second}",
                            style = GlassTheme.type.labelSmall,
                            color = palette.onSurface,
                        )
                        Text(
                            text = "Level $levelId",
                            style = GlassTheme.type.headline,
                            color = palette.onSurface,
                        )
                        Text(
                            text = level.name,
                            style = GlassTheme.type.titleSmall,
                            color = palette.onSurfaceVariant,
                        )
                    }
                    GlassIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close the level briefing",
                        onClick = { viewModel.openJourney() },
                    )
                }

                // --- stage objectives ---------------------------------------
                Column(verticalArrangement = Arrangement.spacedBy(GlassSpacing.sm)) {
                    SectionTitle("Stage Objectives")
                    Row(horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm)) {
                        ObjectiveTile(
                            value = level.objective.target.toString(),
                            label = objectiveLabel(level),
                            color = objectiveColor(level),
                            modifier = Modifier.weight(1f),
                        )
                        ObjectiveTile(
                            value = level.moveLimit.toString(),
                            label = "moves allowed",
                            color = GlassColor.SAPPHIRE,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // --- the level's own glass, as the export's callout --------------
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            palette.surfaceLowest.copy(alpha = 0.8f),
                            RoundedCornerShape(GlassRadii.lg),
                        )
                        .border(1.dp, glassPanelRim(palette), RoundedCornerShape(GlassRadii.lg))
                        .padding(GlassSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(palette.secondaryContainer, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = palette.secondary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(Modifier.width(GlassSpacing.md))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Special glass",
                            style = GlassTheme.type.titleSmall,
                            color = palette.onSurface,
                        )
                        Text(
                            text = specials,
                            style = GlassTheme.type.bodySmall,
                            color = palette.onSurfaceVariant,
                        )
                    }
                }

                // --- move limit and star target ------------------------------
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Move limit: ${level.moveLimit}",
                        style = GlassTheme.type.labelSmall,
                        color = palette.onSurface,
                    )
                    Text(
                        text = "★★★ ${formatScore(target)} pts",
                        style = GlassTheme.type.labelSmall,
                        color = palette.onTertiaryContainer,
                    )
                }

                if (stars.size >= 2) {
                    Text(
                        text = "Stars: ★ ${formatScore(stars.first())} · " +
                            "★★ ${formatScore(stars[1])} · ★★★ ${formatScore(target)}",
                        style = GlassTheme.type.labelSmall,
                        color = palette.onSurfaceVariant,
                    )
                }

                GlassPrimaryButton(
                    label = "Start Level $levelId",
                    icon = Icons.Rounded.PlayArrow,
                    onClick = { viewModel.startLevel(levelId) },
                )
            }
        }
    }
}

/** What the objective asks for, in the words the game itself uses for it. */
private fun objectiveLabel(level: LevelDef): String = when (level.objective.kind) {
    ObjectiveKind.CLEAR_COLOR ->
        (level.objective.color ?: GlassColor.RUBY).displayName
    ObjectiveKind.CLEAR_LINES -> "lines to clear"
    ObjectiveKind.REACH_SCORE -> "points to reach"
    ObjectiveKind.SURVIVE_MOVES -> "moves to survive"
}

/**
 * The glass the objective tile is drawn in: the colour the objective names when it names
 * one, and otherwise the family that stands for what it asks for.
 */
private fun objectiveColor(level: LevelDef): GlassColor = when (level.objective.kind) {
    ObjectiveKind.CLEAR_COLOR -> level.objective.color ?: GlassColor.RUBY
    ObjectiveKind.CLEAR_LINES -> GlassColor.EMERALD
    ObjectiveKind.REACH_SCORE -> GlassColor.AMBER
    ObjectiveKind.SURVIVE_MOVES -> GlassColor.SAPPHIRE
}

/**
 * One stage objective: a pane of real glass in the family it describes, then the number and
 * the word for it — the export's tile, with the value it states always the level's own.
 */
@Composable
private fun ObjectiveTile(
    value: String,
    label: String,
    color: GlassColor,
    modifier: Modifier = Modifier,
) {
    val palette = GlassTheme.palette
    // Read during composition; a @Composable getter cannot be read inside the draw lambda.
    val showFacets = GlassTheme.facetSymbols

    Row(
        modifier = modifier
            .background(palette.surfaceLow.copy(alpha = 0.8f), RoundedCornerShape(GlassRadii.lg))
            .border(1.dp, glassPanelRim(palette), RoundedCornerShape(GlassRadii.lg))
            .padding(GlassSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
    ) {
        Canvas(modifier = Modifier.size(32.dp)) {
            val cell = size.minDimension
            drawGlassCell(
                topLeft = Offset.Zero,
                size = Size(cell, cell),
                radius = cell * 0.16f,
                family = glassFamilyOf(color, !palette.isLight),
                facet = GlassSurface.facetFor(color),
                showFacet = showFacets,
            )
        }
        Column {
            Text(
                text = value,
                style = GlassTheme.type.scoreSmall,
                color = palette.onSurface,
            )
            Text(
                text = label,
                style = GlassTheme.type.labelSmall,
                color = palette.onSurface,
            )
        }
    }
}
