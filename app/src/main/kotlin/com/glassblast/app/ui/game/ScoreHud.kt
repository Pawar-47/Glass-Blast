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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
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
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = palette.surfaceLow.copy(alpha = 0.98f),
        border = BorderStroke(
            1.2.dp,
            Brush.horizontalGradient(
                listOf(
                    Color(0xFFF5D0FE).copy(alpha = 0.92f),
                    Color(0xFFA78BFA).copy(alpha = 0.72f),
                    Color(0xFF6D28D9).copy(alpha = 0.88f),
                ),
            ),
        ),
        shadowElevation = 16.dp,
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF3B1C70).copy(alpha = 0.98f), Color(0xFF211044).copy(alpha = 0.98f)),
                    ),
                    RoundedCornerShape(22.dp),
                )
                .padding(horizontal = GlassSpacing.md, vertical = GlassSpacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HudGroup(
                    icon = Icons.Rounded.EmojiEvents,
                    label = "Score",
                    value = formatScore(score),
                    modifier = Modifier.weight(1f),
                )
                HudGroup(
                    icon = Icons.Rounded.Star,
                    label = trailingLabel,
                    value = trailingValue,
                    modifier = Modifier.weight(1f),
                )
                HudGroup(
                    icon = Icons.Rounded.LocalFireDepartment,
                    label = streakLabel,
                    value = streak.toString(),
                    valueColor = if (streak > 1) palette.onTertiaryContainer else palette.onSurface,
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

/** One read-out inside the capsule: a jewel icon, the word for it, then the value. */
@Composable
private fun HudGroup(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color? = null,
) {
    val palette = GlassTheme.palette
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(3.dp),
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF9D65F5).copy(alpha = 0.92f), Color(0xFF55269A).copy(alpha = 0.98f)),
                    ),
                    CircleShape,
                )
                .then(
                    Modifier,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFFFFE7A3),
                modifier = Modifier.size(17.dp),
            )
        }
        Text(
            text = label.uppercase(),
            style = GlassTheme.type.labelSmall,
            color = Color(0xFFDCC8FA),
        )
        Text(
            text = value,
            style = GlassTheme.type.scoreSmall,
            color = valueColor ?: Color.White,
        )
    }
}
