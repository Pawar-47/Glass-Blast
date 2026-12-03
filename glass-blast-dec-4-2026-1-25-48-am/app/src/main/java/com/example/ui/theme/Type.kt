package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val WixMadeforDisplayFamily = FontFamily(
  Font(R.font.wix_madefor_display, FontWeight.SemiBold),
  Font(R.font.wix_madefor_display, FontWeight.Bold),
  Font(R.font.wix_madefor_display, FontWeight.ExtraBold),
)

val InstrumentSansFamily = FontFamily(
  Font(R.font.instrument_sans, FontWeight.Normal),
  Font(R.font.instrument_sans, FontWeight.Medium),
  Font(R.font.instrument_sans, FontWeight.SemiBold),
  Font(R.font.instrument_sans, FontWeight.Bold),
)

val SplineSansMonoFamily = FontFamily(
  Font(R.font.spline_sans_mono, FontWeight.SemiBold),
  Font(R.font.spline_sans_mono, FontWeight.Bold),
)

val ScoreLargeStyle = TextStyle(
  fontFamily = SplineSansMonoFamily,
  fontWeight = FontWeight.Bold,
  fontSize = 28.sp,
  lineHeight = 32.sp,
  letterSpacing = (-0.5).sp,
  fontFeatureSettings = "tnum",
)

val ScoreMediumStyle = TextStyle(
  fontFamily = SplineSansMonoFamily,
  fontWeight = FontWeight.Bold,
  fontSize = 18.sp,
  lineHeight = 22.sp,
  letterSpacing = (-0.25).sp,
  fontFeatureSettings = "tnum",
)

val ScoreSmallStyle = TextStyle(
  fontFamily = SplineSansMonoFamily,
  fontWeight = FontWeight.SemiBold,
  fontSize = 16.sp,
  lineHeight = 20.sp,
  letterSpacing = (-0.15).sp,
  fontFeatureSettings = "tnum",
)

val GlassBlastTypography = Typography(
  displayLarge = TextStyle(
    fontFamily = WixMadeforDisplayFamily,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 40.sp,
    lineHeight = 44.sp,
    letterSpacing = (-0.5).sp,
  ),
  headlineLarge = TextStyle(
    fontFamily = WixMadeforDisplayFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 32.sp,
    lineHeight = 38.sp,
    letterSpacing = (-0.25).sp,
  ),
  headlineMedium = TextStyle(
    fontFamily = WixMadeforDisplayFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 24.sp,
    lineHeight = 30.sp,
    letterSpacing = (-0.15).sp,
  ),
  titleLarge = TextStyle(
    fontFamily = InstrumentSansFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 20.sp,
    lineHeight = 26.sp,
  ),
  titleMedium = TextStyle(
    fontFamily = InstrumentSansFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 16.sp,
    lineHeight = 22.sp,
  ),
  bodyLarge = TextStyle(
    fontFamily = InstrumentSansFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 16.sp,
    lineHeight = 24.sp,
  ),
  bodyMedium = TextStyle(
    fontFamily = InstrumentSansFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 14.sp,
    lineHeight = 20.sp,
  ),
  labelLarge = TextStyle(
    fontFamily = InstrumentSansFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.1.sp,
  ),
  labelSmall = TextStyle(
    fontFamily = InstrumentSansFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.2.sp,
  ),
)
