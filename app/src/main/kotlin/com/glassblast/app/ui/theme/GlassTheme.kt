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

/** Lavender — the light theme of the latest purple edition. */
val LightPalette = GlassPalette(
    isLight = true,
    primary = Color(0xFF5B21B6),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF7C3AED),
    onPrimaryContainer = Color(0xFFF3E8FF),
    secondary = Color(0xFF6B21A8),
    secondaryContainer = Color(0xFFE9D5FF),
    onSecondaryContainer = Color(0xFF2E1065),
    tertiary = Color(0xFF5F3503),
    tertiaryContainer = Color(0xFFFFDCBF),
    onTertiaryContainer = Color(0xFF4B2800),
    background = Color(0xFFFAF5FF),
    onBackground = Color(0xFF1E1035),
    surface = Color(0xFFFAF5FF),
    onSurface = Color(0xFF1E1035),
    surfaceVariant = Color(0xFFE9D5FF),
    onSurfaceVariant = Color(0xFF4C1D95),
    surfaceLowest = Color(0xFFFFFFFF),
    surfaceLow = Color(0xFFF3E8FF),
    surfaceContainer = Color(0xFFE9D5FF),
    surfaceHigh = Color(0xFFDDD6FE),
    surfaceHighest = Color(0xFFC4B5FD),
    outline = Color(0xFF7E22CE),
    outlineVariant = Color(0xFFC084FC),
    accent = Color(0xFFC084FC),
    success = Color(0xFF34D399),
    warning = Color(0xFFFBBF24),
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    inverseSurface = Color(0xFF2E1065),
    inverseOnSurface = Color(0xFFFAF5FF),
    scrim = Color(0xFF000000),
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
    primaryContainer = Color(0xFF4C1D95),
    onPrimaryContainer = Color(0xFFF3E8FF),
    secondary = Color(0xFFD8B4FE),
    secondaryContainer = Color(0xFF3B0764),
    onSecondaryContainer = Color(0xFFF3E8FF),
    tertiary = Color(0xFFFBBF24),
    tertiaryContainer = Color(0xFF581C87),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF13072B),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF13072B),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF3B1C7A),
    onSurfaceVariant = Color(0xFFE9D5FF),
    surfaceLowest = Color(0xFF1A0B3B),
    surfaceLow = Color(0xFF24104F),
    surfaceContainer = Color(0xFF2E1563),
    surfaceHigh = Color(0xFF3B1C7A),
    surfaceHighest = Color(0xFF4C1D95),
    outline = Color(0xFFC084FC),
    outlineVariant = Color(0xFFA855F7),
    accent = Color(0xFFC084FC),
    success = Color(0xFF34D399),
    warning = Color(0xFFFBBF24),
    error = Color(0xFFFDA4AF),
    errorContainer = Color(0xFF881337),
    onErrorContainer = Color(0xFFFFE4E6),
    inverseSurface = Color(0xFFF3E8FF),
    inverseOnSurface = Color(0xFF13072B),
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
    GlassColor.RUBY -> GlassFamily(Color(0xFFF43F5E), Color(0xFFFDA4AF), Color(0xFF9F1239))
    GlassColor.SAPPHIRE -> GlassFamily(Color(0xFF3B82F6), Color(0xFF93C5FD), Color(0xFF1D4ED8))
    GlassColor.EMERALD -> GlassFamily(Color(0xFF10B981), Color(0xFF6EE7B7), Color(0xFF047857))
    GlassColor.AMBER -> GlassFamily(Color(0xFFF59E0B), Color(0xFFFDE68A), Color(0xFFB45309))
    GlassColor.AMETHYST -> GlassFamily(Color(0xFF8B5CF6), Color(0xFFDDD6FE), Color(0xFF5B21B6))
    GlassColor.CYAN -> GlassFamily(Color(0xFF06B6D4), Color(0xFFA5F3FC), Color(0xFF0E7490))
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

val GlassType = GlassTypography(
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
 * The atmospheric canvas: the surface colour with the aurora pools washed over it.
 *
 * Drawn behind a screen's own content rather than in the application root, so every screen
 * owns its canvas and can still be previewed on its own. Each pool is a radial gradient
 * painted over the whole rect, which leaves no seams between overlapping pools.
 */
fun Modifier.auroraBackground(palette: GlassPalette): Modifier = drawBehind {
    drawRect(color = palette.background)
    val strength = if (palette.isLight) 0.28f else 1f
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
}

/** The liquid-glass fill of a panel, a HUD or a modal: translucent royal violet. */
fun glassPanelFill(palette: GlassPalette): Color =
    if (palette.isLight) Color(0xFFFFFFFF).copy(alpha = 0.70f) else Color(0xFF4C1D95).copy(alpha = 0.42f)

/** The illuminated 1.5dp rim of a liquid-glass panel in the latest edition. */
fun glassPanelRim(palette: GlassPalette): Color =
    if (palette.isLight) palette.outlineVariant else Color(0xFFE9D5FF).copy(alpha = 0.42f)

/** The recessed well of a board cell. */
fun glassWellFill(palette: GlassPalette): Color =
    if (palette.isLight) palette.surfaceLow else Color(0xFF1A0B3B).copy(alpha = 0.55f)

/** The hairline edge of a board well. */
fun glassWellRim(palette: GlassPalette): Color =
    if (palette.isLight) palette.outlineVariant else Color(0xFFE9D5FF).copy(alpha = 0.08f)
