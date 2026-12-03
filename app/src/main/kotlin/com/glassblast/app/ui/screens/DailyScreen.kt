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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.glassblast.app.game.GameViewModel
import com.glassblast.app.game.UiState
import com.glassblast.app.ui.components.GlassBadge
import com.glassblast.app.ui.components.GlassCard
import com.glassblast.app.ui.components.GlassPrimaryButton
import com.glassblast.app.ui.components.GlassSecondaryButton
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.auroraBackground
import com.glassblast.engine.game.DailyChallenge

/**
 * The Daily Challenge entry point.
 *
 * The screen states plainly what the daily puzzle is: the same board, the same pieces, for
 * everyone, generated on the device from the date. No network is involved at any point.
 */
@Composable
fun DailyScreen(ui: UiState, viewModel: GameViewModel) {
    val palette = GlassTheme.palette
    val today = DailyChallenge.today()
    val played = ui.stored.dailyScores[DailyChallenge.keyFor(today)]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .auroraBackground(palette)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = GlassSpacing.pageMargin, vertical = GlassSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(GlassSpacing.lg),
    ) {
        ScreenHeader(title = "Daily Challenge", onBack = { viewModel.openModes() })

        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = DailyChallenge.shortLabel(today),
                        style = GlassTheme.type.headlineSmall,
                        color = palette.onSurface,
                    )
                    Text(
                        text = "Shared puzzle · ${DailyChallenge.keyFor(today)}",
                        style = GlassTheme.type.labelSmall,
                        color = palette.onSurfaceVariant,
                    )
                }
                GlassBadge(
                    text = "${ui.stored.dailyStreak} day streak",
                    tone = com.glassblast.app.ui.components.BadgeTone.NUMERIC,
                )
            }
            Spacer(Modifier.height(GlassSpacing.md))
            Text(
                text = "Today's board and today's pieces are generated from the date itself, " +
                    "so every player on this version sees the same puzzle. It works with no " +
                    "connection at all.",
                style = GlassTheme.type.bodySmall,
                color = palette.onSurfaceVariant,
            )
        }

        GlassCard {
            Text(
                text = "Your result",
                style = GlassTheme.type.labelSmall,
                color = palette.onSurfaceVariant,
            )
            Spacer(Modifier.height(GlassSpacing.xs))
            Text(
                text = played?.let { formatScore(it) } ?: "Not played",
                style = GlassTheme.type.score,
                color = if (played != null) palette.primary else palette.onSurfaceVariant,
            )
            if (played != null) {
                Spacer(Modifier.height(GlassSpacing.xs))
                Text(
                    text = "One shared puzzle a day. Playing again replaces today's score.",
                    style = GlassTheme.type.labelSmall,
                    color = palette.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.weight(1f))

        GlassPrimaryButton(
            label = if (played == null) "Play today's puzzle" else "Play again",
            onClick = { viewModel.startDaily() },
        )
        GlassSecondaryButton(
            label = "Back to modes",
            onClick = { viewModel.openModes() },
        )
        Spacer(Modifier.height(GlassSpacing.sm))
    }
}
