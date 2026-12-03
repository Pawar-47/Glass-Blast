package com.glassblast.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.glassblast.app.game.GameViewModel
import com.glassblast.app.game.UiState
import com.glassblast.app.ui.components.GlassBadge
import com.glassblast.app.ui.components.GlassCard
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.auroraBackground
import com.glassblast.engine.game.LevelLibrary
import com.glassblast.engine.game.LevelDef

/**
 * Glass Journey.
 *
 * Levels unlock strictly in order, and a locked level says so rather than failing silently
 * when tapped. Stars come from the level's own score thresholds, so the reward is honest
 * about what it measured.
 */
@Composable
fun JourneyScreen(ui: UiState, viewModel: GameViewModel) {
    val palette = GlassTheme.palette
    val highest = ui.stored.highestLevelCompleted

    Column(
        modifier = Modifier
            .fillMaxSize()
            .auroraBackground(palette)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = GlassSpacing.pageMargin, vertical = GlassSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(GlassSpacing.md),
    ) {
        ScreenHeader(title = "Glass Journey", onBack = { viewModel.openModes() })

        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "$highest of ${LevelLibrary.levels.size} cleared",
                    style = GlassTheme.type.titleSmall,
                    color = palette.onSurface,
                    modifier = Modifier.weight(1f),
                )
                GlassBadge(
                    text = "${ui.stored.levelStars.values.sum()} ★",
                    tone = com.glassblast.app.ui.components.BadgeTone.NUMERIC,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
        ) {
            items(LevelLibrary.levels) { level ->
                LevelRow(
                    level = level,
                    unlocked = LevelLibrary.isUnlocked(level.id, highest),
                    stars = ui.stored.levelStars[level.id] ?: 0,
                    onClick = { viewModel.startLevel(level.id) },
                )
            }
        }
    }
}

@Composable
private fun LevelRow(level: LevelDef, unlocked: Boolean, stars: Int, onClick: () -> Unit) {
    val palette = GlassTheme.palette
    GlassCard(onClick = if (unlocked) onClick else null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        if (unlocked) palette.primary else palette.surfaceHigh,
                        CircleShape,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = level.id.toString(),
                    style = GlassTheme.type.scoreSmall,
                    color = if (unlocked) palette.onPrimary else palette.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(GlassSpacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = level.name,
                    style = GlassTheme.type.titleSmall,
                    color = if (unlocked) palette.onSurface else palette.onSurfaceVariant,
                )
                Text(
                    text = if (unlocked) level.objective.title() else "Locked",
                    style = GlassTheme.type.labelSmall,
                    color = palette.onSurfaceVariant,
                )
            }
            if (unlocked) {
                Row {
                    repeat(3) { index ->
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (index < stars) palette.warning else palette.outlineVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            } else {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Locked",
                    tint = palette.outline,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
