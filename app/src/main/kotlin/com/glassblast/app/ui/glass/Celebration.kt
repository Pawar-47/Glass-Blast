package com.glassblast.app.ui.glass

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
 * The celebration layer: animated achievement art over a burst of glass sparks.
 *
 * The tier is the whole contract, and it is data: 1 for a clear worth noticing, 2 for a
 * multi-line or a short streak, 3 for a longer streak or a milestone, 4 for a level, a perfect
 * clear or a personal best. The tier decides the particle count, the number of rings, the
 * length of the burst and the size of the words, so a routine clear stays quick and a real
 * achievement fills the screen — and nothing here can throw a firework at every placement.
 *
 * The words are the point. The label used to be passed in and never drawn, so an achievement
 * was a silent burst of particles; it is now rendered as the artwork the brief asks for — the
 * display face at a tier-scaled size, filled with a jewel gradient, popped in with a small
 * overshoot and drifting up as it fades.
 *
 * Two honest limits: the overlay is placed by the screen between the board and the HUD, so it
 * never covers the cells the player is still reading, and with reduced motion the sparks are
 * dropped while the words stay, because the words are information.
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

    // The words run even under reduced motion, and even when a tier produced no sparks: the
    // achievement is the message, the particles are the decoration.
    LaunchedEffect(trigger) {
        if (trigger <= 0 || tier <= 0) return@LaunchedEffect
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
    val progress = ((clockNanos - startNanos) / 1_000_000f / duration).coerceIn(0f, 1f)
    if (progress >= 1f) return

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (enabled && sparks.isNotEmpty()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawBurst(
                    progress = progress,
                    tier = tier,
                    sparks = sparks,
                    shimmer = shimmer,
                    accent = palette.warning,
                    ring = palette.primary,
                    reducedMotion = reducedMotion,
                )
            }
        }

        if (label.isNotEmpty()) {
            // A small overshoot on the way in, then a settle: the shape of a sticker being
            // slapped on rather than a caption fading in.
            val pop = when {
                progress < 0.16f -> 0.50f + 0.50f * (progress / 0.16f)
                progress < 0.30f -> 1f + 0.12f * (1f - (progress - 0.16f) / 0.14f)
                else -> 1f
            }
            val fade = when {
                progress < 0.66f -> 1f
                else -> 1f - (progress - 0.66f) / 0.34f
            }.coerceIn(0f, 1f)
            val wordSize = when (tier) {
                4 -> 62.sp
                3 -> 52.sp
                2 -> 44.sp
                else -> 36.sp
            }
            val wordStyle = GlassTheme.type.headline.copy(
                fontSize = wordSize,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
            )
            val lift = -progress * 30f

            // Three copies, in the order an arcade announcement is built: a soft glow in the
            // tier's own colour behind, a dark shelf beneath for depth, and the gradient face
            // on top. One Text would read as a label; the stack reads as an object.
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = label,
                    style = wordStyle,
                    color = tierRamp(tier).first().copy(alpha = 0.34f * fade),
                    maxLines = 1,
                    modifier = Modifier.graphicsLayer {
                        scaleX = pop * 1.08f
                        scaleY = pop * 1.14f
                        alpha = fade
                        rotationZ = -3f
                        translationY = lift
                    },
                )
                Text(
                    text = label,
                    style = wordStyle,
                    color = tierShelf(tier).copy(alpha = fade),
                    maxLines = 1,
                    modifier = Modifier.graphicsLayer {
                        scaleX = pop
                        scaleY = pop
                        alpha = fade
                        rotationZ = -3f
                        translationY = lift + 6.dp.toPx()
                    },
                )
                Text(
                    text = label,
                    style = wordStyle.copy(brush = Brush.verticalGradient(tierRamp(tier))),
                    maxLines = 1,
                    modifier = Modifier.graphicsLayer {
                        scaleX = pop
                        scaleY = pop
                        alpha = fade
                        rotationZ = -3f
                        translationY = lift
                    },
                )
            }
        }
    }
}

/** The burst itself, kept as one drawing pass so the overlay stays a single Canvas. */
private fun DrawScope.drawBurst(
    progress: Float,
    tier: Int,
    sparks: List<Spark>,
    shimmer: Float,
    accent: Color,
    ring: Color,
    reducedMotion: Boolean,
) {
    val fade = (1f - progress).coerceIn(0f, 1f)
    val centre = Offset(size.width / 2f, size.height * 0.52f)
    val ringCount = when (tier) {
        4 -> 3
        3 -> 2
        else -> 1
    }

    // 1. The bloom: one soft glow that opens and dies with the burst.
    val bloom = size.minDimension * (0.12f + 0.5f * progress)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(accent.copy(alpha = 0.24f * fade), Color.Transparent),
            center = centre,
            radius = bloom,
        ),
        radius = bloom,
        center = centre,
    )

    // 2. Rings, staggered so the burst reads as a wave rather than a single circle.
    for (index in 0 until ringCount) {
        val ringProgress =
            ((progress - index * 0.14f) / (1f - index * 0.14f)).coerceIn(0f, 1f)
        if (ringProgress <= 0f || ringProgress >= 1f) continue
        val radius = size.minDimension * (0.06f + 0.42f * ringProgress)
        drawCircle(
            color = ring.copy(alpha = 0.5f * (1f - ringProgress)),
            radius = radius,
            center = centre,
            style = Stroke(width = (size.minDimension * 0.006f).coerceAtLeast(1f)),
        )
    }

    // 3. Sparks: ballistic, with their own spin, so nothing repeats exactly.
    val gravity = size.minDimension * 0.55f
    val seconds = progress * when (tier) {
        4 -> 1.5f
        3 -> 1.2f
        2 -> 0.9f
        else -> 0.65f
    }
    for (spark in sparks) {
        val distance = spark.speed * size.minDimension * seconds
        val fall = gravity * seconds * seconds * 0.5f
        val x = centre.x + cos(spark.angle) * distance
        val y = centre.y + sin(spark.angle) * distance + fall
        val radius = spark.size * size.minDimension * fade
        if (radius <= 0.2f) continue
        if (reducedMotion) {
            drawCircle(
                color = spark.color.copy(alpha = 0.5f * fade),
                radius = radius,
                center = Offset(x, y),
            )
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
                    accent.copy(alpha = 0.20f * fade),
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
        4 -> 34
        3 -> 24
        2 -> 16
        else -> 10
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

/** The fill of the achievement words: warm gold for the big tiers, jewel tones below. */
private fun tierRamp(tier: Int): List<Color> = when (tier) {
    4 -> listOf(Color(0xFFFFFDE7), Color(0xFFFDE047), Color(0xFFF59E0B), Color(0xFFDC6803))
    3 -> listOf(Color(0xFFFFF9C4), Color(0xFFFBBF24), Color(0xFFF472B6))
    2 -> listOf(Color(0xFFE0F7FF), Color(0xFF38BDF8), Color(0xFF818CF8))
    else -> listOf(Color(0xFFF5EEFF), Color(0xFFA5F3FC))
}

/** The shelf under the words: the dark edge that turns a gradient into a 3D letter face. */
private fun tierShelf(tier: Int): Color = when (tier) {
    4, 3 -> Color(0xFF7C2D12)
    2 -> Color(0xFF1E3A8A)
    else -> Color(0xFF312E81)
}
