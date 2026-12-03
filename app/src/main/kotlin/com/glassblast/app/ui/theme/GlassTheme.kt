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

/** Alabaster Studio — the light theme. */
val LightPalette = GlassPalette(
    isLight = true,
    primary = Color(0xFF004659),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF155E75),
    onPrimaryContainer = Color(0xFFDFF4FF),
    secondary = Color(0xFF4B626C),
    secondaryContainer = Color(0xFFCEE6F2),
    onSecondaryContainer = Color(0xFF1D333C),
    tertiary = Color(0xFF5F3503),
    tertiaryContainer = Color(0xFFFFDCBF),
    onTertiaryContainer = Color(0xFF4B2800),
    background = Color(0xFFF8F9FB),
    onBackground = Color(0xFF191C1E),
    surface = Color(0xFFF8F9FB),
    onSurface = Color(0xFF191C1E),
    surfaceVariant = Color(0xFFDBE4E9),
    onSurfaceVariant = Color(0xFF40484C),
    surfaceLowest = Color(0xFFFFFFFF),
    surfaceLow = Color(0xFFF2F4F6),
    surfaceContainer = Color(0xFFECEEF0),
    surfaceHigh = Color(0xFFE7E8EA),
    surfaceHighest = Color(0xFFE1E3E4),
    outline = Color(0xFF70787D),
    outlineVariant = Color(0xFFBFC8CC),
    accent = Color(0xFF0891B2),
    success = Color(0xFF0D9488),
    warning = Color(0xFFD97706),
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    inverseSurface = Color(0xFF2E3132),
    inverseOnSurface = Color(0xFFEFF1F3),
    scrim = Color(0xFF000000),
)

/** Soft Dusk — the dark theme. */
val DarkPalette = GlassPalette(
    isLight = false,
    primary = Color(0xFF91CFEA),
    onPrimary = Color(0xFF003545),
    primaryContainer = Color(0xFF155E75),
    onPrimaryContainer = Color(0xFFDFF4FF),
    secondary = Color(0xFFB3CAD6),
    secondaryContainer = Color(0xFF364C56),
    onSecondaryContainer = Color(0xFFCEE6F2),
    tertiary = Color(0xFFFAB97D),
    tertiaryContainer = Color(0xFF7B4C1A),
    onTertiaryContainer = Color(0xFFFFDCBF),
    background = Color(0xFF111415),
    onBackground = Color(0xFFE1E3E4),
    surface = Color(0xFF111415),
    onSurface = Color(0xFFE1E3E4),
    surfaceVariant = Color(0xFF40484C),
    onSurfaceVariant = Color(0xFFBFC8CC),
    surfaceLowest = Color(0xFF0C0F10),
    surfaceLow = Color(0xFF191C1E),
    surfaceContainer = Color(0xFF1D2022),
    surfaceHigh = Color(0xFF272A2C),
    surfaceHighest = Color(0xFF323537),
    outline = Color(0xFF8A9296),
    outlineVariant = Color(0xFF40484C),
    accent = Color(0xFF22D3EE),
    success = Color(0xFF2DD4BF),
    warning = Color(0xFFFBBF24),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    inverseSurface = Color(0xFFE1E3E4),
    inverseOnSurface = Color(0xFF2E3132),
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
 * The six families, exactly as specified. Every rendering surface derives its colours from
 * these three values, so a new block colour is a data change and never a new renderer.
 */
fun glassFamilyOf(color: GlassColor, dark: Boolean): GlassFamily = when (color) {
    GlassColor.RUBY -> if (dark) {
        GlassFamily(Color(0xFFF43F5E), Color(0xFFFECDD3), Color(0xFF881337))
    } else {
        GlassFamily(Color(0xFFE11D48), Color(0xFFFDA4AF), Color(0xFF9F1239))
    }
    GlassColor.SAPPHIRE -> if (dark) {
        GlassFamily(Color(0xFF3B82F6), Color(0xFFBFDBFE), Color(0xFF1E3A8A))
    } else {
        GlassFamily(Color(0xFF2563EB), Color(0xFF93C5FD), Color(0xFF1E40AF))
    }
    GlassColor.EMERALD -> if (dark) {
        GlassFamily(Color(0xFF10B981), Color(0xFFA7F3D0), Color(0xFF064E3B))
    } else {
        GlassFamily(Color(0xFF059669), Color(0xFF6EE7B7), Color(0xFF065F46))
    }
    GlassColor.AMBER -> if (dark) {
        GlassFamily(Color(0xFFF59E0B), Color(0xFFFDE68A), Color(0xFF78350F))
    } else {
        GlassFamily(Color(0xFFD97706), Color(0xFFFDE68A), Color(0xFF92400E))
    }
    GlassColor.AMETHYST -> if (dark) {
        GlassFamily(Color(0xFF8B5CF6), Color(0xFFDDD6FE), Color(0xFF4C1D95))
    } else {
        GlassFamily(Color(0xFF7C3AED), Color(0xFFC4B5FD), Color(0xFF5B21B6))
    }
    GlassColor.CYAN -> if (dark) {
        GlassFamily(Color(0xFF06B6D4), Color(0xFFA5F3FC), Color(0xFF164E63))
    } else {
        GlassFamily(Color(0xFF0891B2), Color(0xFF67E8F9), Color(0xFF155E75))
    }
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
 * Motion. Every duration here is quoted from the design system; the reduced-motion
 * variants are what the accessibility setting switches to.
 */
object GlassMotion {
    const val StateChangeMs = 100
    const val SurfaceEnterMs = 240
    const val SurfaceExitMs = 160
    const val PickupMs = 80
    const val SnapMs = 140
    const val InvalidReturnMs = 180
    const val LineClearMs = 280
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
