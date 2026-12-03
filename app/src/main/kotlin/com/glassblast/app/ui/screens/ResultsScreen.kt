package com.glassblast.app.ui.screens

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.glassblast.app.game.GameViewModel
import com.glassblast.app.game.UiState
import com.glassblast.app.ui.components.BadgeTone
import com.glassblast.app.ui.components.GlassBadge
import com.glassblast.app.ui.components.GlassCard
import com.glassblast.app.ui.components.GlassPrimaryButton
import com.glassblast.app.ui.components.GlassSecondaryButton
import com.glassblast.app.ui.components.SectionLabel
import com.glassblast.app.ui.theme.GlassRadii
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

        // The design's star burst: three lit discs, the middle one larger, so a three-star
        // clear reads as one trophy rather than a row of icons.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val lit = if (mode == GameMode.JOURNEY) ui.lastGameStars.coerceIn(0, 3) else 1
            for (index in 0 until 3) {
                val disc = if (index == 1) 60.dp else 42.dp
                Box(
                    modifier = Modifier
                        .padding(horizontal = GlassSpacing.xs)
                        .offset(y = if (index == 1) (-6).dp else 0.dp)
                        .size(disc)
                        .background(
                            Brush.verticalGradient(
                                if (index < lit) {
                                    listOf(Color(0xFFFFE7A3), Color(0xFFF5B942), Color(0xFF9C5A16))
                                } else {
                                    listOf(palette.surfaceHighest, palette.surfaceContainer, palette.surfaceLow)
                                },
                            ),
                            RoundedCornerShape(GlassRadii.full),
                        )
                        .border(
                            width = 1.dp,
                            color = if (index < lit) Color(0xFFFFF0C2) else palette.outlineVariant.copy(alpha = 0.42f),
                            shape = RoundedCornerShape(GlassRadii.full),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "★",
                        style = if (index == 1) {
                            GlassTheme.type.headline
                        } else {
                            GlassTheme.type.headlineSmall
                        },
                        color = if (index < lit) palette.tertiary else palette.outlineVariant,
                    )
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (mode == GameMode.JOURNEY && ui.lastGameCleared) {
                GlassBadge(
                    text = "Level ${ui.lastGameLevel ?: 0} cleared ★",
                    tone = BadgeTone.SUCCESS,
                )
                Spacer(Modifier.height(GlassSpacing.xs))
            }
            Text(
                text = if (mode == GameMode.JOURNEY) {
                    LevelLibrary.level(ui.lastGameLevel ?: 0)?.name ?: "Level ${ui.lastGameLevel ?: 0}"
                } else {
                    "Run complete"
                },
                style = GlassTheme.type.headline,
                color = palette.onSurface,
                textAlign = TextAlign.Center,
            )
            if (ui.lastGameBest) {
                Spacer(Modifier.height(GlassSpacing.xs))
                GlassBadge(text = "New personal best ★", tone = BadgeTone.NUMERIC)
            }
        }

        // The export's stage-score card: the run's score at display size, then what the run
        // paid out — the stars a level awarded, or the stored best outside the Journey.
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    SectionLabel("Stage score")
                    Text(
                        text = formatScore(ui.lastGameScore),
                        style = GlassTheme.type.score,
                        color = palette.onSurface,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    SectionLabel(if (mode == GameMode.JOURNEY) "Reward" else "Best")
                    Text(
                        text = if (mode == GameMode.JOURNEY) {
                            "+${ui.lastGameStars} ★"
                        } else {
                            formatScore(ui.stored.bestScore)
                        },
                        style = GlassTheme.type.scoreSmall,
                        color = if (mode == GameMode.JOURNEY) {
                            palette.onTertiaryContainer
                        } else {
                            palette.onSurface
                        },
                    )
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

        // The achievement card, only when the run earned one: it is derived from the run's
        // own counters, so it can never claim something that did not happen.
        val achievement = achievementFor(ui, mode)
        if (achievement != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                palette.tertiaryContainer.copy(alpha = if (palette.isLight) 0.72f else 0.42f),
                                palette.primaryContainer.copy(alpha = if (palette.isLight) 0.28f else 0.58f),
                                palette.surfaceLow.copy(alpha = 0.88f),
                            ),
                        ),
                        RoundedCornerShape(GlassRadii.lg),
                    )
                    .border(
                        1.dp,
                        palette.tertiary.copy(alpha = 0.34f),
                        RoundedCornerShape(GlassRadii.lg),
                    )
                    .padding(GlassSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(palette.tertiaryContainer, RoundedCornerShape(GlassRadii.full)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = palette.tertiary,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(Modifier.width(GlassSpacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Achievement unlocked",
                        style = GlassTheme.type.labelSmall,
                        color = palette.onPrimaryContainer,
                    )
                    Text(
                        text = achievement.first,
                        style = GlassTheme.type.titleSmall,
                        color = palette.onSurface,
                    )
                    Text(
                        text = achievement.second,
                        style = GlassTheme.type.bodySmall,
                        color = palette.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))

        if (mode == GameMode.JOURNEY && ui.lastGameCleared && nextLevelId != null) {
            GlassPrimaryButton(
                label = "Next: Level $nextLevelId",
                icon = Icons.Rounded.ArrowForward,
                onClick = { viewModel.openJourneyIntro(nextLevelId) },
            )
        } else {
            GlassPrimaryButton(
                label = if (ui.lastGameCleared) "Play again" else "Try again",
                icon = Icons.Rounded.Refresh,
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

        // The export's second action: straight back to the map from a level's results, and
        // home everywhere else.
        GlassSecondaryButton(
            label = if (mode == GameMode.JOURNEY) "Adventure Map" else "Back to menu",
            icon = if (mode == GameMode.JOURNEY) Icons.Rounded.Map else Icons.Rounded.Home,
            onClick = {
                if (mode == GameMode.JOURNEY) viewModel.openJourney() else viewModel.goHome()
            },
        )

        Spacer(Modifier.height(GlassSpacing.md))
    }
}

/** Kept for callers that want the raw config of the finished game. */
internal fun GameConfig.displayTitle(): String = title.ifEmpty { mode.displayName }

/**
 * The one achievement a run earned, or nothing.
 *
 * Derived from the run itself — a personal best, a three-star level, a long combo, a big
 * line count — so the card states something that happened and disappears when nothing did.
 */
private fun achievementFor(ui: UiState, mode: GameMode): Pair<String, String>? {
    val state = ui.session?.state
    return when {
        ui.lastGameBest && ui.lastGameScore > 0 ->
            "Glass Master" to "Set a new personal best in this mode"
        mode == GameMode.JOURNEY && ui.lastGameCleared && ui.lastGameStars >= 3 ->
            "Flawless Descent" to "Clear a level with all three stars"
        (state?.bestCombo ?: 0) >= 4 ->
            "Chain Artist" to "Reach a x4 combo in one run"
        (state?.linesCleared ?: 0) >= 10 ->
            "Line Breaker" to "Clear ten lines in one run"
        else -> null
    }
}
