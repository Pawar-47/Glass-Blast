package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GlassColor
import com.example.ui.theme.AmberDeep
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberMid
import com.example.ui.theme.AmberTop
import com.example.ui.theme.AmethystDeep
import com.example.ui.theme.AmethystGlow
import com.example.ui.theme.AmethystMid
import com.example.ui.theme.AmethystTop
import com.example.ui.theme.CosmicBgDeep
import com.example.ui.theme.CosmicBgMid
import com.example.ui.theme.CosmicBgTop
import com.example.ui.theme.CyanDeep
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.CyanMid
import com.example.ui.theme.CyanTop
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.EmeraldMid
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldTop
import com.example.ui.theme.MagentaBloom
import com.example.ui.theme.MetalRimChrome
import com.example.ui.theme.MetalRimHighlight
import com.example.ui.theme.MetalRimMid
import com.example.ui.theme.MetalRimShadow
import com.example.ui.theme.NeonGridGlow
import com.example.ui.theme.NeonGridLine
import com.example.ui.theme.ObsidianTrayOuterBottom
import com.example.ui.theme.ObsidianTrayOuterTop
import com.example.ui.theme.ObsidianTrayWellBottom
import com.example.ui.theme.ObsidianTrayWellTop
import com.example.ui.theme.ObsidianWellSocket
import com.example.ui.theme.RubyDeep
import com.example.ui.theme.RubyGlow
import com.example.ui.theme.RubyMid
import com.example.ui.theme.RubyTop
import com.example.ui.theme.SapphireDeep
import com.example.ui.theme.SapphireGlow
import com.example.ui.theme.SapphireMid
import com.example.ui.theme.SapphireTop
import com.example.ui.theme.SmokedHudFillBottom
import com.example.ui.theme.SmokedHudFillMid
import com.example.ui.theme.SmokedHudFillTop
import com.example.ui.theme.VioletGlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PurpleDreamBackground(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "bg_nebula")
  val drift by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 10000, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "nebula_drift",
  )

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(CosmicBgTop, CosmicBgMid, CosmicBgDeep),
        ),
      ),
  ) {
    // Reference-matched fantasy crystal mountain twilight backdrop
    Image(
      painter = painterResource(id = R.drawable.img_fantasy_mountain_bg_1796325888703),
      contentDescription = null,
      contentScale = ContentScale.Crop,
      modifier = Modifier
        .fillMaxSize()
        .alpha(0.94f),
    )

    // Animated radial board aura + floating bokeh light orbs
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height

      // Soft twilight tint preserving vibrant mountain & crystal details
      drawRect(
        brush = Brush.verticalGradient(
          colors = listOf(
            Color(0x380D0424),
            Color(0x0A13072B),
            Color(0x1413072B),
            Color(0x4A0D0424),
          ),
        ),
      )

      // Subtle radial glow behind center board area so glass blocks pop
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            Color(0x529333EA),
            Color(0x2A38BDF8),
            Color.Transparent,
          ),
          center = Offset(w * 0.5f, h * (0.48f + drift * 0.02f)),
          radius = w * 0.72f,
        ),
        center = Offset(w * 0.5f, h * (0.48f + drift * 0.02f)),
        radius = w * 0.72f,
      )

      // Soft out-of-focus bokeh light orbs
      data class BokehOrb(val x: Float, val y: Float, val rDp: Float, val color: Color)
      val bokehOrbs = listOf(
        BokehOrb(0.14f, 0.16f, 22f, VioletGlow),
        BokehOrb(0.84f, 0.13f, 16f, CyanTop),
        BokehOrb(0.10f, 0.44f, 28f, MagentaBloom),
        BokehOrb(0.91f, 0.38f, 24f, VioletGlow),
        BokehOrb(0.16f, 0.72f, 20f, CyanTop),
        BokehOrb(0.86f, 0.78f, 26f, MagentaBloom),
        BokehOrb(0.46f, 0.88f, 18f, AmberTop),
      )
      bokehOrbs.forEachIndexed { idx, orb ->
        val phase = (drift * PI * 2 + idx * 0.95).toFloat()
        val cy = h * orb.y + sin(phase) * 8.dp.toPx()
        val cx = w * orb.x + cos(phase * 0.7f) * 5.dp.toPx()
        val r = orb.rDp.dp.toPx()
        val pulse = 0.09f + 0.09f * (0.5f + 0.5f * sin(phase))
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              orb.color.copy(alpha = pulse * 1.4f),
              orb.color.copy(alpha = pulse * 0.5f),
              Color.Transparent,
            ),
            center = Offset(cx, cy),
            radius = r,
          ),
          radius = r,
          center = Offset(cx, cy),
        )
      }

      // Pinpoint micro-crystal dust sparkles
      val sparkles = listOf(
        Triple(0.12f, 0.11f, 2.2f),
        Triple(0.82f, 0.09f, 2.8f),
        Triple(0.20f, 0.31f, 1.8f),
        Triple(0.89f, 0.27f, 2.0f),
        Triple(0.07f, 0.60f, 2.5f),
        Triple(0.90f, 0.66f, 2.1f),
        Triple(0.24f, 0.86f, 2.0f),
        Triple(0.76f, 0.91f, 2.6f),
      )
      sparkles.forEachIndexed { idx, (sx, sy, sr) ->
        val pulse = 0.30f + 0.55f * (0.5f + 0.5f * sin((drift * PI * 2 + idx * 1.25).toFloat()))
        drawCircle(
          color = Color.White.copy(alpha = pulse),
          radius = sr.dp.toPx() * 0.65f,
          center = Offset(w * sx, h * sy),
        )
      }
    }

    content()
  }
}

@Composable
fun EmbossedArcadeText(
  text: String,
  style: TextStyle,
  color: Color,
  modifier: Modifier = Modifier,
  shadowColor: Color = Color(0xCC06020F),
  textAlign: TextAlign? = null,
  maxLines: Int = Int.MAX_VALUE,
  overflow: TextOverflow = TextOverflow.Clip,
) {
  Box(modifier = modifier) {
    Text(
      text = text,
      style = style,
      color = shadowColor,
      textAlign = textAlign,
      maxLines = maxLines,
      overflow = overflow,
      modifier = Modifier.offset(x = 0.dp, y = 1.5.dp),
    )
    Text(
      text = text,
      style = style,
      color = color,
      textAlign = textAlign,
      maxLines = maxLines,
      overflow = overflow,
    )
  }
}

@Composable
fun PurpleGlassCard(
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(16.dp),
  glowColor: Color = VioletGlow.copy(alpha = 0.30f),
  borderColor: Color = MetalRimHighlight,
  borderWidth: Dp = 1.5.dp,
  content: @Composable BoxScope.() -> Unit,
) {
  val cornerDp = if (shape == CircleShape) 32.dp else 18.dp
  Box(
    modifier = modifier
      .drawBehind {
        // Soft ambient drop shadow beneath glass-and-metal arcade panel
        drawRoundRect(
          color = Color.Black.copy(alpha = 0.55f),
          topLeft = Offset(0f, 4.dp.toPx()),
          size = Size(size.width, size.height + 2.dp.toPx()),
          cornerRadius = CornerRadius(cornerDp.toPx(), cornerDp.toPx()),
        )
        // Outer violet crystal halo
        if (glowColor != Color.Transparent) {
          drawRoundRect(
            color = glowColor,
            topLeft = Offset(-2.dp.toPx(), -1.dp.toPx()),
            size = Size(size.width + 4.dp.toPx(), size.height + 4.dp.toPx()),
            cornerRadius = CornerRadius((cornerDp + 2.dp).toPx(), (cornerDp + 2.dp).toPx()),
          )
        }
      }
      .clip(shape)
      .background(
        brush = Brush.verticalGradient(
          colors = listOf(
            Color(0x5CC084FC),
            Color(0x407E22CE),
            Color(0x643B0764),
          ),
        ),
      )
      .drawWithContent {
        // Top glossy inner meniscus highlight
        drawRect(
          brush = Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.24f), Color.Transparent),
            startY = 0f,
            endY = size.height * 0.28f,
          ),
          size = Size(size.width, size.height * 0.28f),
        )
        drawContent()
        // Subtle bottom inner bevel bounce light
        drawRect(
          brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, VioletGlow.copy(alpha = 0.16f)),
            startY = size.height * 0.80f,
            endY = size.height,
          ),
          topLeft = Offset(0f, size.height * 0.80f),
          size = Size(size.width, size.height * 0.20f),
        )
      }
      .border(
        width = borderWidth,
        brush = Brush.linearGradient(
          colors = listOf(
            borderColor,
            MetalRimChrome,
            MetalRimMid,
            MetalRimShadow,
          ),
          start = Offset.Zero,
          end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        ),
        shape = shape,
      ),
    content = content,
  )
}

/**
 * Sleek, recessed dark obsidian & smoked-glass tray with glowing neon grid lines
 * and metallic outer arcade bezel.
 */
@Composable
fun ObsidianBoardTray(
  columns: Int,
  rows: Int,
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 24.dp,
  trayPadding: Dp = 9.dp,
  content: @Composable BoxScope.() -> Unit,
) {
  val outerShape = RoundedCornerShape(cornerRadius)
  val innerRadius = (cornerRadius - 7.dp).coerceAtLeast(10.dp)
  val innerShape = RoundedCornerShape(innerRadius)

  Box(
    modifier = modifier
      .drawBehind {
        val w = size.width
        val h = size.height
        val cr = cornerRadius.toPx()

        // Radial neon glow behind the obsidian tray so the board and glass tiles pop
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              VioletGlow.copy(alpha = 0.42f),
              NeonGridGlow.copy(alpha = 0.18f),
              Color.Transparent,
            ),
            center = Offset(w * 0.5f, h * 0.5f),
            radius = maxOf(w, h) * 0.68f,
          ),
          center = Offset(w * 0.5f, h * 0.5f),
          radius = maxOf(w, h) * 0.68f,
        )

        // Realistic deep drop shadow beneath tray
        drawRoundRect(
          color = Color.Black.copy(alpha = 0.72f),
          topLeft = Offset(0f, 7.dp.toPx()),
          size = Size(w, h + 2.dp.toPx()),
          cornerRadius = CornerRadius(cr, cr),
        )
      }
      .clip(outerShape)
      .background(
        brush = Brush.linearGradient(
          colors = listOf(
            Color(0x70C084FC),
            Color(0x664C1D95),
            Color(0x991E0B3B),
          ),
          start = Offset.Zero,
          end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        ),
      )
      .border(
        width = 2.dp,
        brush = Brush.linearGradient(
          colors = listOf(
            Color.White.copy(alpha = 0.92f),
            MetalRimChrome,
            Color.White.copy(alpha = 0.72f),
            MetalRimMid,
          ),
          start = Offset.Zero,
          end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        ),
        shape = outerShape,
      )
      .padding(trayPadding),
  ) {
    // Inner recessed translucent indigo glass well with glowing neon grid lines
    Box(
      modifier = Modifier
        .fillMaxSize()
        .clip(innerShape)
        .background(
          brush = Brush.verticalGradient(
            colors = listOf(
              Color(0xAD1A0B3B),
              Color(0xBF12062B),
            ),
          ),
        )
        .drawBehind {
          val w = size.width
          val h = size.height
          val cellW = w / columns
          val cellH = h / rows

          // Subtle violet radial sheen in well center
          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(Color(0x367C3AED), Color.Transparent),
              center = Offset(w * 0.5f, h * 0.45f),
              radius = maxOf(w, h) * 0.58f,
            ),
            center = Offset(w * 0.5f, h * 0.45f),
            radius = maxOf(w, h) * 0.58f,
          )

          // Glowing neon hairline grid lines between cells
          val glowStroke = 2.5.dp.toPx()
          val lineStroke = 0.85.dp.toPx()
          for (c in 1 until columns) {
            val x = c * cellW
            drawLine(
              color = NeonGridGlow.copy(alpha = 0.14f),
              start = Offset(x, 0f),
              end = Offset(x, h),
              strokeWidth = glowStroke,
            )
            drawLine(
              color = NeonGridLine,
              start = Offset(x, 0f),
              end = Offset(x, h),
              strokeWidth = lineStroke,
            )
          }
          for (r in 1 until rows) {
            val y = r * cellH
            drawLine(
              color = NeonGridGlow.copy(alpha = 0.14f),
              start = Offset(0f, y),
              end = Offset(w, y),
              strokeWidth = glowStroke,
            )
            drawLine(
              color = NeonGridLine,
              start = Offset(0f, y),
              end = Offset(w, y),
              strokeWidth = lineStroke,
            )
          }

          // Micro glowing neon dots at grid intersections
          for (r in 1 until rows) {
            for (c in 1 until columns) {
              drawCircle(
                color = VioletGlow.copy(alpha = 0.40f),
                radius = 1.2.dp.toPx(),
                center = Offset(c * cellW, r * cellH),
              )
            }
          }
        }
        .drawWithContent {
          drawContent()
          // Recessed inner shadow rim around tray perimeter
          val cr = innerRadius.toPx()
          drawRoundRect(
            brush = Brush.verticalGradient(
              colors = listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent),
              startY = 0f,
              endY = 10.dp.toPx(),
            ),
            cornerRadius = CornerRadius(cr, cr),
          )
          drawRoundRect(
            color = VioletGlow.copy(alpha = 0.25f),
            cornerRadius = CornerRadius(cr, cr),
            style = Stroke(width = 1.dp.toPx()),
          )
        }
        .padding(3.dp),
      content = content,
    )
  }
}

@Composable
fun GlowingArcadeButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  content: @Composable RowScope.() -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed) 0.97f else 1f,
    animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
    label = "arcade_btn_scale",
  )

  val shape = CircleShape
  Box(
    modifier = modifier
      .scale(scale)
      .height(56.dp)
      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
      .drawBehind {
        // Soft drop shadow
        drawRoundRect(
          color = Color.Black.copy(alpha = 0.58f),
          topLeft = Offset(0f, 4.dp.toPx()),
          size = Size(size.width, size.height + 2.dp.toPx()),
          cornerRadius = CornerRadius(32.dp.toPx(), 32.dp.toPx()),
        )
        // Outer neon violet glow halo
        drawRoundRect(
          brush = Brush.radialGradient(
            colors = listOf(
              VioletGlow.copy(alpha = if (enabled) 0.72f else 0.20f),
              MagentaBloom.copy(alpha = if (enabled) 0.34f else 0.08f),
              Color.Transparent,
            ),
            center = Offset(size.width / 2f, size.height / 2f),
            radius = size.width * 0.68f,
          ),
          topLeft = Offset(-6.dp.toPx(), -4.dp.toPx()),
          size = Size(size.width + 12.dp.toPx(), size.height + 10.dp.toPx()),
          cornerRadius = CornerRadius(32.dp.toPx(), 32.dp.toPx()),
        )
      }
      .clip(shape)
      .background(
        brush = Brush.verticalGradient(
          colors = if (enabled) {
            listOf(
              Color(0xFFD8B4FE),
              Color(0xFFA855F7),
              Color(0xFF7E22CE),
              Color(0xFF4C1D95),
            )
          } else {
            listOf(
              Color(0x669333EA),
              Color(0x665B21B6),
            )
          },
        ),
      )
      .drawWithContent {
        // Top glossy meniscus highlight (40% height)
        drawRoundRect(
          brush = Brush.verticalGradient(
            colors = listOf(
              Color.White.copy(alpha = if (enabled) 0.62f else 0.20f),
              Color.White.copy(alpha = 0.05f),
            ),
            startY = 2.dp.toPx(),
            endY = size.height * 0.44f,
          ),
          topLeft = Offset(12.dp.toPx(), 2.dp.toPx()),
          size = Size((size.width - 24.dp.toPx()).coerceAtLeast(0f), size.height * 0.40f),
          cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
        )
        drawContent()
        // Inner lower bounce rim
        drawRoundRect(
          brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color(0x66F0ABFC)),
            startY = size.height * 0.74f,
            endY = size.height,
          ),
          cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
        )
      }
      .border(
        width = 2.dp,
        brush = Brush.verticalGradient(
          colors = listOf(
            Color.White.copy(alpha = 0.96f),
            MetalRimChrome,
            Color(0x993B0764),
          ),
        ),
        shape = shape,
      )
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(color = Color.White),
        enabled = enabled,
        onClick = onClick,
      )
      .padding(horizontal = 24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
      content = content,
    )
  }
}

@Composable
fun GlassPillButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  content: @Composable RowScope.() -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed) 0.96f else 1f,
    animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
    label = "pill_btn_scale",
  )

  val shape = CircleShape
  Box(
    modifier = modifier
      .scale(scale)
      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
      .drawBehind {
        drawRoundRect(
          color = Color.Black.copy(alpha = 0.48f),
          topLeft = Offset(0f, 3.dp.toPx()),
          size = Size(size.width, size.height + 1.dp.toPx()),
          cornerRadius = CornerRadius(28.dp.toPx(), 28.dp.toPx()),
        )
      }
      .clip(shape)
      .background(
        brush = Brush.verticalGradient(
          colors = listOf(
            Color(0x66A855F7),
            Color(0x704C1D95),
            Color(0x991E0B3B),
          ),
        ),
      )
      .drawWithContent {
        drawRoundRect(
          brush = Brush.verticalGradient(
            colors = listOf(
              Color.White.copy(alpha = if (enabled) 0.38f else 0.12f),
              Color.Transparent,
            ),
            startY = 2.dp.toPx(),
            endY = size.height * 0.42f,
          ),
          topLeft = Offset(8.dp.toPx(), 2.dp.toPx()),
          size = Size((size.width - 16.dp.toPx()).coerceAtLeast(0f), size.height * 0.38f),
          cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
        )
        drawContent()
      }
      .border(
        width = 1.5.dp,
        brush = Brush.verticalGradient(
          colors = listOf(
            Color.White.copy(alpha = if (enabled) 0.88f else 0.35f),
            MetalRimMid.copy(alpha = if (enabled) 0.85f else 0.25f),
          ),
        ),
        shape = shape,
      )
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(color = Color.White),
        enabled = enabled,
        onClick = onClick,
      )
      .padding(horizontal = 16.dp),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
      content = content,
    )
  }
}

@Composable
fun GlassIconButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  isActive: Boolean = true,
  content: @Composable BoxScope.() -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed) 0.93f else 1f,
    animationSpec = spring(dampingRatio = 0.65f, stiffness = 520f),
    label = "icon_btn_scale",
  )

  PurpleGlassCard(
    modifier = modifier
      .scale(scale)
      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
      .clip(CircleShape)
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(color = Color.White),
        onClick = onClick,
      ),
    shape = CircleShape,
    glowColor = if (isActive) VioletGlow.copy(alpha = 0.44f) else Color.Transparent,
    borderColor = if (isActive) Color.White.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.42f),
    content = content,
  )
}

@Composable
fun BoardWellCell(
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val corner = CornerRadius(5.dp.toPx(), 5.dp.toPx())

    // Translucent smoked-indigo crystal socket base
    drawRoundRect(
      color = Color(0x662E1563),
      cornerRadius = corner,
    )

    // Subtle recessed inner top-left cast shadow
    drawRoundRect(
      brush = Brush.linearGradient(
        colors = listOf(
          Color(0x52070212),
          Color(0x1C070212),
          Color.Transparent,
        ),
        start = Offset.Zero,
        end = Offset(w * 0.72f, h * 0.72f),
      ),
      cornerRadius = corner,
    )

    // Soft smoked-glass rim catchlight
    drawRoundRect(
      brush = Brush.linearGradient(
        colors = listOf(Color.White.copy(alpha = 0.08f), VioletGlow.copy(alpha = 0.20f)),
        start = Offset.Zero,
        end = Offset(w, h),
      ),
      cornerRadius = corner,
      style = Stroke(width = 0.85.dp.toPx()),
    )
  }
}

@Composable
fun PreviewCell(
  isValid: Boolean,
  modifier: Modifier = Modifier,
) {
  val accentColor = if (isValid) EmeraldSuccess else RubyTop
  Canvas(modifier = modifier) {
    val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())
    drawRoundRect(
      brush = Brush.radialGradient(
        colors = listOf(
          accentColor.copy(alpha = 0.40f),
          accentColor.copy(alpha = 0.18f),
        ),
        center = Offset(size.width / 2f, size.height / 2f),
        radius = size.width * 0.7f,
      ),
      cornerRadius = corner,
    )
    drawRoundRect(
      color = accentColor.copy(alpha = 0.96f),
      cornerRadius = corner,
      style = Stroke(
        width = 2.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 3.dp.toPx()), 0f),
      ),
    )
  }
}

/**
 * Thick, beveled, translucent 3D crystal glass tile with realistic light refraction,
 * mitered chamfer bevel facets, glossy specular highlights, and internal caustics.
 */
@Composable
fun GlassBlockCell(
  glassColor: GlassColor,
  modifier: Modifier = Modifier,
  showFacetSymbol: Boolean = true,
  isLineReady: Boolean = false,
  alpha: Float = 1f,
) {
  val (topColor, midColor, deepColor, glowColor) = when (glassColor) {
    GlassColor.SAPPHIRE -> QuadColors(SapphireTop, SapphireMid, SapphireDeep, SapphireGlow)
    GlassColor.RUBY -> QuadColors(RubyTop, RubyMid, RubyDeep, RubyGlow)
    GlassColor.AMBER -> QuadColors(AmberTop, AmberMid, AmberDeep, AmberGlow)
    GlassColor.EMERALD -> QuadColors(EmeraldTop, EmeraldMid, EmeraldDeep, EmeraldGlow)
    GlassColor.AMETHYST -> QuadColors(AmethystTop, AmethystMid, AmethystDeep, AmethystGlow)
    GlassColor.CYAN -> QuadColors(CyanTop, CyanMid, CyanDeep, CyanGlow)
  }

  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val radius = (w * 0.16f).coerceIn(2.5.dp.toPx(), 7.dp.toPx())
    val corner = CornerRadius(radius, radius)

    // 1. Soft dark depth drop shadow + jewel ambient bloom
    drawRoundRect(
      color = Color.Black.copy(alpha = 0.46f * alpha),
      topLeft = Offset(0.5.dp.toPx(), 1.8.dp.toPx()),
      size = Size(w, h),
      cornerRadius = corner,
    )
    val glowAlpha = if (isLineReady) 0.92f else 0.45f
    drawRoundRect(
      color = (if (isLineReady) VioletGlow else glowColor).copy(alpha = glowAlpha * alpha),
      topLeft = Offset(-1.8.dp.toPx(), -1.5.dp.toPx()),
      size = Size(w + 3.6.dp.toPx(), h + 3.6.dp.toPx()),
      cornerRadius = CornerRadius(radius + 2.dp.toPx(), radius + 2.dp.toPx()),
    )

    // Clip interior optical layers to rounded crystal shape
    val outerPath = Path().apply {
      addRoundRect(
        androidx.compose.ui.geometry.RoundRect(
          left = 0f,
          top = 0f,
          right = w,
          bottom = h,
          cornerRadius = corner,
        ),
      )
    }

    clipPath(outerPath) {
      // 2. Translucent jewel glass core gradient
      drawRect(
        brush = Brush.linearGradient(
          colors = listOf(
            topColor.copy(alpha = 0.94f * alpha),
            midColor.copy(alpha = 0.92f * alpha),
            deepColor.copy(alpha = 0.96f * alpha),
          ),
          start = Offset(0f, 0f),
          end = Offset(w * 0.9f, h),
        ),
      )

      // 3. Internal caustics & refracted light pool (brighter near lower-right crystal exit)
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            Color.White.copy(alpha = 0.34f * alpha),
            topColor.copy(alpha = 0.48f * alpha),
            Color.Transparent,
          ),
          center = Offset(w * 0.68f, h * 0.70f),
          radius = w * 0.56f,
        ),
        center = Offset(w * 0.68f, h * 0.70f),
        radius = w * 0.56f,
      )

      // Diagonal caustic refraction band
      val causticRibbon = Path().apply {
        moveTo(w * 0.08f, h * 0.62f)
        lineTo(w * 0.62f, h * 0.08f)
        lineTo(w * 0.86f, h * 0.08f)
        lineTo(w * 0.24f, h * 0.86f)
        close()
      }
      drawPath(
        path = causticRibbon,
        brush = Brush.linearGradient(
          colors = listOf(
            Color.White.copy(alpha = 0.02f),
            Color.White.copy(alpha = 0.20f * alpha),
            Color.White.copy(alpha = 0.02f),
          ),
          start = Offset(0f, 0f),
          end = Offset(w, h),
        ),
      )

      // 4. 4-sided 3D chamfered bevel facets (deep mitered trapezoids for crystal gem thickness)
      val bevel = (w * 0.185f).coerceIn(2.dp.toPx(), 7.dp.toPx())

      // Top chamfer facet
      val topBevel = Path().apply {
        moveTo(0f, 0f)
        lineTo(w, 0f)
        lineTo(w - bevel, bevel)
        lineTo(bevel, bevel)
        close()
      }
      drawPath(
        path = topBevel,
        brush = Brush.verticalGradient(
          colors = listOf(
            Color.White.copy(alpha = 0.78f * alpha),
            Color.White.copy(alpha = 0.24f * alpha),
          ),
          startY = 0f,
          endY = bevel,
        ),
      )

      // Left chamfer facet
      val leftBevel = Path().apply {
        moveTo(0f, 0f)
        lineTo(bevel, bevel)
        lineTo(bevel, h - bevel)
        lineTo(0f, h)
        close()
      }
      drawPath(
        path = leftBevel,
        brush = Brush.horizontalGradient(
          colors = listOf(
            Color.White.copy(alpha = 0.60f * alpha),
            Color.White.copy(alpha = 0.14f * alpha),
          ),
          startX = 0f,
          endX = bevel,
        ),
      )

      // Right shadow chamfer facet
      val rightBevel = Path().apply {
        moveTo(w, 0f)
        lineTo(w, h)
        lineTo(w - bevel, h - bevel)
        lineTo(w - bevel, bevel)
        close()
      }
      drawPath(
        path = rightBevel,
        brush = Brush.horizontalGradient(
          colors = listOf(
            Color.Black.copy(alpha = 0.10f * alpha),
            Color.Black.copy(alpha = 0.38f * alpha),
          ),
          startX = w - bevel,
          endX = w,
        ),
      )

      // Bottom shadow chamfer facet
      val bottomBevel = Path().apply {
        moveTo(bevel, h - bevel)
        lineTo(w - bevel, h - bevel)
        lineTo(w, h)
        lineTo(0f, h)
        close()
      }
      drawPath(
        path = bottomBevel,
        brush = Brush.verticalGradient(
          colors = listOf(
            Color.Black.copy(alpha = 0.14f * alpha),
            Color.Black.copy(alpha = 0.54f * alpha),
          ),
          startY = h - bevel,
          endY = h,
        ),
      )

      // 5. Curved glossy specular dome highlight across upper crystal table
      val glossPath = Path().apply {
        moveTo(bevel * 0.9f, bevel * 0.9f)
        lineTo(w - bevel * 0.9f, bevel * 0.9f)
        quadraticTo(
          w * 0.68f,
          h * 0.32f,
          bevel * 0.9f,
          h * 0.42f,
        )
        close()
      }
      drawPath(
        path = glossPath,
        brush = Brush.verticalGradient(
          colors = listOf(
            Color.White.copy(alpha = 0.44f * alpha),
            Color.White.copy(alpha = 0.04f * alpha),
          ),
          startY = bevel,
          endY = h * 0.42f,
        ),
      )

      // Crisp top-left specular catchlight glint
      if (w >= 12.dp.toPx()) {
        drawCircle(
          color = Color.White.copy(alpha = 0.85f * alpha),
          radius = (w * 0.055f).coerceIn(1.dp.toPx(), 2.2.dp.toPx()),
          center = Offset(bevel * 1.15f, bevel * 1.15f),
        )
      }

      // 6. Inner table facet rim & diagonal miter crease glints
      val innerW = (w - bevel * 2f).coerceAtLeast(0f)
      val innerH = (h - bevel * 2f).coerceAtLeast(0f)
      if (innerW > 2f && innerH > 2f) {
        drawRoundRect(
          color = Color.White.copy(alpha = (if (isLineReady) 0.90f else 0.62f) * alpha),
          topLeft = Offset(bevel, bevel),
          size = Size(innerW, innerH),
          cornerRadius = CornerRadius((radius * 0.45f).coerceAtLeast(1.5f)),
          style = Stroke(width = 1.dp.toPx()),
        )
        val creaseAlpha = 0.34f * alpha
        val creaseStroke = 0.85.dp.toPx()
        drawLine(Color.White.copy(alpha = creaseAlpha), Offset(0f, 0f), Offset(bevel, bevel), strokeWidth = creaseStroke)
        drawLine(Color.White.copy(alpha = creaseAlpha * 0.8f), Offset(w, 0f), Offset(w - bevel, bevel), strokeWidth = creaseStroke)
        drawLine(Color.White.copy(alpha = creaseAlpha * 0.65f), Offset(0f, h), Offset(bevel, h - bevel), strokeWidth = creaseStroke)
        drawLine(Color.Black.copy(alpha = 0.28f * alpha), Offset(w, h), Offset(w - bevel, h - bevel), strokeWidth = creaseStroke)
      }
    }

    // 7. Subtle etched jewel facet watermark inside the crystal table (when enabled)
    if (showFacetSymbol && w >= 14.dp.toPx()) {
      val cx = w / 2f
      val cy = h / 2f
      val r = w * 0.20f
      val facetColor = Color.White.copy(alpha = 0.20f * alpha)
      val stroke = Stroke(width = 1.05.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
      when (glassColor) {
        GlassColor.SAPPHIRE -> {
          val p = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r, cy)
            lineTo(cx, cy + r)
            lineTo(cx - r, cy)
            close()
          }
          drawPath(p, color = facetColor, style = stroke)
        }
        GlassColor.RUBY -> {
          val p = Path().apply {
            val k = r * 0.55f
            moveTo(cx - k, cy - r)
            lineTo(cx + k, cy - r)
            lineTo(cx + r, cy - k)
            lineTo(cx + r, cy + k)
            lineTo(cx + k, cy + r)
            lineTo(cx - k, cy + r)
            lineTo(cx - r, cy + k)
            lineTo(cx - r, cy - k)
            close()
          }
          drawPath(p, color = facetColor, style = stroke)
        }
        GlassColor.AMBER -> {
          val p = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r * 0.92f, cy + r * 0.78f)
            lineTo(cx - r * 0.92f, cy + r * 0.78f)
            close()
          }
          drawPath(p, color = facetColor, style = stroke)
        }
        GlassColor.EMERALD -> {
          val p = Path().apply {
            for (i in 0 until 6) {
              val angle = (i * 60.0 - 30.0) * PI / 180.0
              val px = cx + r * cos(angle).toFloat()
              val py = cy + r * sin(angle).toFloat()
              if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
          }
          drawPath(p, color = facetColor, style = stroke)
        }
        GlassColor.AMETHYST -> {
          val p = Path().apply {
            val inner = r * 0.38f
            moveTo(cx, cy - r)
            lineTo(cx + inner, cy - inner)
            lineTo(cx + r, cy)
            lineTo(cx + inner, cy + inner)
            lineTo(cx, cy + r)
            lineTo(cx - inner, cy + inner)
            lineTo(cx - r, cy)
            lineTo(cx - inner, cy - inner)
            close()
          }
          drawPath(p, color = facetColor, style = stroke)
        }
        GlassColor.CYAN -> {
          drawCircle(
            color = facetColor,
            radius = r * 0.85f,
            center = Offset(cx, cy),
            style = stroke,
          )
        }
      }
    }

    // 8. Crisp outer crystal rim highlight (bright top-left, subtle dark bottom-right)
    drawRoundRect(
      brush = Brush.linearGradient(
        colors = listOf(
          Color.White.copy(alpha = 0.92f * alpha),
          Color.White.copy(alpha = 0.38f * alpha),
          Color.Black.copy(alpha = 0.45f * alpha),
        ),
        start = Offset.Zero,
        end = Offset(w, h),
      ),
      cornerRadius = corner,
      style = Stroke(width = 1.2.dp.toPx()),
    )
  }
}

private data class QuadColors(
  val top: Color,
  val mid: Color,
  val deep: Color,
  val glow: Color,
)
