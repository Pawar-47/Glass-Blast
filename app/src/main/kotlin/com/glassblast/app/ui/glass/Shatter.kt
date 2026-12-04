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
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import com.glassblast.app.ui.theme.GlassFamily
import com.glassblast.app.ui.theme.glassFamilyOf
import com.glassblast.engine.glass.GlassColor
import com.glassblast.engine.rules.ShatteredCell
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Irregular glass fragments.
 *
 * A cleared block does not become dust. It becomes *shards*: asymmetric polygons that keep
 * the family's tint, catch a bright edge, and tumble away from the impact point at
 * different speeds. Each shard is a radial wedge with a jittered rim, which is what an
 * actual impact fracture looks like — long splinters radiating from the strike.
 */
data class GlassShard(
    /** Local unit-space polygon, coordinates in 0..1 of the cell. */
    val points: List<Offset>,
    /** Direction and speed, in cells per second. */
    val velocity: Offset,
    /** Degrees per second. */
    val spin: Float,
    /** 0..1 — larger shards are heavier, fly less far, fade later. */
    val weight: Float,
)

object FractureFactory {

    /**
     * Builds a fracture pattern with a seed, so the same clear always shatters the same way
     * while two different clears never look identical.
     */
    fun pattern(seed: Int, shardCount: Int): List<GlassShard> {
        val random = Random(seed)
        val count = shardCount.coerceIn(4, 18)
        val centre = Offset(0.42f + random.nextFloat() * 0.16f, 0.40f + random.nextFloat() * 0.18f)

        // Rim points around the cell, with uneven angular spacing: no two shards match.
        val rim = ArrayList<Pair<Float, Float>>(count + 1)
        var angle = random.nextFloat() * 6.2832f
        for (i in 0..count) {
            val step = (6.2832f / count) * (0.55f + random.nextFloat() * 0.9f)
            angle += step
            val radius = 0.62f + random.nextFloat() * 0.6f
            rim.add(angle to radius)
        }

        return List(count) { index ->
            val (outerStart, radiusStart) = rim[index]
            val (outerEnd, radiusEnd) = rim[index + 1]
            val mid = (outerStart + outerEnd) / 2f
            val midRadius = (radiusStart + radiusEnd) / 2f * (0.78f + random.nextFloat() * 0.3f)

            val points = listOf(
                centre,
                Offset(
                    (centre.x + cos(outerStart) * radiusStart).coerceIn(-0.4f, 1.4f),
                    (centre.y + sin(outerStart) * radiusStart).coerceIn(-0.4f, 1.4f),
                ),
                Offset(
                    (centre.x + cos(mid) * midRadius).coerceIn(-0.4f, 1.4f),
                    (centre.y + sin(mid) * midRadius).coerceIn(-0.4f, 1.4f),
                ),
                Offset(
                    (centre.x + cos(outerEnd) * radiusEnd).coerceIn(-0.4f, 1.4f),
                    (centre.y + sin(outerEnd) * radiusEnd).coerceIn(-0.4f, 1.4f),
                ),
            )

            val direction = mid + (random.nextFloat() - 0.5f) * 0.5f
            val speed = 1.6f + random.nextFloat() * 2.4f
            GlassShard(
                points = points,
                velocity = Offset(cos(direction) * speed, sin(direction) * speed - 0.6f),
                spin = (random.nextFloat() - 0.5f) * 520f,
                weight = 0.35f + random.nextFloat() * 0.65f,
            )
        }
    }
}

/** Quality tiers, chosen from device capability rather than guessed at runtime. */
enum class ShatterQuality(val shardsPerCell: Int, val allowsSpin: Boolean) {
    LOW(4, false),
    MEDIUM(7, true),
    HIGH(10, true),
}

private data class Burst(
    val cell: ShatteredCell,
    val startedAtNanos: Long,
    val family: GlassFamily,
    val shards: List<GlassShard>,
    /** How long this burst lives: a routine clear is quick, an achievement rings on. */
    val durationMs: Float,
    /** 0..1 from the achievement tier: decides the flash, the glints and the spread. */
    val intensity: Float,
)

/**
 * The shatter layer.
 *
 * Kept as its own Canvas above the board so fragment animations never recompose the board
 * itself — the frame loop only invalidates this one draw phase. Fragments are generated
 * once per burst, not per frame, and nothing allocates inside the loop.
 *
 * [boost] is the achievement intensity, 0..1, and it is what makes a two-row clear feel
 * different from a single one: it adds shards (up to the pattern's own ceiling), lengthens the
 * burst, brightens the impact flash and adds catchlight glints. It never changes the board, the
 * cells cleared, or the timing of the move — only what the break looks like.
 */
@Composable
fun GlassShatterOverlay(
    cells: List<ShatteredCell>,
    trigger: Int,
    boardSize: Int,
    cellPx: Float,
    gapPx: Float,
    quality: ShatterQuality,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    boost: Float = 0f,
) {
    val bursts = remember { mutableStateListOf<Burst>() }
    var clockNanos by remember { mutableFloatStateOf(0f) }
    val intensity = boost.coerceIn(0f, 1f)

    LaunchedEffect(trigger) {
        if (!enabled) return@LaunchedEffect
        if (cells.isEmpty()) return@LaunchedEffect
        val now = System.nanoTime()
        val darkFamilies = HashMap<GlassColor, GlassFamily>()
        val shardsPerCell = (quality.shardsPerCell * (1f + intensity * 1.2f))
            .toInt()
            .coerceAtLeast(4)
        cells.forEachIndexed { index, cell ->
            val family = darkFamilies.getOrPut(cell.cell.color) {
                glassFamilyOf(cell.cell.color, false)
            }
            bursts.add(
                Burst(
                    cell = cell,
                    startedAtNanos = now + index * 6_000_000L,
                    family = family,
                    shards = FractureFactory.pattern(
                        seed = (cell.coord.x * 73 + cell.coord.y * 137 + trigger),
                        shardCount = shardsPerCell,
                    ),
                    durationMs = DURATION_MS * (1f + intensity * 0.45f),
                    intensity = intensity,
                ),
            )
        }
    }

    LaunchedEffect(bursts.size) {
        if (bursts.isEmpty()) return@LaunchedEffect
        while (bursts.isNotEmpty()) {
            withFrameNanos { frame ->
                clockNanos = frame.toFloat()
            }
            val now = System.nanoTime()
            bursts.removeAll { burst ->
                (now - burst.startedAtNanos) > (burst.durationMs * 1_000_000L).toLong()
            }
        }
    }

    Canvas(modifier = modifier) {
        if (bursts.isEmpty()) return@Canvas
        val now = System.nanoTime()
        for (burst in bursts.toList()) {
            val elapsed = (now - burst.startedAtNanos).toFloat() / 1_000_000f
            if (elapsed < 0f) continue
            val progress = (elapsed / burst.durationMs).coerceIn(0f, 1f)
            val fade = when {
                progress < 0.55f -> 1f
                else -> 1f - ((progress - 0.55f) / 0.45f).coerceIn(0f, 1f)
            }
            val originX = burst.cell.coord.x * (cellPx + gapPx)
            val originY = burst.cell.coord.y * (cellPx + gapPx)
            val seconds = elapsed / 1000f
            val centre = Offset(originX + cellPx / 2f, originY + cellPx / 2f)

            // The impact flash: a short, bright bloom in the cell's own colour, gone in a
            // fifth of the burst. This is the "light burst" of a break rather than dust.
            val flash = (1f - progress / 0.22f).coerceIn(0f, 1f)
            if (flash > 0f) {
                val reach = cellPx * (0.75f + burst.intensity * 0.85f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.85f * flash),
                            burst.family.base.copy(alpha = 0.45f * flash),
                            Color.Transparent,
                        ),
                        center = centre,
                        radius = reach,
                    ),
                    radius = reach,
                    center = centre,
                )
            }

            for (shard in burst.shards) {
                val drag = 1f - progress * 0.45f
                val spread = 1f + burst.intensity * 0.45f
                val dx = shard.velocity.x * seconds * cellPx * drag * spread
                val dy =
                    (shard.velocity.y * seconds * spread + 1.6f * seconds * seconds) * cellPx * drag
                val pivot = Offset(originX + cellPx / 2f, originY + cellPx / 2f)

                rotate(
                    degrees = if (quality.allowsSpin) shard.spin * seconds else 0f,
                    pivot = pivot,
                ) {
                    scale(scale = 1f + progress * 0.18f * (1f - shard.weight), pivot = pivot) {
                        drawShard(
                            shard = shard,
                            topLeft = Offset(originX + dx, originY + dy),
                            cellPx = cellPx,
                            family = burst.family,
                            alpha = fade,
                        )
                        // A catchlight glint rides each heavy shard: the glint is what the eye
                        // reads as glass catching light as it tumbles.
                        if (burst.intensity > 0.25f && shard.weight > 0.55f) {
                            val glint = cellPx * 0.05f * fade
                            if (glint > 0.3f) {
                                val gx = originX + dx + shard.points[1].x * cellPx
                                val gy = originY + dy + shard.points[1].y * cellPx
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.9f * fade),
                                    radius = glint,
                                    center = Offset(gx, gy),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawShard(
    shard: GlassShard,
    topLeft: Offset,
    cellPx: Float,
    family: GlassFamily,
    alpha: Float,
) {
    val path = Path()
    shard.points.forEachIndexed { index, point ->
        val x = topLeft.x + point.x * cellPx
        val y = topLeft.y + point.y * cellPx
        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()

    // Body, with the same base-to-deep grading as the intact block.
    drawPath(
        path = path,
        color = family.base.copy(alpha = 0.72f * alpha),
    )
    // Bright catch-light along the shard's edge: what makes it read as glass, not paper.
    drawPath(
        path = path,
        color = Color.White.copy(alpha = 0.55f * alpha),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = cellPx * 0.03f),
    )
    // One internal sliver of the deep tone for thickness.
    drawPath(
        path = path,
        color = family.deep.copy(alpha = 0.30f * alpha),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = cellPx * 0.012f),
    )
}

/**
 * A slow, low-amplitude sheen used behind the home-screen emblem and on empty board wells.
 * Reduced-motion callers pass [animate] = false and get a static gradient instead.
 */
@Composable
fun rememberAmbientSheen(animate: Boolean): Float {
    if (!animate) return 0.5f
    val transition = rememberInfiniteTransition(label = "ambient-sheen")
    val value by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = LinearEasing),
        ),
        label = "ambient-sheen-value",
    )
    return value
}

private const val DURATION_MS = 420f

/** Board-cell geometry shared by the board, the preview and the shatter layer. */
data class BoardGeometry(val cellPx: Float, val gapPx: Float, val boardSize: Int) {
    fun originOf(x: Int, y: Int): Offset =
        Offset(x * (cellPx + gapPx), y * (cellPx + gapPx))

    fun centreOf(x: Int, y: Int): Offset =
        Offset(
            x * (cellPx + gapPx) + cellPx / 2f,
            y * (cellPx + gapPx) + cellPx / 2f,
        )

    fun sizePx(): Size = Size(cellPx, cellPx)
}
