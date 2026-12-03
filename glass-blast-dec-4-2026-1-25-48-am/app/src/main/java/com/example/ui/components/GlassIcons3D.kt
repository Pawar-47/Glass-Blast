package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.model.GlassColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun Trophy3DIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.size(26.dp)) {
    val w = size.width
    val h = size.height
    val goldBrush = Brush.verticalGradient(
      colors = listOf(Color(0xFFFFFBEB), Color(0xFFFDE047), Color(0xFFF59E0B), Color(0xFFB45309)),
    )

    // Left & right handles
    val leftHandle = Path().apply {
      moveTo(w * 0.26f, h * 0.24f)
      cubicTo(w * 0.06f, h * 0.24f, w * 0.08f, h * 0.54f, w * 0.28f, h * 0.54f)
    }
    val rightHandle = Path().apply {
      moveTo(w * 0.74f, h * 0.24f)
      cubicTo(w * 0.94f, h * 0.24f, w * 0.92f, h * 0.54f, w * 0.72f, h * 0.54f)
    }
    drawPath(leftHandle, color = Color(0xFFFBBF24), style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round))
    drawPath(rightHandle, color = Color(0xFFD97706), style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round))

    // Cup body
    val cup = Path().apply {
      moveTo(w * 0.24f, h * 0.14f)
      lineTo(w * 0.76f, h * 0.14f)
      cubicTo(w * 0.76f, h * 0.54f, w * 0.64f, h * 0.68f, w * 0.50f, h * 0.68f)
      cubicTo(w * 0.36f, h * 0.68f, w * 0.24f, h * 0.54f, w * 0.24f, h * 0.14f)
      close()
    }
    drawPath(cup, brush = goldBrush)
    drawPath(cup, color = Color(0xFFFEF3C7), style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round))

    // Glossy white specular ribbon on cup
    drawRoundRect(
      color = Color.White.copy(alpha = 0.50f),
      topLeft = Offset(w * 0.32f, h * 0.20f),
      size = Size(w * 0.11f, h * 0.30f),
      cornerRadius = CornerRadius(4f, 4f),
    )

    // Stem & stepped base
    drawRect(
      brush = goldBrush,
      topLeft = Offset(w * 0.43f, h * 0.66f),
      size = Size(w * 0.14f, h * 0.15f),
    )
    drawRoundRect(
      brush = goldBrush,
      topLeft = Offset(w * 0.28f, h * 0.79f),
      size = Size(w * 0.44f, h * 0.13f),
      cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
    )
    drawRoundRect(
      color = Color(0xFFFEF3C7),
      topLeft = Offset(w * 0.28f, h * 0.79f),
      size = Size(w * 0.44f, h * 0.13f),
      cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
      style = Stroke(width = 0.8.dp.toPx()),
    )
  }
}

@Composable
fun Star3DIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.size(24.dp)) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val outerR = size.minDimension * 0.46f
    val innerR = outerR * 0.45f
    val starPath = Path().apply {
      for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerR else innerR
        val angle = (-90.0 + i * 36.0) * PI / 180.0
        val px = cx + r * cos(angle).toFloat()
        val py = cy + r * sin(angle).toFloat()
        if (i == 0) moveTo(px, py) else lineTo(px, py)
      }
      close()
    }

    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(Color(0x66FACC15), Color.Transparent),
        center = Offset(cx, cy),
        radius = outerR * 1.25f,
      ),
      radius = outerR * 1.25f,
      center = Offset(cx, cy),
    )

    drawPath(
      path = starPath,
      brush = Brush.verticalGradient(
        colors = listOf(Color(0xFFFFFBEB), Color(0xFFFDE047), Color(0xFFF59E0B), Color(0xFFB45309)),
      ),
    )

    // Upper-left facet sheen for 3D bevel
    val topFacet = Path().apply {
      moveTo(cx, cy - outerR)
      val r1Angle = (-90.0 + 36.0) * PI / 180.0
      val r9Angle = (-90.0 - 36.0) * PI / 180.0
      lineTo(cx + innerR * cos(r1Angle).toFloat(), cy + innerR * sin(r1Angle).toFloat())
      lineTo(cx, cy)
      lineTo(cx + innerR * cos(r9Angle).toFloat(), cy + innerR * sin(r9Angle).toFloat())
      close()
    }
    drawPath(topFacet, color = Color.White.copy(alpha = 0.42f))
    drawPath(starPath, color = Color(0xFFFEF3C7), style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round))
  }
}

@Composable
fun Flame3DIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.size(22.dp)) {
    val w = size.width
    val h = size.height
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(Color(0x66FB923C), Color.Transparent),
        center = Offset(w * 0.5f, h * 0.56f),
        radius = w * 0.55f,
      ),
      radius = w * 0.55f,
      center = Offset(w * 0.5f, h * 0.56f),
    )
    val outer = Path().apply {
      moveTo(w * 0.52f, h * 0.08f)
      cubicTo(w * 0.80f, h * 0.30f, w * 0.84f, h * 0.60f, w * 0.72f, h * 0.80f)
      cubicTo(w * 0.62f, h * 0.94f, w * 0.38f, h * 0.94f, w * 0.28f, h * 0.80f)
      cubicTo(w * 0.16f, h * 0.62f, w * 0.24f, h * 0.36f, w * 0.36f, h * 0.28f)
      cubicTo(w * 0.34f, h * 0.40f, w * 0.42f, h * 0.46f, w * 0.44f, h * 0.46f)
      cubicTo(w * 0.40f, h * 0.32f, w * 0.44f, h * 0.18f, w * 0.52f, h * 0.08f)
      close()
    }
    drawPath(
      path = outer,
      brush = Brush.verticalGradient(
        colors = listOf(Color(0xFFFEF08A), Color(0xFFFB923C), Color(0xFFE11D48)),
      ),
    )
    val inner = Path().apply {
      moveTo(w * 0.50f, h * 0.44f)
      cubicTo(w * 0.65f, h * 0.58f, w * 0.66f, h * 0.78f, w * 0.50f, h * 0.86f)
      cubicTo(w * 0.34f, h * 0.78f, w * 0.35f, h * 0.58f, w * 0.50f, h * 0.44f)
      close()
    }
    drawPath(inner, color = Color(0xFFFEF9C3))
  }
}

@Composable
fun JourneyPath3DIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.size(32.dp)) {
    val w = size.width
    val h = size.height
    // Winding glowing crystal path
    val ribbon = Path().apply {
      moveTo(w * 0.16f, h * 0.92f)
      cubicTo(w * 0.26f, h * 0.76f, w * 0.74f, h * 0.74f, w * 0.48f, h * 0.56f)
      cubicTo(w * 0.32f, h * 0.46f, w * 0.64f, h * 0.40f, w * 0.68f, h * 0.40f)
      lineTo(w * 0.74f, h * 0.42f)
      cubicTo(w * 0.50f, h * 0.48f, w * 0.48f, h * 0.56f, w * 0.64f, h * 0.66f)
      cubicTo(w * 0.84f, h * 0.78f, w * 0.46f, h * 0.86f, w * 0.42f, h * 0.92f)
      close()
    }
    drawPath(
      path = ribbon,
      brush = Brush.verticalGradient(
        colors = listOf(Color(0xFFC084FC), Color(0xFFF3E8FF), Color.White),
      ),
    )
    drawPath(ribbon, color = Color.White, style = Stroke(width = 0.8.dp.toPx()))
    // Gold flag pole & pennant
    drawLine(
      color = Color(0xFFFDE68A),
      start = Offset(w * 0.54f, h * 0.12f),
      end = Offset(w * 0.54f, h * 0.52f),
      strokeWidth = 2.2.dp.toPx(),
      cap = StrokeCap.Round,
    )
    val flag = Path().apply {
      moveTo(w * 0.55f, h * 0.12f)
      lineTo(w * 0.86f, h * 0.23f)
      lineTo(w * 0.55f, h * 0.35f)
      close()
    }
    drawPath(
      path = flag,
      brush = Brush.linearGradient(
        colors = listOf(Color(0xFFFEF08A), Color(0xFFF59E0B), Color(0xFFD97706)),
      ),
    )
    drawPath(flag, color = Color(0xFFFFFBEB), style = Stroke(width = 0.8.dp.toPx()))
  }
}

@Composable
fun DailyCalendar3DIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.size(30.dp)) {
    val w = size.width
    val h = size.height
    val goldBrush = Brush.verticalGradient(
      colors = listOf(Color(0xFFFEF08A), Color(0xFFF59E0B), Color(0xFFB45309)),
    )
    drawRoundRect(
      brush = goldBrush,
      topLeft = Offset(w * 0.12f, h * 0.18f),
      size = Size(w * 0.76f, h * 0.70f),
      cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
    )
    drawRoundRect(
      color = Color(0xFF4C1D95).copy(alpha = 0.72f),
      topLeft = Offset(w * 0.18f, h * 0.38f),
      size = Size(w * 0.64f, h * 0.44f),
      cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
    )
    // Binding rings
    drawRoundRect(
      color = Color(0xFFFFFBEB),
      topLeft = Offset(w * 0.28f, h * 0.08f),
      size = Size(w * 0.10f, h * 0.18f),
      cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
    )
    drawRoundRect(
      color = Color(0xFFFFFBEB),
      topLeft = Offset(w * 0.62f, h * 0.08f),
      size = Size(w * 0.10f, h * 0.18f),
      cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
    )
    // Inner star
    val cx = w * 0.50f
    val cy = h * 0.60f
    val outerR = w * 0.17f
    val innerR = outerR * 0.46f
    val star = Path().apply {
      for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerR else innerR
        val a = (-90.0 + i * 36.0) * PI / 180.0
        val px = cx + r * cos(a).toFloat()
        val py = cy + r * sin(a).toFloat()
        if (i == 0) moveTo(px, py) else lineTo(px, py)
      }
      close()
    }
    drawPath(star, color = Color(0xFFFDE047))
    drawRoundRect(
      color = Color(0xFFFFFBEB),
      topLeft = Offset(w * 0.12f, h * 0.18f),
      size = Size(w * 0.76f, h * 0.70f),
      cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
      style = Stroke(width = 1.1.dp.toPx()),
    )
  }
}

@Composable
fun LotusZen3DIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.size(32.dp)) {
    val w = size.width
    val h = size.height
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(Color(0x66F472B6), Color.Transparent),
        center = Offset(w * 0.5f, h * 0.56f),
        radius = w * 0.52f,
      ),
      radius = w * 0.52f,
      center = Offset(w * 0.5f, h * 0.56f),
    )
    val petalBrush = Brush.verticalGradient(
      colors = listOf(Color(0xFFFFF1F2), Color(0xFFF472B6), Color(0xFF9333EA)),
    )
    val sideBrush = Brush.verticalGradient(
      colors = listOf(Color(0xFFFCE7F3), Color(0xFFE879F9), Color(0xFF7E22CE)),
    )
    // Outer left & right petals
    val leftLow = Path().apply {
      moveTo(w * 0.50f, h * 0.78f)
      cubicTo(w * 0.24f, h * 0.80f, w * 0.08f, h * 0.68f, w * 0.06f, h * 0.52f)
      cubicTo(w * 0.24f, h * 0.54f, w * 0.38f, h * 0.64f, w * 0.50f, h * 0.78f)
      close()
    }
    val rightLow = Path().apply {
      moveTo(w * 0.50f, h * 0.78f)
      cubicTo(w * 0.76f, h * 0.80f, w * 0.92f, h * 0.68f, w * 0.94f, h * 0.52f)
      cubicTo(w * 0.76f, h * 0.54f, w * 0.62f, h * 0.64f, w * 0.50f, h * 0.78f)
      close()
    }
    drawPath(leftLow, brush = sideBrush)
    drawPath(rightLow, brush = sideBrush)

    // Mid petals
    val leftMid = Path().apply {
      moveTo(w * 0.50f, h * 0.78f)
      cubicTo(w * 0.28f, h * 0.70f, w * 0.16f, h * 0.48f, w * 0.20f, h * 0.28f)
      cubicTo(w * 0.36f, h * 0.38f, w * 0.44f, h * 0.56f, w * 0.50f, h * 0.78f)
      close()
    }
    val rightMid = Path().apply {
      moveTo(w * 0.50f, h * 0.78f)
      cubicTo(w * 0.72f, h * 0.70f, w * 0.84f, h * 0.48f, w * 0.80f, h * 0.28f)
      cubicTo(w * 0.64f, h * 0.38f, w * 0.56f, h * 0.56f, w * 0.50f, h * 0.78f)
      close()
    }
    drawPath(leftMid, brush = petalBrush)
    drawPath(rightMid, brush = petalBrush)
    drawPath(leftMid, color = Color.White.copy(alpha = 0.75f), style = Stroke(width = 0.7.dp.toPx()))
    drawPath(rightMid, color = Color.White.copy(alpha = 0.75f), style = Stroke(width = 0.7.dp.toPx()))

    // Center lotus crown petal
    val centerPetal = Path().apply {
      moveTo(w * 0.50f, h * 0.12f)
      cubicTo(w * 0.66f, h * 0.32f, w * 0.66f, h * 0.58f, w * 0.50f, h * 0.78f)
      cubicTo(w * 0.34f, h * 0.58f, w * 0.34f, h * 0.32f, w * 0.50f, h * 0.12f)
      close()
    }
    drawPath(centerPetal, brush = petalBrush)
    drawPath(centerPetal, color = Color.White, style = Stroke(width = 0.9.dp.toPx()))
  }
}

@Composable
fun FallingBlocksMiniIcon(
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.size(28.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        GlassBlockCell(
          glassColor = GlassColor.SAPPHIRE,
          showFacetSymbol = false,
          modifier = Modifier.size(11.dp),
        )
        Spacer(modifier = Modifier.size(11.dp))
      }
      Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        GlassBlockCell(
          glassColor = GlassColor.SAPPHIRE,
          showFacetSymbol = false,
          modifier = Modifier.size(11.dp),
        )
        GlassBlockCell(
          glassColor = GlassColor.RUBY,
          showFacetSymbol = false,
          modifier = Modifier.size(11.dp),
        )
      }
    }
  }
}

@Composable
fun PlayTriangle3DIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.size(24.dp)) {
    val w = size.width
    val h = size.height
    val tri = Path().apply {
      moveTo(w * 0.22f, h * 0.14f)
      lineTo(w * 0.86f, h * 0.50f)
      lineTo(w * 0.22f, h * 0.86f)
      close()
    }
    drawPath(
      path = tri,
      brush = Brush.verticalGradient(
        colors = listOf(Color.White, Color(0xFFE9D5FF)),
      ),
    )
    drawPath(tri, color = Color.White, style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round))
  }
}
