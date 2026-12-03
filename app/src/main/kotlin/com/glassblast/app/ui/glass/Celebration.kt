package com.glassblast.app.ui.glass

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.glassblast.app.ui.theme.GlassTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** One spark of a celebration: a direction, a speed, a size and a colour. */
internal data class Spark(
    val angle: Float,
    val speed: Float,
    val size: Float,
    val color: Color,
    val spin: Float,
    /** Stars read as reward; dots read as light. Bigger tiers get more stars. */
    val star: Boolean,
)

/**
 * The celebration layer.
 *
 * The tier is the whole contract, and it is data: 1 for a combo, 2 for a multi-line clear,
 * 3 for a streak or a milestone, 4 for a level. The tier decides the particle count, the
 * number of rings and the length of the burst, so a routine clear stays quick and a real
 * achievement fills the screen — and nothing here can throw a firework at every placement.
 *
 * Two honest limits: the overlay is drawn above the board and never over the pieces it would
 * obscure (it sits in a layer the screen places between the board and the HUD), and with
 * reduced motion it draws one soft ring and no sparks at all.
 */
@Composable
fun CelebrationOverlay(
    trigger: Int,
    tier: Int,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val reducedMotion = GlassTheme.reducedMotion
    var startNanos by remember { mutableLongStateOf(0L) }
    var clockNanos by remember { mutableLongStateOf(0L) }
    var active by remember { mutableStateOf(false) }
    val shimmer = if (reducedMotion) 0.5f else rememberAmbientSheen(animate = true)
    val sparks = remember(trigger, tier) {
        if (trigger <= 0 || tier <= 0) emptyList() else sparksFor(trigger, tier)
    }
    val duration = when (tier) {
        4 -> 1500f
        3 -> 1200f
        2 -> 900f
        else -> 650f
    }

    LaunchedEffect(trigger) {
        if (!enabled || trigger <= 0 || tier <= 0 || sparks.isEmpty()) return@LaunchedEffect
        startNanos = System.nanoTime()
        active = true
        while (active) {
            withFrameNanos { clockNanos = it }
            val elapsed = (clockNanos - startNanos) / 1_000_000f
            if (elapsed >= duration) active = false
        }
    }

    if (!active) return
    val palette = GlassTheme.palette

    Canvas(modifier = modifier) {
        val elapsed = (clockNanos - startNanos) / 1_000_000f
        val progress = (elapsed / duration).coerceIn(0f, 1f)
        if (progress >= 1f) return@Canvas
        val fade = (1f - progress).coerceIn(0f, 1f)
        val centre = Offset(size.width / 2f, size.height * 0.44f)
        val ringCount = when (tier) {
            4 -> 3
            3 -> 2
            else -> 1
        }

        // 1. The bloom: one soft glow that opens and dies with the burst.
        val bloom = size.minDimension * (0.12f + 0.5f * progress)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.warning.copy(alpha = 0.22f * fade),
                    Color.Transparent,
                ),
                center = centre,
                radius = bloom,
            ),
            radius = bloom,
            center = centre,
        )

        // 2. Rings, staggered so the burst reads as a wave rather than a single circle.
        for (ring in 0 until ringCount) {
            val ringProgress = ((progress - ring * 0.14f) / (1f - ring * 0.14f)).coerceIn(0f, 1f)
            if (ringProgress <= 0f || ringProgress >= 1f) continue
            val radius = size.minDimension * (0.06f + 0.42f * ringProgress)
            drawCircle(
                color = palette.primary.copy(alpha = 0.5f * (1f - ringProgress)),
                radius = radius,
                center = centre,
                style = Stroke(width = (size.minDimension * 0.006f).coerceAtLeast(1f)),
            )
        }

        // 3. Sparks: ballistic, with their own spin, so nothing repeats exactly.
        val gravity = size.minDimension * 0.55f
        val seconds = elapsed / 1000f
        for (spark in sparks) {
            val distance = spark.speed * size.minDimension * seconds
            val fall = gravity * seconds * seconds * 0.5f
            val x = centre.x + cos(spark.angle) * distance
            val y = centre.y + sin(spark.angle) * distance + fall
            val radius = spark.size * size.minDimension * fade
            if (radius <= 0.2f) continue
            if (reducedMotion) {
                drawCircle(color = spark.color.copy(alpha = 0.5f * fade), radius = radius, center = Offset(x, y))
                continue
            }
            rotate(degrees = spark.spin * seconds * 40f, pivot = Offset(x, y)) {
                if (spark.star) {
                    drawStar(Offset(x, y), radius, spark.color.copy(alpha = 0.9f * fade))
                } else {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.9f * fade),
                                spark.color.copy(alpha = 0.5f * fade),
                                Color.Transparent,
                            ),
                            center = Offset(x, y),
                            radius = radius * 2f,
                        ),
                        radius = radius * 2f,
                        center = Offset(x, y),
                    )
                }
            }
        }

        // 4. A last full-width shimmer for the biggest tiers, kept to the top of the layer
        // so it can never hide the board the player is still reading.
        if (tier >= 3 && !reducedMotion) {
            val band = Size(size.width, size.height * 0.18f)
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        palette.warning.copy(alpha = 0.20f * fade),
                        Color.Transparent,
                    ),
                    start = Offset(size.width * (shimmer - 0.3f), 0f),
                    end = Offset(size.width * (shimmer + 0.3f), band.height),
                ),
                topLeft = Offset.Zero,
                size = band,
            )
        }
    }
}

/** A four-point star, drawn as a path so it stays crisp at any size. */
private fun DrawScope.drawStar(centre: Offset, radius: Float, color: Color) {
    val path = Path()
    val inner = radius * 0.34f
    for (point in 0 until 8) {
        val angle = (point / 8f) * 2f * PI.toFloat() - PI.toFloat() / 2f
        val r = if (point % 2 == 0) radius else inner
        val x = centre.x + cos(angle) * r
        val y = centre.y + sin(angle) * r
        if (point == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color)
}

/** The sparks of one burst, seeded by the trigger so a replay looks the same. */
private fun sparksFor(trigger: Int, tier: Int): List<Spark> {
    val random = Random(trigger * 31 + tier * 977)
    val count = when (tier) {
        4 -> 18
        3 -> 14
        2 -> 10
        else -> 6
    }
    val palette = rampFor(tier)
    return List(count) { index ->
        val upward = random.nextFloat() * 1.6f + 0.2f
        Spark(
            angle = -PI.toFloat() / 2f + (upward - 0.8f) * 2.4f,
            speed = 0.35f + random.nextFloat() * 0.55f,
            size = 0.022f + random.nextFloat() * 0.030f,
            color = palette[index % palette.size],
            spin = (random.nextFloat() - 0.5f) * 240f,
            star = tier >= 2 && index % 2 == 0,
        )
    }
}

private fun rampFor(tier: Int): List<Color> = when (tier) {
    4 -> listOf(Color(0xFFFDE68A), Color(0xFF38BDF8), Color(0xFF8B5CF6), Color(0xFF6EE7B7))
    3 -> listOf(Color(0xFFFDE68A), Color(0xFFFBBF24), Color(0xFF38BDF8))
    2 -> listOf(Color(0xFFA5F3FC), Color(0xFF6EE7B7), Color(0xFF38BDF8))
    else -> listOf(Color(0xFFA5F3FC), Color(0xFFE0F2FE))
}
