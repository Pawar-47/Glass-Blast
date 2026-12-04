package com.glassblast.app.ui.glass

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.glassblast.app.R
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme

/**
 * The upgraded export's hero art: the crowned wordmark and the jewel cluster.
 *
 * Both are the approved photographic renders from the design, drawn with a blend rather than
 * cropped by hand: the emblem is painted with [BlendMode.Screen], which turns its pure black
 * backdrop into nothing over the violet canvas, and the cluster is masked with an offscreen
 * [BlendMode.DstIn] radial gradient so its own black edges fade into the aurora instead of
 * showing as a rectangle. That is the whole trick the export's CSS does with `mask-image`,
 * and it is why the art sits on the canvas rather than beside it.
 */

/**
 * The crowned "GLASS BLAST" wordmark, with its halo and the tagline between two rules.
 *
 * The halo breathes so the letters keep a lit edge against the aurora; with reduced motion it
 * holds one steady brightness rather than pulsing.
 */
@Composable
fun GlassEmblem3D(modifier: Modifier = Modifier) {
    val palette = GlassTheme.palette
    val emblem = ImageBitmap.imageResource(id = R.drawable.img_glass_blast_logo)
    val animate = !GlassTheme.reducedMotion
    val transition = rememberInfiniteTransition(label = "emblem_glow")
    val auraAlpha by transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.46f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "aura_alpha",
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // The halo, so the letters keep a lit edge over the aurora.
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x993B0764),
                            Color(0x4D9333EA).copy(alpha = if (animate) auraAlpha else 0.34f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.54f),
                        radius = size.width * 0.50f,
                    ),
                    radius = size.width * 0.50f,
                    center = Offset(size.width * 0.5f, size.height * 0.54f),
                )

                // The render itself: Screen blend turns its pure black into nothing.
                val aspect = emblem.width.toFloat() / emblem.height.toFloat()
                val drawW = size.width.toInt()
                val drawH = (drawW / aspect).toInt().coerceAtMost(size.height.toInt())
                val finalW = (drawH * aspect).toInt()
                val offX = ((size.width - finalW) / 2f).toInt()
                val offY = ((size.height - drawH) / 2f).toInt()
                drawImage(
                    image = emblem,
                    dstOffset = IntOffset(offX, offY),
                    dstSize = IntSize(finalW, drawH),
                    blendMode = BlendMode.Screen,
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
            modifier = Modifier.offset(y = (-6).dp),
        ) {
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(1.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(color = palette.onSurface.copy(alpha = 0.65f))
                }
            }
            Text(
                text = "Shape. Clear. Shatter.",
                style = GlassTheme.type.bodySmall,
                color = palette.onSurface,
            )
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(1.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(color = palette.onSurface.copy(alpha = 0.65f))
                }
            }
        }
    }
}

/**
 * The jewel cluster on its glowing pedestal, floating gently above the canvas.
 *
 * The bob is ±3dp over 2.8 s, which reads as a held breath rather than a bounce; with reduced
 * motion the cluster holds still. Its radial mask fades the render's own black surround into
 * the aurora, so the art has no visible edge.
 */
@Composable
fun FloatingJewelCluster3D(modifier: Modifier = Modifier) {
    val animate = !GlassTheme.reducedMotion
    val transition = rememberInfiniteTransition(label = "cluster_float")
    val bob by transition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "float_bob",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            // The box keeps its own size; the art bobs inside it, so no ancestor clips a block
            // off at its top edge.
            .height(196.dp),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_jewel_cluster),
            contentDescription = "Stacked translucent crystal blocks on a glowing purple stage",
            // The render keeps its own 1200:896 aspect: the export crops it, and cropping is what
            // cut the top blocks off, so the art is fitted instead of cropped.
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1200f / 896f)
                .offset(y = if (animate) bob.dp else 0.dp)
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.Black,
                                Color.Black.copy(alpha = 0.94f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.52f),
                            radius = size.width * 0.49f,
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                },
        )
    }
}
