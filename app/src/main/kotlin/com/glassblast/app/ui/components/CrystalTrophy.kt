package com.glassblast.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * A hand-rendered crystal trophy for the results screen.
 *
 * This is deliberately artwork, not a gameplay widget: its gold body, amethyst centre,
 * dimensional handles and pedestal are drawn independently of the score or reward logic.
 */
@androidx.compose.runtime.Composable
fun CrystalTrophy(
    stars: Int,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .width(148.dp)
            .height(122.dp)
            .semantics {
                contentDescription = "Crystal trophy, ${stars.coerceIn(0, 3)} of 3 stars"
            },
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f

        // Violet atmospheric halo and a soft floor reflection.
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x887C3AED), Color(0x337C3AED), Color.Transparent),
                center = Offset(cx, h * 0.43f),
                radius = h * 0.48f,
            ),
            radius = h * 0.48f,
            center = Offset(cx, h * 0.43f),
        )
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x667C3AED), Color.Transparent),
                center = Offset(cx, h * 0.91f),
                radius = w * 0.27f,
            ),
            topLeft = Offset(w * 0.22f, h * 0.83f),
            size = androidx.compose.ui.geometry.Size(w * 0.56f, h * 0.15f),
        )

        // Handles sit behind the bowl and use a bright inner edge plus a dark outer edge.
        val leftHandle = Path().apply {
            moveTo(w * 0.27f, h * 0.27f)
            cubicTo(w * 0.04f, h * 0.18f, w * 0.08f, h * 0.59f, w * 0.36f, h * 0.57f)
        }
        val rightHandle = Path().apply {
            moveTo(w * 0.73f, h * 0.27f)
            cubicTo(w * 0.96f, h * 0.18f, w * 0.92f, h * 0.59f, w * 0.64f, h * 0.57f)
        }
        listOf(leftHandle, rightHandle).forEach { handle ->
            drawPath(handle, Color(0xFF8A4B12), style = Stroke(width = w * 0.075f, cap = StrokeCap.Round))
            drawPath(handle, Color(0xFFFFE7A3), style = Stroke(width = w * 0.034f, cap = StrokeCap.Round))
            drawPath(handle, Color(0xFFFFF7D6).copy(alpha = 0.72f), style = Stroke(width = w * 0.012f, cap = StrokeCap.Round))
        }

        // Bowl silhouette: a tapered, faceted cup with a dark lower bevel.
        val bowl = Path().apply {
            moveTo(w * 0.23f, h * 0.20f)
            cubicTo(w * 0.25f, h * 0.43f, w * 0.34f, h * 0.62f, w * 0.44f, h * 0.68f)
            lineTo(w * 0.56f, h * 0.68f)
            cubicTo(w * 0.66f, h * 0.62f, w * 0.75f, h * 0.43f, w * 0.77f, h * 0.20f)
            close()
        }
        drawPath(
            bowl,
            Brush.linearGradient(
                colors = listOf(Color(0xFFFFF2B8), Color(0xFFF7C65B), Color(0xFFD98A25), Color(0xFF8E4A13)),
                start = Offset(w * 0.18f, h * 0.20f),
                end = Offset(w * 0.82f, h * 0.68f),
            ),
        )
        drawPath(
            bowl,
            Color(0xFFFFE8A0),
            style = Stroke(width = w * 0.018f),
        )

        // Left and right facets add a cut-metal / crystal-like sense of volume.
        val leftFacet = Path().apply {
            moveTo(w * 0.25f, h * 0.23f)
            lineTo(w * 0.48f, h * 0.27f)
            lineTo(w * 0.45f, h * 0.65f)
            cubicTo(w * 0.34f, h * 0.57f, w * 0.28f, h * 0.40f, w * 0.25f, h * 0.23f)
            close()
        }
        drawPath(leftFacet, Color(0xFFFFF5CF).copy(alpha = 0.48f))
        val rightFacet = Path().apply {
            moveTo(w * 0.52f, h * 0.27f)
            lineTo(w * 0.75f, h * 0.23f)
            cubicTo(w * 0.72f, h * 0.40f, w * 0.66f, h * 0.57f, w * 0.55f, h * 0.65f)
            close()
        }
        drawPath(rightFacet, Color(0xFF9B551A).copy(alpha = 0.36f))

        // Bright rolled lip.
        drawLine(
            brush = Brush.horizontalGradient(listOf(Color(0xFFFFF8D9), Color(0xFFFFD76A), Color(0xFFB76A1B))),
            start = Offset(w * 0.20f, h * 0.205f),
            end = Offset(w * 0.80f, h * 0.205f),
            strokeWidth = h * 0.045f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Color.White.copy(alpha = 0.72f),
            start = Offset(w * 0.28f, h * 0.24f),
            end = Offset(w * 0.39f, h * 0.48f),
            strokeWidth = h * 0.014f,
            cap = StrokeCap.Round,
        )

        // Amethyst jewel set into the centre of the cup.
        val gem = Path().apply {
            moveTo(cx, h * 0.34f)
            lineTo(w * 0.60f, h * 0.43f)
            lineTo(cx, h * 0.55f)
            lineTo(w * 0.40f, h * 0.43f)
            close()
        }
        drawPath(
            gem,
            Brush.linearGradient(
                listOf(Color(0xFFE9D5FF), Color(0xFFA78BFA), Color(0xFF5B21B6)),
                start = Offset(w * 0.40f, h * 0.34f),
                end = Offset(w * 0.60f, h * 0.55f),
            ),
        )
        drawPath(gem, Color(0xFFFFF2C6), style = Stroke(width = w * 0.012f))
        drawLine(Color.White.copy(alpha = 0.82f), Offset(cx, h * 0.36f), Offset(w * 0.43f, h * 0.43f), w * 0.012f)

        // Stem and stepped pedestal.
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFF9A581B), Color(0xFFFFE6A0), Color(0xFFB66B20))),
            topLeft = Offset(w * 0.455f, h * 0.66f),
            size = androidx.compose.ui.geometry.Size(w * 0.09f, h * 0.13f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.025f),
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFF9B561A), Color(0xFFFFE7A0), Color(0xFF8C4814))),
            topLeft = Offset(w * 0.37f, h * 0.77f),
            size = androidx.compose.ui.geometry.Size(w * 0.26f, h * 0.07f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.025f),
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFF713A13), Color(0xFFFFD978), Color(0xFF713A13))),
            topLeft = Offset(w * 0.32f, h * 0.83f),
            size = androidx.compose.ui.geometry.Size(w * 0.36f, h * 0.075f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.025f),
        )

        // Three star sparks above the trophy: earned stars are gold, unearned remain lavender.
        for (index in 0 until 3) {
            val x = w * (0.27f + index * 0.23f)
            val y = h * if (index == 1) 0.055f else 0.105f
            val radius = if (index == 1) w * 0.055f else w * 0.043f
            val points = Path().apply {
                for (point in 0 until 10) {
                    val angle = Math.PI * point / 5.0 - Math.PI / 2.0
                    val r = if (point % 2 == 0) radius else radius * 0.42f
                    val px = x + kotlin.math.cos(angle).toFloat() * r
                    val py = y + kotlin.math.sin(angle).toFloat() * r
                    if (point == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            val lit = index < stars.coerceIn(0, 3)
            drawPath(
                points,
                if (lit) Color(0xFFFFE7A3) else Color(0xFFB9A5D8).copy(alpha = 0.48f),
            )
            if (lit) {
                drawCircle(Color.White.copy(alpha = 0.86f), radius * 0.13f, Offset(x - radius * 0.18f, y - radius * 0.2f))
            }
        }

        // Tiny white glints finish the polished silhouette.
        drawLine(Color.White.copy(alpha = 0.92f), Offset(w * 0.17f, h * 0.43f), Offset(w * 0.17f, h * 0.49f), w * 0.012f)
        drawLine(Color.White.copy(alpha = 0.92f), Offset(w * 0.14f, h * 0.46f), Offset(w * 0.20f, h * 0.46f), w * 0.012f)
        drawCircle(Color.White.copy(alpha = 0.8f), w * 0.012f, Offset(w * 0.83f, h * 0.36f))
    }
}
