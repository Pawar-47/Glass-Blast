package com.glassblast.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassblast.app.R
import com.glassblast.engine.glass.GlassColor

/**
 * The Glass Blast design system, transcribed from the approved Google Stitch specification.
 *
 * Two families of token live here: the semantic UI roles (surface steps, primary, outline)
 * and the six optical glass families, each with a base tint, a specular edge and a deep
 * refracted tone. Keeping them together is what makes "every colour is a piece of the same
 * glass" enforceable rather than aspirational.
 */

@Immutable
data class GlassPalette(
    val isLight: Boolean,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val surfaceLowest: Color,
    val surfaceLow: Color,
    val surfaceContainer: Color,
    val surfaceHigh: Color,
    val surfaceHighest: Color,
    val outline: Color,
    val outlineVariant: Color,
    val accent: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val inverseSurface: Color,
    val inverseOnSurface: Color,
    val scrim: Color,
)

/**
 * Lilac Daylight — the light theme.
 *
 * The same violet game, lit: the canvas is a lavender the brand's own hue mixes into, and the
 * surfaces step *away* from it (deeper, richer lavender) exactly as they step away from the
 * night canvas. Both themes therefore read as the same world at two times of day: the accents,
 * the jewel glass, the button identity and the shapes never change, and no surface is ever
 * plain white. Text is deep violet, not black.
 */
val LightPalette = GlassPalette(
    isLight = true,
    primary = Color(0xFF6D28D9),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF5B21B6),
    onPrimaryContainer = Color(0xFFF5EEFF),
    secondary = Color(0xFF7C3AED),
    secondaryContainer = Color(0xFFC6A8F7),
    onSecondaryContainer = Color(0xFF2A1259),
    tertiary = Color(0xFF92400E),
    tertiaryContainer = Color(0xFFFDE68A),
    onTertiaryContainer = Color(0xFF6B3F00),
    background = Color(0xFFE9DFFB),
    onBackground = Color(0xFF241046),
    surface = Color(0xFFE9DFFB),
    onSurface = Color(0xFF241046),
    surfaceVariant = Color(0xFFD8C6F6),
    onSurfaceVariant = Color(0xFF4A2C82),
    surfaceLowest = Color(0xFFB096E8),
    surfaceLow = Color(0xFFD6C3F6),
    surfaceContainer = Color(0xFFCDB7F4),
    surfaceHigh = Color(0xFFC2A9F0),
    surfaceHighest = Color(0xFFB49AE9),
    outline = Color(0xFF7C3AED),
    outlineVariant = Color(0xFF9B6BEF),
    accent = Color(0xFF6D28D9),
    success = Color(0xFF047857),
    warning = Color(0xFFB45309),
    error = Color(0xFFBE123C),
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337),
    inverseSurface = Color(0xFF2A1259),
    inverseOnSurface = Color(0xFFF5EEFF),
    scrim = Color(0xFF2A1259),
)

/**
 * Rich Luminous Royal Purple — the primary canvas polarity of the latest edition.
 *
 * The surface steps are plum, not navy: the translucent violet panels sit on them, and a
 * neutral backdrop would read as flat plastic beside them.
 */
val DarkPalette = GlassPalette(
    isLight = false,
    primary = Color(0xFF7C3AED),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF5B21B6),
    onPrimaryContainer = Color(0xFFF3E8FF),
    secondary = Color(0xFFC084FC),
    secondaryContainer = Color(0xFF3B1C6E),
    onSecondaryContainer = Color(0xFFF3E8FF),
    tertiary = Color(0xFFFBBF24),
    tertiaryContainer = Color(0xFF7C4A03),
    onTertiaryContainer = Color(0xFFFDE68A),
    background = Color(0xFF13072B),
    onBackground = Color(0xFFF5F3FF),
    surface = Color(0xFF13072B),
    onSurface = Color(0xFFF5F3FF),
    surfaceVariant = Color(0xFF2A1650),
    onSurfaceVariant = Color(0xFFCDB4F0),
    surfaceLowest = Color(0xFF0C0420),
    surfaceLow = Color(0xFF1C0E3C),
    surfaceContainer = Color(0xFF251447),
    surfaceHigh = Color(0xFF301B58),
    surfaceHighest = Color(0xFF3D2470),
    outline = Color(0xFF8B5CF6),
    outlineVariant = Color(0xFFA78BFA),
    accent = Color(0xFFC084FC),
    success = Color(0xFF34D399),
    warning = Color(0xFFFBBF24),
    error = Color(0xFFFB7185),
    errorContainer = Color(0xFF7F1D3A),
    onErrorContainer = Color(0xFFFFE4E6),
    inverseSurface = Color(0xFFF3E8FF),
    inverseOnSurface = Color(0xFF2A1259),
    scrim = Color(0xFF000000),
)

/** One optical glass family: three tones that make the material read as glass. */
@Immutable
data class GlassFamily(
    val base: Color,
    val edge: Color,
    val deep: Color,
)

/**
 * The six families, exactly as the design system specifies them: base, edge and deep.
 *
 * The design system gives one set of jewel tones, used on both polarities — a saturated glass
 * reads as glass on a navy canvas and on an alabaster one, and adding a second set would
 * only invite the two to drift apart. The `dark` argument is kept because every caller
 * already knows its polarity and a future variant needs the hook, not a new signature.
 */
fun glassFamilyOf(color: GlassColor, dark: Boolean): GlassFamily = when (color) {
    GlassColor.RUBY -> GlassFamily(Color(0xFFFF5C8A), Color(0xFFF00C42), Color(0xFF9E0025))
    GlassColor.SAPPHIRE -> GlassFamily(Color(0xFF4CC3FF), Color(0xFF0E7BFF), Color(0xFF003CC2))
    GlassColor.EMERALD -> GlassFamily(Color(0xFF4AF788), Color(0xFF05C758), Color(0xFF007A33))
    GlassColor.AMBER -> GlassFamily(Color(0xFFFFEA59), Color(0xFFFFA200), Color(0xFFCC5C00))
    GlassColor.AMETHYST -> GlassFamily(Color(0xFFE879F9), Color(0xFF9D1EFF), Color(0xFF5806A8))
    GlassColor.CYAN -> GlassFamily(Color(0xFF6FF4FF), Color(0xFF00C8EA), Color(0xFF007494))
}

/** Typography roles used across every screen. */
@Immutable
data class GlassTypography(
    val display: TextStyle,
    val headline: TextStyle,
    val headlineSmall: TextStyle,
    val title: TextStyle,
    val titleSmall: TextStyle,
    val body: TextStyle,
    val bodySmall: TextStyle,
    val label: TextStyle,
    val labelSmall: TextStyle,
    val score: TextStyle,
    val scoreSmall: TextStyle,
    /** The display face of a scoreboard's headline value. */
    val scoreLarge: TextStyle,
)

private val DisplayFamily = FontFamily(
    Font(R.font.wix_madefor_display, FontWeight.Bold),
    Font(R.font.wix_madefor_display, FontWeight.SemiBold),
)

private val BodyFamily = FontFamily(
    Font(R.font.instrument_sans, FontWeight.Normal),
    Font(R.font.instrument_sans, FontWeight.Medium),
    Font(R.font.instrument_sans, FontWeight.SemiBold),
)

private val ScoreFamily = FontFamily(
    Font(R.font.spline_sans_mono, FontWeight.SemiBold),
    Font(R.font.spline_sans_mono, FontWeight.Bold),
)

private val GlassTypeBase = GlassTypography(
    display = TextStyle(
        fontFamily = DisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.25).sp,
    ),
    headline = TextStyle(
        fontFamily = DisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.25).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = DisplayFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.15).sp,
    ),
    title = TextStyle(
        fontFamily = DisplayFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = BodyFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    body = TextStyle(
        fontFamily = BodyFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = BodyFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    label = TextStyle(
        fontFamily = BodyFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = BodyFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
    ),
    score = TextStyle(
        fontFamily = ScoreFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum",
    ),
    scoreSmall = TextStyle(
        fontFamily = ScoreFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.25).sp,
        fontFeatureSettings = "tnum",
    ),
    scoreLarge = TextStyle(
        fontFamily = ScoreFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.75).sp,
        fontFeatureSettings = "tnum",
    ),
)

/**
 * The embossed type of the upgraded export.
 *
 * Every headline, title and label carries a dark drop shadow — two emblazoned lines for the
 * big type, one softer line for the small — so white letters read as raised out of the glass
 * rather than printed on it. The export states it as a `text-shadow` on `h1`, `h2`, the score
 * face, the title face and the label face, which is exactly this set.
 */
private val EmbossDeep = Shadow(Color(0xE00A031C), Offset(0f, 2f), 4f)
private val EmbossSoft = Shadow(Color(0xB80A031C), Offset(0f, 1f), 2f)

val GlassType: GlassTypography = GlassTypeBase.copy(
    display = GlassTypeBase.display.copy(shadow = EmbossDeep),
    headline = GlassTypeBase.headline.copy(shadow = EmbossDeep),
    headlineSmall = GlassTypeBase.headlineSmall.copy(shadow = EmbossDeep),
    title = GlassTypeBase.title.copy(shadow = EmbossDeep),
    titleSmall = GlassTypeBase.titleSmall.copy(shadow = EmbossSoft),
    label = GlassTypeBase.label.copy(shadow = EmbossSoft),
    labelSmall = GlassTypeBase.labelSmall.copy(shadow = EmbossSoft),
    score = GlassTypeBase.score.copy(shadow = EmbossDeep),
    scoreSmall = GlassTypeBase.scoreSmall.copy(shadow = EmbossSoft),
    scoreLarge = GlassTypeBase.scoreLarge.copy(shadow = EmbossDeep),
)

/** Spacing scale from the specification, in dp. */
object GlassSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val section = 32.dp
    val pageMargin = 16.dp
    /** Minimum accessible touch target. */
    val touchTarget = 48.dp
}

/** Corner radii from the specification. */
object GlassRadii {
    val xs = 4.dp
    val sm = 6.dp
    val base = 10.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val full = 999.dp
}

/**
 * Motion. Every duration here is quoted from the design system's motion tokens; the
 * reduced-motion variants are what the accessibility setting switches to.
 */
object GlassMotion {
    const val StateChangeMs = 110
    const val SurfaceEnterMs = 280
    const val SurfaceExitMs = 180
    const val PickupMs = 80
    const val SnapMs = 160
    const val InvalidReturnMs = 180
    const val LineClearMs = 300
    const val ChainStepMs = 340
    const val ChainStaggerMs = 40
    const val ScoreTickMs = 220
    const val ReducedFadeMs = 180
}

private val LocalGlassPalette = staticCompositionLocalOf { LightPalette }
private val LocalGlassTypography = staticCompositionLocalOf { GlassType }
private val LocalReducedMotion = staticCompositionLocalOf { false }
private val LocalFacetSymbols = staticCompositionLocalOf { true }
private val LocalLeftHanded = staticCompositionLocalOf { false }

/** Access to the design tokens from anywhere in the tree. */
object GlassTheme {
    val palette: GlassPalette
        @Composable @ReadOnlyComposable
        get() = LocalGlassPalette.current

    val type: GlassTypography
        @Composable @ReadOnlyComposable
        get() = LocalGlassTypography.current

    val reducedMotion: Boolean
        @Composable @ReadOnlyComposable
        get() = LocalReducedMotion.current

    /** Whether the per-colour facet glyph is drawn. Colour is never the only cue. */
    val facetSymbols: Boolean
        @Composable @ReadOnlyComposable
        get() = LocalFacetSymbols.current

    val leftHanded: Boolean
        @Composable @ReadOnlyComposable
        get() = LocalLeftHanded.current
}

private fun GlassPalette.toColorScheme() = if (isLight) {
    lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onPrimary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onPrimary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        outline = outline,
        outlineVariant = outlineVariant,
        error = error,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer,
        scrim = scrim,
        inverseSurface = inverseSurface,
        inverseOnSurface = inverseOnSurface,
    )
} else {
    darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onBackground,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onBackground,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        outline = outline,
        outlineVariant = outlineVariant,
        error = error,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer,
        scrim = scrim,
        inverseSurface = inverseSurface,
        inverseOnSurface = inverseOnSurface,
    )
}

private fun buildTypography(type: GlassTypography) = Typography(
    displayLarge = type.headline,
    displayMedium = type.display,
    displaySmall = type.headlineSmall,
    headlineLarge = type.headline,
    headlineMedium = type.headlineSmall,
    headlineSmall = type.title,
    titleLarge = type.title,
    titleMedium = type.titleSmall,
    titleSmall = type.label,
    bodyLarge = type.body,
    bodyMedium = type.bodySmall,
    bodySmall = type.labelSmall,
    labelLarge = type.label,
    labelMedium = type.labelSmall,
    labelSmall = type.labelSmall,
)

private val GlassShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(GlassRadii.xs),
    small = androidx.compose.foundation.shape.RoundedCornerShape(GlassRadii.sm),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(GlassRadii.base),
    large = androidx.compose.foundation.shape.RoundedCornerShape(GlassRadii.lg),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(GlassRadii.xl),
)

/**
 * Root theme. Accessibility preferences are threaded through composition locals so a
 * settings change re-renders the whole game without any screen having to know about them.
 */
@Composable
fun GlassBlastTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    reducedMotion: Boolean = false,
    facetSymbols: Boolean = true,
    leftHanded: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    CompositionLocalProvider(
        LocalGlassPalette provides palette,
        LocalGlassTypography provides GlassType,
        LocalReducedMotion provides reducedMotion,
        LocalFacetSymbols provides facetSymbols,
        LocalLeftHanded provides leftHanded,
    ) {
        MaterialTheme(
            colorScheme = palette.toColorScheme(),
            typography = buildTypography(GlassType),
            shapes = GlassShapes,
            content = content,
        )
    }
}


/**
 * The aurora pools of the design system's atmospheric canvas.
 *
 * Each pool is a position on the screen, a colour, a strength and a reach. They are data so a
 * screen can soften or re-order them without a second renderer, and so a change of palette
 * never changes the layout.
 */
object GlassAurora {

    data class Pool(
        /** Centre, as a fraction of the canvas. */
        val x: Float,
        val y: Float,
        val color: Color,
        val alpha: Float,
        /** Reach, as a fraction of the canvas' longer side. */
        val reach: Float,
    )

    val pools: List<Pool> = listOf(
        Pool(0.18f, 0.12f, Color(0xFF7C3AED), 0.36f, 0.78f),
        Pool(0.86f, 0.30f, Color(0xFFD946EF), 0.30f, 0.70f),
        Pool(0.50f, 0.86f, Color(0xFFA855F7), 0.30f, 0.80f),
        Pool(0.08f, 0.70f, Color(0xFFC084FC), 0.22f, 0.55f),
    )
}

/**
 * The atmospheric canvas: the brand's own light, drawn from the palette.
 *
 * It used to paint a photographic backdrop, and that photograph is exactly why a screen and
 * its cards disagreed about what colour the game is: a photo carries hundreds of hues and a
 * card can only be one of them. The canvas is now built from the palette itself — a vertical
 * ramp of the canvas colour with the brand pools, a centre bloom and the stars over it — and
 * every surface on top of it is a step of that same ramp. A card cannot be off-palette when
 * the palette is the only thing either of them is made of.
 *
 * It is drawn behind a screen's own content rather than in the application root, so each
 * screen owns its canvas and can still be previewed alone.
 */
fun Modifier.auroraBackground(palette: GlassPalette): Modifier = this.drawBehind {
        val strength = if (palette.isLight) 0.55f else 1f

        // 1. The canvas itself: one vertical ramp of the palette's own ends.
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    palette.background.mix(Color.White, if (palette.isLight) 0.06f else 0.08f),
                    palette.background,
                    palette.background.mix(palette.primaryContainer, 0.24f),
                ),
            ),
        )

        // 2. The violet ellipse across the middle.
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFA855F7).copy(alpha = 0.14f * strength),
                    Color(0xFF2E1065).copy(alpha = 0.24f * strength),
                    Color(0xFF0F0526).copy(alpha = 0.44f * strength),
                ),
                center = Offset(size.width * 0.5f, size.height * 0.44f),
                radius = size.maxDimension * 0.62f,
            ),
        )

        // 3. The nebula pools in the corners.
        for (pool in GlassAurora.pools) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        pool.color.copy(alpha = pool.alpha * strength),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * pool.x, size.height * pool.y),
                    radius = size.maxDimension * pool.reach,
                ),
            )
        }

        // 4. The soft inner bloom, pink at the left and lilac at the right.
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFD8B4FE).copy(alpha = 0.18f * strength),
                    Color(0xFF9333EA).copy(alpha = 0.10f * strength),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.5f, size.height * 0.46f),
                radius = size.maxDimension * 0.34f,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFF472B6).copy(alpha = 0.16f * strength),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.18f, size.height * 0.18f),
                radius = size.maxDimension * 0.40f,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFC084FC).copy(alpha = 0.18f * strength),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.84f, size.height * 0.22f),
                radius = size.maxDimension * 0.42f,
            ),
        )

        // 5. The twinkling stars, at the export's own positions and tints.
        for (star in GlassStars.all) {
            val radius = size.minDimension * star.size
            val centre = Offset(size.width * star.x, size.height * star.y)
            val ink = star.color.copy(alpha = star.alpha * strength)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ink, star.color.copy(alpha = 0f)),
                    center = centre,
                    radius = radius * 2.6f,
                ),
                radius = radius * 2.6f,
                center = centre,
            )
            drawCircle(color = ink, radius = radius, center = centre)
        }
}

/** The stars of the canvas: position, tint, strength and size, as data. */
object GlassStars {
    data class Spark(
        val x: Float,
        val y: Float,
        val color: Color,
        val alpha: Float,
        val size: Float,
    )

    val all: List<Spark> = listOf(
        Spark(0.10f, 0.15f, Color.White, 0.55f, 0.0020f),
        Spark(0.88f, 0.14f, Color(0xFFF3E8FF), 0.65f, 0.0024f),
        Spark(0.84f, 0.48f, Color(0xFFF0ABFC), 0.55f, 0.0020f),
        Spark(0.14f, 0.62f, Color(0xFFA5F3FC), 0.50f, 0.0020f),
        Spark(0.72f, 0.84f, Color(0xFFFDE68A), 0.48f, 0.0024f),
        Spark(0.26f, 0.86f, Color(0xFFF472B6), 0.48f, 0.0024f),
        Spark(0.50f, 0.06f, Color.White, 0.42f, 0.0016f),
        Spark(0.34f, 0.38f, Color(0xFFE9D5FF), 0.36f, 0.0014f),
        Spark(0.62f, 0.58f, Color(0xFFF3E8FF), 0.32f, 0.0014f),
    )
}

/** A blend of two palette colours, for a canvas end that keeps the brand's hue. */
private fun Color.mix(other: Color, amount: Float): Color = Color(
    red = red + (other.red - red) * amount,
    green = green + (other.green - green) * amount,
    blue = blue + (other.blue - blue) * amount,
    alpha = alpha + (other.alpha - alpha) * amount,
)

/**
 * The one surface system.
 *
 * Every card, pill, button, panel, well, tray and sheet is a step of this ramp, outlined by
 * [GlassSurfaceTokens.rim] at [GlassSurfaceTokens.BorderWidth]. That is the structural fix
 * for the inconsistency the review kept seeing: before this, each component chose its own
 * recipe — a card ran surfaceLow→surfaceContainer, a pill ran the *same two stops reversed*
 * (so a pill's crown was a card's foot), a primary button used the violet brand gradient, a
 * well used surfaceLowest with the `outline` hue, and borders were 1dp here and 2dp there
 * with three different rim colours. Two controls that should have matched therefore could
 * not: their gradients ran in opposite directions and their rims were different hues at
 * different widths.
 *
 * There are now exactly three fills, all from one palette slot, all with the same downward
 * direction: raised for the one control that must lead, base for every card and pill,
 * recessed for wells, trays and sheets. The rim is one function and the width is one value,
 * so no component can drift from another. A screen may still choose a *step* — that is
 * hierarchy — but it cannot choose a different colour, direction or edge.
 */
enum class GlassSurfaceStep { Raised, Base, Recessed }

object GlassSurfaceTokens {

    /** Every card, pill, button, panel and well is outlined at this one width. */
    val BorderWidth = 1.dp

    /** The one rim: the brand outline at one strength, never white and never a second hue. */
    fun rim(palette: GlassPalette): Color = palette.outlineVariant.copy(alpha = 0.30f)

    /** The fill of one step, always a palette slot. */
    fun fill(palette: GlassPalette, step: GlassSurfaceStep): Color = when (step) {
        GlassSurfaceStep.Raised -> palette.surfaceHigh
        GlassSurfaceStep.Base -> palette.surfaceLow
        GlassSurfaceStep.Recessed -> palette.surfaceLowest
    }

    /**
     * The gradient of one step: the fill at its crown, one step darker at its foot.
     *
     * All three run in the same direction, which is the other half of the fix: a pill and
     * the card beside it are now lit the same way round.
     */
    fun brush(palette: GlassPalette, step: GlassSurfaceStep): Brush = when (step) {
        GlassSurfaceStep.Raised ->
            Brush.verticalGradient(listOf(palette.surfaceHigh, palette.surfaceContainer))
        GlassSurfaceStep.Base ->
            Brush.verticalGradient(listOf(palette.surfaceLow, palette.surfaceContainer))
        GlassSurfaceStep.Recessed ->
            Brush.verticalGradient(listOf(palette.surfaceLowest, palette.surfaceLow))
    }
}

/** The card colour: the base step of the surface system, in either polarity. */
fun glassPanelFill(palette: GlassPalette): Color =
    GlassSurfaceTokens.fill(palette, GlassSurfaceStep.Base)

/** The card gradient: the base step's own ramp, shared with every pill and quiet button. */
fun glassPanelBrush(palette: GlassPalette): Brush =
    GlassSurfaceTokens.brush(palette, GlassSurfaceStep.Base)

/** A raised surface: the one step above the card, for the control that must lead. */
fun glassPanelRaised(palette: GlassPalette): Color =
    GlassSurfaceTokens.fill(palette, GlassSurfaceStep.Raised)

/** A panel's edge: the single rim token, never a second hue. */
fun glassPanelRim(palette: GlassPalette): Color = GlassSurfaceTokens.rim(palette)

/**
 * A modal's shell: the recessed step, nearly opaque.
 *
 * The review asked twice for the sheets to be *less transparent* rather than recoloured, so
 * this is the same recessed slot with only its alpha raised — the hue never changed.
 */
fun glassModalFill(palette: GlassPalette): Color =
    GlassSurfaceTokens.fill(palette, GlassSurfaceStep.Recessed).copy(alpha = 0.985f)

/** The dim behind a modal: dark enough that the game behind it stays out of the way. */
fun glassModalScrim(palette: GlassPalette): Color =
    palette.scrim.copy(alpha = if (palette.isLight) 0.70f else 0.80f)

/** The recessed well of a board cell: the recessed step of the one ramp. */
fun glassWellFill(palette: GlassPalette): Color =
    GlassSurfaceTokens.fill(palette, GlassSurfaceStep.Recessed)

/** The hairline edge of a board well: the same rim token as every panel. */
fun glassWellRim(palette: GlassPalette): Color = GlassSurfaceTokens.rim(palette)

/** The recessed tray a board sits in. */
fun glassTrayFill(palette: GlassPalette): Color =
    GlassSurfaceTokens.fill(palette, GlassSurfaceStep.Recessed)

/** The tray's edge: the same rim token, at the same width. */
fun glassTrayRim(palette: GlassPalette): Color = GlassSurfaceTokens.rim(palette)

/** The grid inside a tray. */
fun glassGridFill(palette: GlassPalette): Color =
    GlassSurfaceTokens.fill(palette, GlassSurfaceStep.Recessed).copy(alpha = 0.75f)

fun glassGridRim(palette: GlassPalette): Color =
    GlassSurfaceTokens.rim(palette).copy(alpha = 0.18f)

/**
 * The primary action: the raised step of the same ramp, not a second colour system.
 *
 * It used to be the violet brand gradient while every other control was a violet-tinted
 * panel, so the two never matched — the "different shade" in every review. It is now the
 * raised step, outlined by the same rim at the same width, and its label uses the same
 * on-surface ink as every other button: hierarchy comes from the step, not from a hue.
 */
fun glassCtaBrush(palette: GlassPalette): Brush =
    GlassSurfaceTokens.brush(palette, GlassSurfaceStep.Raised)

/** The secondary action and every pill: the base step, so none of them can disagree. */
fun glassPillBrush(palette: GlassPalette): Brush =
    GlassSurfaceTokens.brush(palette, GlassSurfaceStep.Base)
