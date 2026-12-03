package com.glassblast.app.ui.screens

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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.glassblast.app.game.GameViewModel
import com.glassblast.app.game.UiState
import com.glassblast.app.ui.components.GlassCard
import com.glassblast.app.ui.components.GlassPrimaryButton
import com.glassblast.app.ui.components.GlassSecondaryButton
import com.glassblast.app.ui.components.SectionLabel
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.auroraBackground
import com.glassblast.engine.game.GameConfig
import com.glassblast.engine.game.GameMode
import com.glassblast.engine.game.LevelLibrary

/**
 * Results.
 *
 * The screen reports what happened rather than congratulating the player: the score, whether
 * it beat their best, the stars a level's own thresholds awarded, and the counters behind
 * them. A level shows Next only when there is a next.
 */
@Composable
fun ResultsScreen(ui: UiState, viewModel: GameViewModel) {
    val palette = GlassTheme.palette
    val session = ui.session
    val mode = session?.state?.config?.mode ?: GameMode.CLASSIC
    val nextLevelId = viewModel.nextLevel()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .auroraBackground(palette)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = GlassSpacing.pageMargin, vertical = GlassSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(GlassSpacing.lg),
    ) {
        Spacer(Modifier.height(GlassSpacing.xl))

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = when {
                    !ui.lastGameCleared && mode == GameMode.JOURNEY -> "Level not cleared"
                    mode == GameMode.JOURNEY -> "Level cleared"
                    else -> "Run complete"
                },
                style = GlassTheme.type.headlineSmall,
                color = palette.onSurface,
            )
            Spacer(Modifier.height(GlassSpacing.xs))
            Text(
                text = formatScore(ui.lastGameScore),
                style = GlassTheme.type.score,
                color = palette.primary,
            )
            if (ui.lastGameBest) {
                Spacer(Modifier.height(GlassSpacing.xs))
                Text(
                    text = "New personal best",
                    style = GlassTheme.type.label,
                    color = palette.success,
                )
            }
            if (mode == GameMode.JOURNEY) {
                Spacer(Modifier.height(GlassSpacing.md))
                Row {
                    repeat(3) { index ->
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (index < ui.lastGameStars) {
                                palette.warning
                            } else {
                                palette.outlineVariant
                            },
                            modifier = Modifier.padding(horizontal = 3.dp),
                        )
                    }
                }
            }
        }

        GlassCard {
            SectionLabel("This run")
            Spacer(Modifier.height(GlassSpacing.md))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                StatBlock("Moves", session?.state?.moves?.toString() ?: "0")
                StatBlock("Lines", session?.state?.linesCleared?.toString() ?: "0")
                StatBlock("Shards", session?.state?.cellsCleared?.toString() ?: "0")
                StatBlock("Combo", "×${session?.state?.bestCombo ?: 0}")
            }
        }

        if (mode == GameMode.JOURNEY && ui.lastGameCleared) {
            val levelId = ui.lastGameLevel
            GlassCard {
                SectionLabel("Next")
                Spacer(Modifier.height(GlassSpacing.xs))
                if (nextLevelId != null && levelId != null) {
                    val level = LevelLibrary.level(nextLevelId)
                    Text(
                        text = "Level $nextLevelId · ${level?.name.orEmpty()}",
                        style = GlassTheme.type.titleSmall,
                        color = palette.onSurface,
                    )
                    Text(
                        text = level?.objective?.title().orEmpty(),
                        style = GlassTheme.type.labelSmall,
                        color = palette.onSurfaceVariant,
                    )
                } else {
                    Text(
                        text = "Every level built so far is cleared. More are on the way.",
                        style = GlassTheme.type.bodySmall,
                        color = palette.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))

        if (mode == GameMode.JOURNEY && ui.lastGameCleared && nextLevelId != null) {
            GlassPrimaryButton(
                label = "Next level",
                onClick = { viewModel.startLevel(nextLevelId) },
            )
        } else {
            GlassPrimaryButton(
                label = if (ui.lastGameCleared) "Play again" else "Try again",
                onClick = {
                    val config = session?.state?.config
                    if (config != null) {
                        when (config.mode) {
                            GameMode.DAILY -> viewModel.startDaily()
                            GameMode.JOURNEY -> config.levelId?.let { viewModel.startLevel(it) }
                            else -> viewModel.restartCurrent()
                        }
                    } else {
                        viewModel.startClassic()
                    }
                },
            )
        }

        GlassSecondaryButton(
            label = "Back to menu",
            onClick = { viewModel.goHome() },
        )

        Spacer(Modifier.height(GlassSpacing.md))
    }
}

/** Kept for callers that want the raw config of the finished game. */
internal fun GameConfig.displayTitle(): String = title.ifEmpty { mode.displayName }
