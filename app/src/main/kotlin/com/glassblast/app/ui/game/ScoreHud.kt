package com.glassblast.app.ui.game

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.glassblast.app.ui.screens.formatScore
import com.glassblast.app.ui.theme.GlassMotion
import com.glassblast.app.ui.theme.GlassRadii
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.glassPanelFill
import com.glassblast.app.ui.theme.glassPanelRim
import kotlin.math.min

/**
 * The trophy HUD: the one place a game's standing is stated.
 *
 * It shows real values only — the live score, the stored best, the level, the combo and the
 * consecutive-clear streak, and the next score milestone with its fraction earned. Nothing
 * here is a demonstration number: a value that the engine does not produce is not displayed,
 * which is why the mode-specific trailing value (moves left, or the daily best) is passed in
 * rather than guessed at.
 */
@Composable
fun ScoreHud(
    score: Int,
    best: Int,
    level: Int,
    combo: Int,
    streak: Int,
    lines: Int,
    milestone: Int,
    modifier: Modifier = Modifier,
    trailingLabel: String = "Best",
    trailingValue: String = formatScore(best),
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
        shape = RoundedCornerShape(GlassRadii.lg),
        color = glassPanelFill(palette),
        border = BorderStroke(1.dp, glassPanelRim(palette)),
        shadowElevation = 10.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = GlassSpacing.lg, vertical = GlassSpacing.md),
            verticalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Score",
                        style = GlassTheme.type.labelSmall,
                        color = palette.onSurfaceVariant,
                    )
                    Text(
                        text = formatScore(score),
                        style = GlassTheme.type.score,
                        color = palette.onSurface,
                    )
                    Text(
                        text = "$trailingLabel $trailingValue",
                        style = GlassTheme.type.labelSmall,
                        color = palette.primary,
                    )
                }
                TrophyCup(level = level)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                ComboChip(combo = combo, streak = streak)
                Spacer(Modifier.weight(1f))
                Text(
                    text = "$lines lines",
                    style = GlassTheme.type.labelSmall,
                    color = palette.onSurfaceVariant,
                )
            }

            // A mode without a milestone of its own passes 0, and the bar is left out
            // rather than drawn as a progress the player can never fill.
            if (milestone > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(GlassSpacing.xs)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Next milestone",
                        style = GlassTheme.type.labelSmall,
                        color = palette.onSurfaceVariant,
                    )
                    Text(
                        text = formatScore(milestone),
                        style = GlassTheme.type.labelSmall,
                        color = palette.warning,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .background(palette.surfaceHigh, RoundedCornerShape(GlassRadii.full)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .fillMaxHeight()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        palette.primary,
                                        palette.warning,
                                    ),
                                ),
                                RoundedCornerShape(GlassRadii.full),
                            ),
                    )
                }
                }
            }
        }
    }
}

/** The combo and streak read-out. It is hidden while there is nothing to celebrate. */
@Composable
private fun ComboChip(combo: Int, streak: Int) {
    val palette = GlassTheme.palette
    val showCombo = combo > 1
    val showStreak = streak > 1
    Row(horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm)) {
        if (showCombo) {
            Row(
                modifier = Modifier
                    .background(palette.tertiaryContainer, CircleShape)
                    .padding(horizontal = GlassSpacing.md, vertical = GlassSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "×$combo",
                    style = GlassTheme.type.scoreSmall,
                    color = palette.onTertiaryContainer,
                )
                Spacer(Modifier.width(GlassSpacing.xs))
                Text(
                    text = "combo",
                    style = GlassTheme.type.labelSmall,
                    color = palette.onTertiaryContainer,
                )
            }
        }
        if (showStreak) {
            Row(
                modifier = Modifier
                    .background(palette.primaryContainer, CircleShape)
                    .padding(horizontal = GlassSpacing.md, vertical = GlassSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$streak",
                    style = GlassTheme.type.scoreSmall,
                    color = palette.onPrimaryContainer,
                )
                Spacer(Modifier.width(GlassSpacing.xs))
                Text(
                    text = "in a row",
                    style = GlassTheme.type.labelSmall,
                    color = palette.onPrimaryContainer,
                )
            }
        }
        if (!showCombo && !showStreak) {
            Text(
                text = "No streak yet",
                style = GlassTheme.type.labelSmall,
                color = palette.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
        }
    }
}

/**
 * The trophy: a cup drawn as a path, filled with a graded gold and lit from the top-left.
 *
 * Drawn rather than an icon so it can carry the level inside it, which is what makes the
 * HUD read as one trophy rather than an icon next to a number.
 */
@Composable
private fun TrophyCup(level: Int, modifier: Modifier = Modifier) {
    val palette = GlassTheme.palette
    val showFacet = GlassTheme.facetSymbols

    Box(
        modifier = modifier.size(64.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(64.dp)) {
            drawCup(palette, showFacet)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (level < 10) "0$level" else level.toString(),
                style = GlassTheme.type.scoreSmall,
                color = palette.onPrimary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun DrawScope.drawCup(palette: com.glassblast.app.ui.theme.GlassPalette, showFacet: Boolean) {
    val width = size.width
    val height = size.height
    val gold = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFFDE68A),
            palette.warning,
            Color(0xFFB45309),
        ),
    )

    // The bowl: a deep cup with a flat rim, drawn as a path so its curve stays smooth.
    val bowl = Path().apply {
        moveTo(width * 0.24f, height * 0.18f)
        lineTo(width * 0.76f, height * 0.18f)
        lineTo(width * 0.70f, height * 0.55f)
        quadraticTo(width * 0.50f, height * 0.72f, width * 0.30f, height * 0.55f)
        close()
    }
    drawPath(path = bowl, brush = gold)

    // The rim: a bright lip, which is what makes the cup read as metal.
    drawRoundRect(
        color = Color.White.copy(alpha = 0.75f),
        topLeft = Offset(width * 0.22f, height * 0.13f),
        size = Size(width * 0.56f, height * 0.07f),
        cornerRadius = CornerRadius(height * 0.035f, height * 0.035f),
    )

    // The handles.
    val stroke = Stroke(width = (width * 0.045f).coerceAtLeast(1.5f))
    drawCircle(
        color = palette.warning,
        radius = width * 0.13f,
        center = Offset(width * 0.24f, height * 0.32f),
        style = stroke,
    )
    drawCircle(
        color = palette.warning,
        radius = width * 0.13f,
        center = Offset(width * 0.76f, height * 0.32f),
        style = stroke,
    )

    // The stem and foot.
    drawRoundRect(
        color = palette.warning.copy(alpha = 0.9f),
        topLeft = Offset(width * 0.45f, height * 0.68f),
        size = Size(width * 0.10f, height * 0.14f),
        cornerRadius = CornerRadius(width * 0.03f, width * 0.03f),
    )
    drawRoundRect(
        brush = gold,
        topLeft = Offset(width * 0.30f, height * 0.82f),
        size = Size(width * 0.40f, height * 0.10f),
        cornerRadius = CornerRadius(height * 0.05f, height * 0.05f),
    )

    // A highlight down the left of the bowl, and a facet glyph for colour-blind readers.
    drawPath(
        path = bowl,
        color = Color.White.copy(alpha = 0.35f),
        style = Stroke(width = (width * 0.02f).coerceAtLeast(1f)),
    )
    if (showFacet) {
        val dot = min(width, height) * 0.03f
        drawCircle(
            color = Color.White.copy(alpha = 0.55f),
            radius = dot,
            center = Offset(width * 0.36f, height * 0.30f),
        )
    }
}
