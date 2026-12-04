package com.glassblast.app.ui.glass

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.dp
import com.glassblast.app.R
import com.glassblast.app.ui.theme.GlassMotion
import com.glassblast.app.ui.theme.GlassTheme
import kotlinx.coroutines.delay

/**
 * The splash screen.
 *
 * Android already painted this exact composition before the first frame, from
 * `res/drawable/splash_background.xml`: the same canvas ramp, the same violet pool and the same
 * glass cluster at the same size. This draws it again in Compose so the hand-over is invisible
 * rather than a flash — **the blank screen the review saw was the absence of that window
 * background, not a missing splash**.
 *
 * It is shown once, for [HoldMs], and is skipped entirely when a game is already waiting to be
 * resumed, so a player returning to a live board never has to sit through it. It fades rather than
 * cuts, over the design system's own exit duration, and it draws nothing that moves except a light
 * sweep: a splash is not a place for particles.
 */
@Composable
fun SplashOverlay(
    /** False when the app opens into a live game: the splash has nothing to announce. */
    enabled: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showing by remember { mutableStateOf(enabled) }
    val alpha by animateFloatAsState(
        targetValue = if (showing) 1f else 0f,
        animationSpec = if (showing) {
            snap()
        } else {
            tween(GlassMotion.SurfaceExitMs, easing = FastOutSlowInEasing)
        },
        label = "splash-alpha",
    )

    LaunchedEffect(Unit) {
        if (!enabled) {
            onFinished()
            return@LaunchedEffect
        }
        delay(HoldMs)
        showing = false
        delay(GlassMotion.SurfaceExitMs.toLong())
        onFinished()
    }

    if (!enabled || (!showing && alpha <= 0.01f)) return

    val palette = GlassTheme.palette
    val cluster = ImageBitmap.imageResource(id = R.drawable.ic_launcher_foreground)
    // Read during composition: a @Composable getter cannot be read inside the draw lambda.
    val reducedMotion = GlassTheme.reducedMotion
    val sheen = rememberAmbientSheen(animate = !reducedMotion)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.primaryContainer, palette.surface)))
            .graphicsLayer { this.alpha = alpha },
        contentAlignment = Alignment.Center,
    ) {
        // The violet pool across the middle, drawn from the palette rather than a second image.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centre = Offset(size.width * 0.5f, size.height * 0.5f)
            val reach = size.maxDimension * 0.62f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.primary.copy(alpha = 0.34f),
                        palette.primary.copy(alpha = 0.12f),
                        Color.Transparent,
                    ),
                    center = centre,
                    radius = reach,
                ),
                radius = reach,
                center = centre,
            )
            // A slow light sweep across the cluster: the one motion a splash earns.
            if (!reducedMotion) {
                val band = size.width * 0.55f
                val x = -band + (size.width + band * 2f) * sheen
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.10f),
                            Color.Transparent,
                        ),
                        start = Offset(x, 0f),
                        end = Offset(x + band, size.height),
                    ),
                )
            }
        }

        Image(
            bitmap = cluster,
            contentDescription = "Glass Blast",
            modifier = Modifier.size(176.dp),
        )
    }
}

/** How long the splash holds before it fades: long enough to read, short enough to forgive. */
private const val HoldMs = 700L

/**
 * Draws a Compose splash over the application root and reports when it is done.
 *
 * The splash sits *above* the whole tree rather than replacing it, so the home screen is already
 * composed and laid out underneath when the splash fades: the transition is a fade of one layer, not
 * a jump between two screens, and it can never appear twice or freeze halfway.
 */
@Composable
fun SplashHost(
    enabled: Boolean,
    content: @Composable () -> Unit,
) {
    var finished by remember { mutableStateOf(!enabled) }
    Box(modifier = Modifier.fillMaxSize()) {
        content()
        SplashOverlay(enabled = !finished, onFinished = { finished = true })
    }
}
