package com.glassblast.app.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassblast.app.R
import com.glassblast.app.ui.theme.GlassMotion
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.glassFamilyOf
import com.glassblast.engine.glass.GlassColor
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * The splash screen.
 *
 * **The crash it fixes** was `ClassCastException: VectorDrawable cannot be cast to
 * BitmapDrawable` at `ImageBitmap.imageResource`. `ic_launcher_foreground` is a `<vector>`, and
 * `ImageBitmap.imageResource` decodes an `android.graphics.Bitmap` — it can only load a PNG or a
 * JPEG — so asking it for the vector threw on the main thread and the app died the moment the
 * splash appeared. The logo is drawn through `painterResource`, which returns a `VectorPainter`
 * and is the correct painter for a vector, so the real asset is kept with no cast that cannot
 * hold.
 *
 * The composition is drawn in code at the phone's own resolution: a deep violet ramp, the bloom
 * and three light pools, a drifting aurora ribbon, nine floating glass blocks of the game's own
 * material, a light sweep, the launcher's own vector cluster, a two-tone wordmark and a sticker
 * tagline. The window background in `splash_background.xml` paints the same ramp, pool and cluster
 * at the same size and centre, so the hand-over from the launch frame has nothing to cut between.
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
            tween(0)
        } else {
            tween(GlassMotion.SurfaceExitMs, easing = FastOutSlowInEasing)
        },
        label = "splash-alpha",
    )
    val entrance = remember { Animatable(0f) }
    // Read during composition: a @Composable getter cannot be read inside the draw lambda.
    val reducedMotion = GlassTheme.reducedMotion
    val sheen = rememberAmbientSheen(animate = !reducedMotion)
    val families = remember { SplashBlocks.map { glassFamilyOf(it.color, dark = true) } }
    val logo = painterResource(id = R.drawable.ic_launcher_foreground)

    LaunchedEffect(Unit) {
        if (!enabled) {
            onFinished()
            return@LaunchedEffect
        }
        if (reducedMotion) {
            entrance.snapTo(1f)
        } else {
            entrance.animateTo(1f, tween(EntranceMs, easing = FastOutSlowInEasing))
        }
        delay(HoldMs)
        showing = false
        delay(GlassMotion.SurfaceExitMs.toLong())
        onFinished()
    }

    if (!enabled || (!showing && alpha <= 0.01f)) return

    // The brand arrives in three beats off one clock: the halo blooms under the logo, then the
    // wordmark and the tagline rise into place.
    val reveal = entrance.value
    val logoIn = (reveal * 1.5f).coerceIn(0f, 1f)
    val wordIn = ((reveal - 0.24f) / 0.76f).coerceIn(0f, 1f)
    val tagIn = ((reveal - 0.44f) / 0.56f).coerceIn(0f, 1f)
    val driftPhase = if (reducedMotion) 0f else sheen

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(RampTop, RampMiddle, RampBottom)))
            .graphicsLayer { this.alpha = alpha },
    ) {
        // The atmosphere: the launch frame's own pool, the corner lights, a ribbon, the game's
        // glass in the air, the sparks off it, and one slow sweep. All of it is drawn from the
        // brand's own tints rather than a second bitmap, so the splash carries no asset but the logo.
        Canvas(modifier = Modifier.fillMaxSize()) {
            // 1. The violet bloom across the middle, the same one the launch frame draws.
            val bloomCentre = Offset(size.width * 0.5f, size.height * 0.5f)
            val bloomReach = size.width * 0.62f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        BrandViolet.copy(alpha = 0.35f),
                        BrandViolet.copy(alpha = 0.12f),
                        Color.Transparent,
                    ),
                    center = bloomCentre,
                    radius = bloomReach,
                ),
                radius = bloomReach,
                center = bloomCentre,
            )

            // 2. The corner pools: the canvas is lit from more than one place.
            for (pool in SplashPools) {
                val poolCentre = Offset(size.width * pool.x, size.height * pool.y)
                val poolReach = size.minDimension * pool.reach
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(pool.tint.copy(alpha = pool.alpha), Color.Transparent),
                        center = poolCentre,
                        radius = poolReach,
                    ),
                    radius = poolReach,
                    center = poolCentre,
                )
            }

            // 3. The aurora ribbon: one long band of brand light crossing behind the cluster.
            rotate(degrees = -16f, pivot = Offset(size.width * 0.5f, size.height * 0.34f)) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            BrandIris.copy(alpha = 0.18f * reveal),
                            BrandLilac.copy(alpha = 0.12f * reveal),
                            Color.Transparent,
                        ),
                    ),
                    topLeft = Offset(-size.width * 0.05f, size.height * 0.22f),
                    size = Size(size.width * 1.1f, size.height * 0.18f),
                    cornerRadius = CornerRadius(size.height * 0.09f),
                )
            }

            // 4. Nine blocks of the game's own material, floating up through the light.
            for (index in SplashBlocks.indices) {
                val block = SplashBlocks[index]
                val drift = (driftPhase + block.phase) % 1f
                val y = (block.y - drift * block.drift + 1f) % 1f
                // Fade at both ends of the travel, so a block never pops in or out.
                val lift = sin(min(y, 1f - y) * PI).toFloat().coerceIn(0f, 1f)
                val edge = size.minDimension * block.edge
                val topLeft = Offset(size.width * block.x - edge / 2f, size.height * y - edge / 2f)
                rotate(
                    degrees = block.rotation + driftPhase * 16f,
                    pivot = Offset(topLeft.x + edge / 2f, topLeft.y + edge / 2f),
                ) {
                    drawGlassCell(
                        topLeft = topLeft,
                        size = Size(edge, edge),
                        radius = edge * 0.26f,
                        family = families[index],
                        alpha = block.alpha * reveal * lift,
                        showFacet = false,
                    )
                }
            }

            // 5. The sparks: the light that comes off the glass, in step with the sheen.
            for (spark in SplashSparks) {
                val twinkle = (sin(((spark.phase + driftPhase) % 1f) * 2f * PI) + 1.0) / 2.0
                drawCircle(
                    color = BrandInk.copy(alpha = 0.5f * twinkle.toFloat() * reveal),
                    radius = size.minDimension * spark.radius,
                    center = Offset(size.width * spark.x, size.height * spark.y),
                )
            }

            // 6. The light sweep: the one motion a splash earns, and the first to go.
            if (!reducedMotion) {
                val band = size.width * 0.55f
                val x = -band + (size.width + band * 2f) * sheen
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.09f),
                            Color.Transparent,
                        ),
                        start = Offset(x, 0f),
                        end = Offset(x + band, size.height),
                    ),
                )
            }
        }

        // The brand block sits over the atmosphere, anchored on the logo the launch frame drew.
        SplashBrand(
            logo = logo,
            logoIn = logoIn,
            wordIn = wordIn,
            tagIn = tagIn,
        )
    }
}

/**
 * The brand block: the launcher's own cluster, the wordmark and the tagline.
 *
 * The logo is the launch frame's cluster at the frame's own size *and* its own centre, so it
 * never moves: a block that was merely centred as a whole would lift the logo by half the
 * height of the words beneath it the moment they appeared. The extra height therefore hangs
 * below the logo, and only the halo, the wordmark and the tagline arrive.
 */
@Composable
private fun SplashBrand(
    logo: Painter,
    /** 0..1: the halo's bloom, which is the one arrival that surrounds the fixed logo. */
    logoIn: Float,
    wordIn: Float,
    tagIn: Float,
) {
    // Sized to fit the narrowest phone this game supports on one line, with the letter-spacing
    // the wordmark needs to read as an engraved mark rather than as two words of body text.
    val wordmarkStyle = GlassTheme.type.display.copy(
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = 3.sp,
        fontWeight = FontWeight.Bold,
    )
    val taglineStyle = GlassTheme.type.labelSmall.copy(
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 2.4.sp,
        fontWeight = FontWeight.Medium,
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val topPad = ((maxHeight - LogoSize) / 2).coerceAtLeast(0.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = topPad, start = GlassSpacing.xl, end = GlassSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // The launcher's own three-block cluster, on its halo — the real logo, not a redraw.
            Box(modifier = Modifier.size(LogoSize), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val halo = size.minDimension * 0.78f
                    val haloCentre = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                BrandIris.copy(alpha = 0.34f * logoIn),
                                BrandViolet.copy(alpha = 0.12f * logoIn),
                                Color.Transparent,
                            ),
                            center = haloCentre,
                            radius = halo,
                        ),
                        radius = halo,
                        center = haloCentre,
                    )
                }
                Image(
                    painter = logo,
                    // The wordmark beneath already says the name: naming the art as well would
                    // read "Glass Blast" twice to a screen reader.
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    // The launch frame drew this cluster at this exact size, so it does not move:
                    // the halo blooms and the words rise instead, and the hand-over is a fade only.
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // The wordmark: two tones of one name on one baseline.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.graphicsLayer {
                    this.alpha = wordIn
                    translationY = (1f - wordIn) * 10.dp.toPx()
                },
            ) {
                Text(text = "GLASS", style = wordmarkStyle, color = BrandInk)
                Spacer(modifier = Modifier.width(GlassSpacing.sm))
                Text(text = "BLAST", style = wordmarkStyle, color = BrandLilac)
            }

            // The tagline, between two hairlines.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(top = GlassSpacing.md)
                    .graphicsLayer {
                        this.alpha = tagIn
                        translationY = (1f - tagIn) * 8.dp.toPx()
                    },
            ) {
                SplashRule()
                Text(
                    text = "SHAPE · CLEAR · SHATTER",
                    style = taglineStyle,
                    color = BrandInk.copy(alpha = 0.72f),
                    modifier = Modifier.padding(horizontal = GlassSpacing.md),
                )
                SplashRule()
            }
        }
    }
}

/** How long the splash holds once the brand has arrived: long enough to read, short to forgive. */
private const val HoldMs = 850L

/** How long the brand takes to arrive: the halo blooms, then the words rise, off one clock. */
private const val EntranceMs = 520

/** The logo, at the size the launch frame draws the launcher's own cluster. */
private val LogoSize = 188.dp

/**
 * The launch frame's own ramp, transcribed from `res/drawable/splash_background.xml`.
 *
 * The splash is the one screen that is the night canvas in either theme: Android draws the window
 * background before Compose's first frame, so the two have to be the same three colours or the
 * hand-over flashes. The brand tints are fixed for the same reason — the canvas under them is.
 */
private val RampTop = Color(0xFF3B1C7A)
private val RampMiddle = Color(0xFF1C0E3C)
private val RampBottom = Color(0xFF13072B)
private val BrandViolet = Color(0xFF7C3AED)
private val BrandIris = Color(0xFFA855F7)
private val BrandLilac = Color(0xFFC084FC)
private val BrandInk = Color(0xFFF5F3FF)

/** One light pool of the canvas: a place, a colour, a reach and a strength. */
private data class SplashPool(
    /** Centre, as a fraction of the canvas. */
    val x: Float,
    val y: Float,
    /** Reach, as a fraction of the canvas' narrow side. */
    val reach: Float,
    val tint: Color,
    val alpha: Float,
)

private val SplashPools = listOf(
    SplashPool(0.12f, 0.16f, 0.58f, BrandIris, 0.18f),
    SplashPool(0.90f, 0.30f, 0.44f, BrandLilac, 0.14f),
    SplashPool(0.50f, 0.94f, 0.62f, BrandViolet, 0.16f),
)

/** One block of the game's own material, floating up through the light. */
private data class SplashBlock(
    /** Resting place, as a fraction of the canvas. */
    val x: Float,
    val y: Float,
    /** Edge, as a fraction of the canvas' narrow side. */
    val edge: Float,
    val rotation: Float,
    val alpha: Float,
    /** Where in the drift cycle it starts, so nine blocks never move as one. */
    val phase: Float,
    /** How far it travels over one cycle. */
    val drift: Float,
    val color: GlassColor,
)

private val SplashBlocks = listOf(
    SplashBlock(0.12f, 0.24f, 0.10f, -18f, 0.62f, 0.00f, 0.05f, GlassColor.SAPPHIRE),
    SplashBlock(0.87f, 0.18f, 0.08f, 14f, 0.55f, 0.35f, 0.04f, GlassColor.AMETHYST),
    SplashBlock(0.24f, 0.68f, 0.07f, -9f, 0.48f, 0.62f, 0.06f, GlassColor.CYAN),
    SplashBlock(0.78f, 0.72f, 0.09f, 22f, 0.52f, 0.18f, 0.05f, GlassColor.RUBY),
    SplashBlock(0.53f, 0.12f, 0.06f, 8f, 0.42f, 0.81f, 0.04f, GlassColor.EMERALD),
    SplashBlock(0.09f, 0.47f, 0.05f, -26f, 0.38f, 0.44f, 0.03f, GlassColor.AMBER),
    SplashBlock(0.93f, 0.55f, 0.06f, 12f, 0.36f, 0.71f, 0.04f, GlassColor.SAPPHIRE),
    SplashBlock(0.41f, 0.86f, 0.08f, -14f, 0.46f, 0.10f, 0.05f, GlassColor.AMETHYST),
    SplashBlock(0.66f, 0.38f, 0.05f, 30f, 0.34f, 0.56f, 0.03f, GlassColor.CYAN),
)

/** One spark of light: a place, a size and a place in the twinkle. */
private data class SplashSpark(
    val x: Float,
    val y: Float,
    /** Radius, as a fraction of the canvas' narrow side. */
    val radius: Float,
    val phase: Float,
)

private val SplashSparks = listOf(
    SplashSpark(0.28f, 0.30f, 0.0035f, 0.10f),
    SplashSpark(0.71f, 0.40f, 0.0028f, 0.55f),
    SplashSpark(0.18f, 0.60f, 0.0024f, 0.32f),
    SplashSpark(0.84f, 0.64f, 0.0032f, 0.78f),
    SplashSpark(0.46f, 0.22f, 0.0022f, 0.66f),
    SplashSpark(0.60f, 0.78f, 0.0030f, 0.24f),
    SplashSpark(0.36f, 0.88f, 0.0026f, 0.88f),
)

/** One hairline either side of the tagline. */
@Composable
private fun SplashRule() {
    Box(
        modifier = Modifier
            .width(GlassSpacing.xl)
            .height(1.dp)
            .background(BrandInk.copy(alpha = 0.45f)),
    )
}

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
