package com.glassblast.app.ui.game

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassblast.app.ui.components.GlassPanel
import com.glassblast.app.ui.glass.Flame3DIcon
import com.glassblast.app.ui.glass.Star3DIcon
import com.glassblast.app.ui.glass.Trophy3DIcon
import com.glassblast.app.ui.screens.formatScore
import com.glassblast.app.ui.theme.GlassMotion
import com.glassblast.app.ui.theme.GlassRadii
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme

/**
 * The scoreboard: one surface, one hierarchy, no nested panels.
 *
 * It used to be three read-outs in a row inside a capsule, with a milestone bar under them and
 * a second rectangle behind that, which is why it read as three stacked boxes rather than a
 * scoreboard. It is now the same glass panel as the board and the drawer — [GlassPanel] — and
 * the hierarchy is carried by type and light instead of by more shapes: the score at display
 * size in a jewel gradient under its trophy, a "new best" flag when the run has just passed the
 * stored one, and the one line of secondary statistics this mode actually has.
 *
 * The number counts up rather than jumping, because a score that lands in one frame reads as a
 * label and a score that rolls reads as a reward.
 *
 * Everything shown is a value the engine produced. A mode with no score milestone passes zero
 * and no bonus indicator is drawn; a mode with moves left or a level passes its own label.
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
    /** A narrow panel uses the smaller display size, for the falling mode's side rail. */
    compact: Boolean = false,
) {
    val palette = GlassTheme.palette
    val type = GlassTheme.type
    val shown by animateIntAsState(
        targetValue = score,
        animationSpec = tween(GlassMotion.ScoreTickMs * 2),
        label = "score-roll",
    )
    val isBest = best > 0 && score > best
    val target = if (milestone > 0) milestone else 1
    val earned = (score % target).toFloat() / target.toFloat()

    GlassPanel(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(
                horizontal = GlassSpacing.lg,
                vertical = if (compact) GlassSpacing.sm else GlassSpacing.md,
            ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Trophy3DIcon(modifier = Modifier.size(if (compact) 24.dp else 32.dp))
                Spacer(Modifier.width(GlassSpacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "SCORE",
                            style = type.labelSmall,
                            color = palette.onSurfaceVariant,
                            letterSpacing = 1.2.sp,
                        )
                        if (isBest) {
                            Spacer(Modifier.width(GlassSpacing.sm))
                            Text(
                                text = "NEW BEST",
                                style = type.labelSmall,
                                color = palette.warning,
                                modifier = Modifier
                                    .background(
                                        palette.warning.copy(alpha = 0.16f),
                                        RoundedCornerShape(GlassRadii.full),
                                    )
                                    .padding(horizontal = GlassSpacing.sm),
                            )
                        }
                    }
                    Text(
                        text = formatScore(shown),
                        style = (if (compact) type.score else type.scoreLarge).copy(
                            brush = Brush.verticalGradient(
                                listOf(palette.onSurface, palette.accent),
                            ),
                        ),
                        maxLines = 1,
                    )
                }
                // The next bonus is information, not decoration: the value, and a short meter
                // of the progress towards it, kept to its own column so it never reads as a
                // rule across the panel.
                if (milestone > 0) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Next bonus",
                            style = type.labelSmall,
                            color = palette.onSurfaceVariant,
                        )
                        Text(
                            text = formatScore(milestone),
                            style = type.scoreSmall,
                            color = palette.accent,
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(GlassSpacing.xs))
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(4.dp)
                                .background(
                                    palette.outline.copy(alpha = 0.28f),
                                    RoundedCornerShape(GlassRadii.full),
                                ),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(earned.coerceIn(0f, 1f))
                                    .height(4.dp)
                                    .background(palette.warning, RoundedCornerShape(GlassRadii.full)),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(GlassSpacing.sm))

            Row(modifier = Modifier.fillMaxWidth()) {
                HudStat(
                    label = trailingLabel,
                    value = trailingValue,
                    compact = compact,
                    leading = { Star3DIcon(modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.weight(1f),
                )
                HudStat(
                    label = streakLabel,
                    value = "×$streak",
                    compact = compact,
                    valueColor = if (streak > 1) palette.warning else palette.onSurface,
                    emphasise = streak > 1,
                    leading = { Flame3DIcon(modifier = Modifier.size(16.dp)) },
                )
            }
        }
    }
}

/** One secondary statistic: jewel glyph, the word for it, then the value. */
@Composable
private fun HudStat(
    label: String,
    value: String,
    leading: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    valueColor: Color? = null,
    emphasise: Boolean = false,
    compact: Boolean = false,
) {
    val palette = GlassTheme.palette
    Row(
        modifier = if (emphasise) {
            modifier
                .background(
                    palette.warning.copy(alpha = 0.14f),
                    RoundedCornerShape(GlassRadii.full),
                )
                .padding(horizontal = GlassSpacing.sm, vertical = 2.dp)
        } else {
            modifier
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Spacer(Modifier.width(GlassSpacing.xs))
        Text(
            text = label,
            style = GlassTheme.type.labelSmall,
            color = palette.onSurfaceVariant,
        )
        Spacer(Modifier.width(GlassSpacing.xs))
        Text(
            text = value,
            style = if (compact) GlassTheme.type.label else GlassTheme.type.scoreSmall,
            color = valueColor ?: palette.onSurface,
            maxLines = 1,
        )
    }
}
