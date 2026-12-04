package com.glassblast.app.ui.game

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.glassblast.app.ui.glass.Flame3DIcon
import com.glassblast.app.ui.glass.Star3DIcon
import com.glassblast.app.ui.glass.Trophy3DIcon
import com.glassblast.app.ui.screens.formatScore
import com.glassblast.app.ui.theme.GlassMotion
import com.glassblast.app.ui.theme.GlassRadii
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.glassPanelBrush
import com.glassblast.app.ui.theme.glassTrayRim

/**
 * The trophy HUD, as the latest export draws it: one glass capsule holding the score under a
 * trophy, the stored best under a star and the consecutive-clear streak under a flame.
 *
 * It shows real values only — the live score, the stored best, the streak and the next score
 * milestone as the fraction earned. Nothing here is a demonstration number: a value the engine
 * does not produce is not displayed, which is why the mode-specific trailing value (moves left,
 * or the daily best) is passed in rather than guessed at, and a milestone the player cannot
 * reach yet is left out rather than drawn as an empty bar.
 */
@Composable
fun ScoreHud(
    score: Int,
    best: Int,
    streak: Int,
    milestone: Int,
    modifier: Modifier = Modifier,
    trailingLabel: String = "Best",
    trailingValue: String = formatScore(best),
    streakLabel: String = "Streak",
    /** A narrower panel uses the compact read-out, for the falling mode's side rail. */
    compact: Boolean = false,
) {
    val palette = GlassTheme.palette
    val target = if (milestone > 0) milestone else 1
    val earned = (score % target).toFloat() / target.toFloat()
    val fraction by animateFloatAsState(
        targetValue = earned.coerceIn(0f, 1f),
        animationSpec = tween(GlassMotion.ScoreTickMs),
        label = "milestone",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            // The board and the drawer's own panel, at their size and shape: one design, not
            // three. A Surface takes a colour, so the gradient is its background.
            .background(
                brush = glassPanelBrush(palette),
                shape = RoundedCornerShape(GlassRadii.lg),
            )
            .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(GlassRadii.lg),
                ambientColor = palette.primary,
                spotColor = palette.secondary,
            ),
        shape = RoundedCornerShape(GlassRadii.lg),
        color = Color.Transparent,
        border = BorderStroke(2.dp, glassTrayRim(palette)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = GlassSpacing.lg, vertical = GlassSpacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HudGroup(
                    label = "Score",
                    value = formatScore(score),
                    leading = {
                        Trophy3DIcon(modifier = Modifier.size(if (compact) 20.dp else 26.dp))
                    },
                    compact = compact,
                    modifier = Modifier.weight(1f),
                )
                HudGroup(
                    label = trailingLabel,
                    value = trailingValue,
                    leading = {
                        Star3DIcon(modifier = Modifier.size(if (compact) 18.dp else 24.dp))
                    },
                    compact = compact,
                    modifier = Modifier.weight(1f),
                )
                HudGroup(
                    label = streakLabel,
                    value = streak.toString(),
                    valueColor = if (streak > 1) palette.onTertiaryContainer else palette.onSurface,
                    leading = {
                        Flame3DIcon(modifier = Modifier.size(if (compact) 18.dp else 24.dp))
                    },
                    compact = compact,
                )
            }

            // The export carries no milestone bar; the game promises one, so it stays inside
            // the panel as a slim line until the milestone is reached.
            if (milestone > 0) {
                Spacer(Modifier.height(GlassSpacing.sm))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .background(palette.surfaceHigh, RoundedCornerShape(GlassRadii.full)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .fillMaxHeight()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(palette.primary, palette.warning),
                                ),
                                RoundedCornerShape(GlassRadii.full),
                            ),
                    )
                }
            }
        }
    }
}

/** One read-out inside the panel: a jewel glyph, the word for it, then the value. */
@Composable
private fun HudGroup(
    label: String,
    value: String,
    leading: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    valueColor: Color? = null,
    compact: Boolean = false,
) {
    val palette = GlassTheme.palette
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Spacer(Modifier.width(GlassSpacing.xs))
        Column {
            Text(
                text = label,
                style = if (compact) {
                    GlassTheme.type.labelSmall
                } else {
                    GlassTheme.type.label
                },
                color = palette.onSurfaceVariant,
            )
            Text(
                text = value,
                style = if (compact) {
                    GlassTheme.type.scoreSmall
                } else {
                    GlassTheme.type.score
                },
                color = valueColor ?: palette.onSurface,
            )
        }
    }
}
