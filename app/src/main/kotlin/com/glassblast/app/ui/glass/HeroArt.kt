package com.glassblast.app.ui.glass

import android.graphics.Bitmap
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.glassblast.app.R
import com.glassblast.app.ui.theme.GlassTheme

/**
 * The home screen's hero: the crowned wordmark over the jewel cluster, as one picture.
 *
 * Both are photographic renders drawn on black. The previous version tried to hide that with
 * `BlendMode.Screen`, which cannot work: a blend mode composites against whatever is already
 * in the layer, and a Canvas draws into its own transparent layer, so screening black against
 * nothing leaves black. The wordmark therefore arrived as a black rectangle, and the `DstIn`
 * fade meant to soften it composited against the window instead of the art, which is what drew
 * the black band across it. Neither was a styling problem; both were the wrong tool.
 *
 * The right tool is a real alpha channel, which a JPEG does not carry and no blend mode
 * invents. [cutOutFromBlack] recovers one: the render was composited onto pure black, so a
 * pixel's luminance *is* its coverage, and dividing the colour by that coverage gives the
 * original tint back. The result is a bitmap with genuine transparency and clean edges,
 * composited normally over any canvas, in either theme, at any scroll position.
 */
@Composable
fun GlassHeroComposition(modifier: Modifier = Modifier) {
    val palette = GlassTheme.palette
    val animate = !GlassTheme.reducedMotion
    val wordmark = rememberCutOut(R.drawable.img_glass_blast_logo)

    val transition = rememberInfiniteTransition(label = "hero_float")
    val bob by transition.animateFloat(
        initialValue = 3f,
        targetValue = -3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "float_bob",
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // --- the wordmark, on its own light --------------------------------------
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(146.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centre = Offset(size.width * 0.5f, size.height * 0.56f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.secondary.copy(alpha = 0.30f),
                            palette.primary.copy(alpha = 0.16f),
                            Color.Transparent,
                        ),
                        center = centre,
                        radius = size.width * 0.46f,
                    ),
                    radius = size.width * 0.46f,
                    center = centre,
                )
            }
            Image(
                bitmap = wordmark,
                contentDescription = "Glass Blast",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp),
            )
        }

        // --- the cluster, tucked under the wordmark so the two read as one -------
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .offset(y = (-18).dp),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_jewel_cluster),
                contentDescription = "Stacked translucent crystal blocks on a glowing stage",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .height(150.dp)
                    // The art keeps its own 1200:896 aspect, so nothing is cropped and the
                    // mask below is computed over the render's bounds rather than a box's.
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
}

/** The cut-out wordmark, computed once and kept for the lifetime of the composition. */
@Composable
private fun rememberCutOut(resId: Int): ImageBitmap {
    val loaded = ImageBitmap.imageResource(id = resId)
    return remember(resId) { loaded.cutOutFromBlack() }
}

/**
 * Recovers a real alpha channel from an image composited onto pure black.
 *
 * Coverage is the pixel's luminance, smoothed so the ramp between glass and void is not a
 * staircase, and the colour is un-premultiplied by that coverage so a bright edge keeps its
 * tint instead of washing to white. Pure black becomes fully transparent, a lit pane stays
 * fully opaque, and everything between — the render's own soft shadow — becomes a genuine
 * gradient rather than a black rectangle.
 */
private fun ImageBitmap.cutOutFromBlack(): ImageBitmap {
    val w = width
    val h = height
    if (w <= 0 || h <= 0) return this
    val source = toPixelMap()
    val out = IntArray(w * h)
    for (y in 0 until h) {
        for (x in 0 until w) {
            val pixel = source[x, y]
            val luma = 0.2126f * pixel.red + 0.7152f * pixel.green + 0.0722f * pixel.blue
            // 5.5% is the render's black floor; a pixel is fully part of the artwork by 20.5%.
            // JPEG noise lives under the floor and disappears with it.
            val raw = ((luma - 0.055f) / 0.150f).coerceIn(0f, 1f)
            val coverage = raw * raw * (3f - 2f * raw)
            val alpha = (coverage * 255f).toInt()
            out[y * w + x] = if (alpha <= 0) {
                0
            } else {
                val scale = 1f / coverage
                val r = (pixel.red * scale).coerceIn(0f, 1f) * 255f
                val g = (pixel.green * scale).coerceIn(0f, 1f) * 255f
                val b = (pixel.blue * scale).coerceIn(0f, 1f) * 255f
                (alpha shl 24) or (r.toInt() shl 16) or (g.toInt() shl 8) or b.toInt()
            }
        }
    }
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    bitmap.setPixels(out, 0, w, 0, 0, w, h)
    return bitmap.asImageBitmap()
}
