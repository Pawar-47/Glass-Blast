package com.glassblast.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.unit.dp
import com.glassblast.app.game.GameViewModel
import com.glassblast.app.game.UiState
import com.glassblast.app.ui.components.GlassIconButton
import com.glassblast.app.ui.components.GlassPrimaryButton
import com.glassblast.app.ui.theme.GlassRadii
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.auroraBackground
import com.glassblast.app.ui.theme.glassPanelFill
import com.glassblast.app.ui.theme.glassPanelRim
import com.glassblast.engine.game.LevelLibrary

/**
 * The Glass Journey level briefing, the same screen the falling mode uses.
 *
 * A level that asks for a colour clear or limits the player's moves says so before it
 * starts, and the reward is stated with the score thresholds it will be judged by — so the
 * three stars a player can see on the results screen were known before the first move.
 */
@Composable
fun JourneyIntroScreen(ui: UiState, viewModel: GameViewModel) {
    val palette = GlassTheme.palette
    val levelId = ui.journeyIntroLevel ?: LevelLibrary.first.id
    val level = LevelLibrary.level(levelId) ?: LevelLibrary.first
    val chapter = chapterOf(levelId)
    val stars = level.starThresholds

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
                            text = "Chapter ${chapter.first} · ${chapter.second}",
                            style = GlassTheme.type.labelSmall,
                            color = palette.onPrimaryContainer,
                        )
                        Spacer(Modifier.height(GlassSpacing.xs))
                        Text(
                            text = "Level $levelId",
                            style = GlassTheme.type.headlineSmall,
                            color = palette.onSurface,
                        )
                        Text(
                            text = level.name,
                            style = GlassTheme.type.titleSmall,
                            color = palette.onSurfaceVariant,
                        )
                    }
                    GlassIconButton(
                        icon = Icons.Rounded.ArrowBack,
                        contentDescription = "Close the level briefing",
                        onClick = { viewModel.openJourney() },
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(GlassSpacing.sm)) {
                    Text(
                        text = "Level objective · ${level.moveLimit} moves",
                        style = GlassTheme.type.labelSmall,
                        color = palette.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm)) {
                        BriefTile(
                            value = level.objective.target.toString(),
                            label = level.objective.kind.name.lowercase()
                                .replace('_', ' '),
                            fill = palette.surfaceLow.copy(alpha = 0.7f),
                            modifier = Modifier.weight(1f),
                        )
                        BriefTile(
                            value = "${level.objective.target}",
                            label = "to clear",
                            fill = palette.primaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm)) {
                        BriefTile(
                            value = "${stars.firstOrNull() ?: 0}",
                            label = "1 star score",
                            fill = palette.surfaceLow.copy(alpha = 0.7f),
                            modifier = Modifier.weight(1f),
                        )
                        BriefTile(
                            value = "${stars.lastOrNull() ?: 0}",
                            label = "3 star score",
                            fill = palette.tertiaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            palette.secondaryContainer.copy(alpha = 0.6f),
                            RoundedCornerShape(GlassRadii.md),
                        )
                        .padding(horizontal = GlassSpacing.md, vertical = GlassSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Special glass",
                        style = GlassTheme.type.labelSmall,
                        color = palette.onSecondaryContainer,
                    )
                    Text(
                        text = level.specials.materialWeights.keys
                            .filter { it.id > 1 }
                            .joinToString(", ") { it.displayName.ifEmpty { "Glass" } }
                            .ifEmpty { "Normal glass only" },
                        style = GlassTheme.type.labelSmall,
                        color = palette.onSurface,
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

@Composable
private fun BriefTile(
    value: String,
    label: String,
    fill: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val palette = GlassTheme.palette
    Row(
        modifier = modifier
            .background(fill, RoundedCornerShape(GlassRadii.lg))
            .padding(GlassSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(palette.surfaceHighest, CircleShape),
        )
        Column {
            Text(
                text = value,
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
