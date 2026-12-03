package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val GlassBlastColorScheme = darkColorScheme(
  primary = ElectricViolet,
  onPrimary = Color.White,
  primaryContainer = SurfaceContainerHighest,
  onPrimaryContainer = LavenderSubtle,
  secondary = LavenderSoft,
  onSecondary = DeepRoyalPurple,
  secondaryContainer = IndigoPlum,
  onSecondaryContainer = LavenderSubtle,
  tertiary = GoldAmber,
  onTertiary = Color(0xFF451A03),
  tertiaryContainer = IndigoPlum,
  onTertiaryContainer = GoldCream,
  error = RubyError,
  onError = Color(0xFF4C0519),
  errorContainer = RubyErrorContainer,
  onErrorContainer = Color(0xFFFFE4E6),
  background = CosmicBgDeep,
  onBackground = Color.White,
  surface = CosmicBgDeep,
  onSurface = Color.White,
  surfaceVariant = SurfaceContainerHigh,
  onSurfaceVariant = LavenderSubtle,
  surfaceContainerLowest = SurfaceContainerLowest,
  surfaceContainerLow = SurfaceContainerLow,
  surfaceContainer = SurfaceContainer,
  surfaceContainerHigh = SurfaceContainerHigh,
  surfaceContainerHighest = SurfaceContainerHighest,
  outline = VioletGlow,
  outlineVariant = ElectricViolet,
)

val GlassBlastShapes = Shapes(
  extraSmall = RoundedCornerShape(4.dp),
  small = RoundedCornerShape(6.dp),
  medium = RoundedCornerShape(12.dp),
  large = RoundedCornerShape(16.dp),
  extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun GlassBlastTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = GlassBlastColorScheme,
    typography = GlassBlastTypography,
    shapes = GlassBlastShapes,
    content = content,
  )
}
