package com.glassblast.app.ui.game

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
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
import com.glassblast.app.ui.theme.glassPanelFill
import com.glassblast.app.ui.theme.glassPanelRim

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
            // A coloured glow from the capsule's own light, with no white rim around it.
            .shadow(
                elevation = 10.dp,
                shape = CircleShape,
                ambientColor = palette.primary,
                spotColor = palette.secondary,
            ),
        shape = CircleShape,
        color = glassPanelFill(palette),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = GlassSpacing.lg, vertical = GlassSpacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HudGroup(
                    label = "Score",
                    value = formatScore(score),
                    leading = { Trophy3DIcon(modifier = Modifier.size(20.dp)) },
                    modifier = Modifier.weight(1f),
                )
                HudGroup(
                    label = trailingLabel,
                    value = trailingValue,
                    leading = { Star3DIcon(modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.weight(1f),
                )
                HudGroup(
                    label = streakLabel,
                    value = streak.toString(),
                    valueColor = if (streak > 1) palette.onTertiaryContainer else palette.onSurface,
                    leading = { Flame3DIcon(modifier = Modifier.size(18.dp)) },
                )
            }

            // The export carries no milestone bar; the game promises one, so it stays inside
            // the capsule as a slim line until the milestone is reached.
            if (milestone > 0) {
                Spacer(Modifier.height(GlassSpacing.xs))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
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

/** One read-out inside the capsule: a jewel glyph, the word for it, then the value. */
@Composable
private fun HudGroup(
    label: String,
    value: String,
    leading: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    valueColor: Color? = null,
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
                style = GlassTheme.type.labelSmall,
                color = palette.onSurface,
            )
            Text(
                text = value,
                style = GlassTheme.type.scoreSmall,
                color = valueColor ?: palette.onSurface,
            )
        }
    }
}
