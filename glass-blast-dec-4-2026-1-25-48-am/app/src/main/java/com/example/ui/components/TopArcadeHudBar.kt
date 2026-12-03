package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberTop
import com.example.ui.theme.VioletGlow

@Composable
fun TopArcadeHudBar(
  scoreText: String,
  bestLabel: String,
  bestText: String,
  level: Int,
  combo: Int,
  rightLabel: String,
  rightValue: String,
  modifier: Modifier = Modifier,
  scoreTestTag: String? = null,
) {
  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(68.dp),
    contentAlignment = Alignment.Center,
  ) {
    // Sleek curved translucent purple glass bar
    PurpleGlassCard(
      shape = RoundedCornerShape(24.dp),
      modifier = Modifier
        .fillMaxWidth()
        .height(54.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Left wing: Trophy Score + Star Best/Goal
        Row(
          modifier = Modifier.weight(1f),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Trophy3DIcon(modifier = Modifier.size(22.dp))
            Column {
              Text(
                text = "Score",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 1,
              )
              EmbossedArcadeText(
                text = scoreText,
                style = MaterialTheme.typography.titleMedium.copy(
                  fontSize = 14.sp,
                  fontWeight = FontWeight.ExtraBold,
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (scoreTestTag != null) Modifier.testTag(scoreTestTag) else Modifier,
              )
            }
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Star3DIcon(modifier = Modifier.size(16.dp))
            Column {
              Text(
                text = bestLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color.White.copy(alpha = 0.86f),
                maxLines = 1,
              )
              EmbossedArcadeText(
                text = bestText,
                style = MaterialTheme.typography.titleMedium.copy(
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        // Gap reserved for protruding center Level Shield
        Spacer(modifier = Modifier.width(66.dp))

        // Right wing: Combo xN + Flame Streak/Lines
        Row(
          modifier = Modifier.weight(1f),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "Combo",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
              color = Color.White.copy(alpha = 0.88f),
              maxLines = 1,
            )
            EmbossedArcadeText(
              text = "x$combo",
              style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
              ),
              color = AmberTop,
              maxLines = 1,
            )
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Flame3DIcon(modifier = Modifier.size(19.dp))
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = rightLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 1,
              )
              EmbossedArcadeText(
                text = rightValue,
                style = MaterialTheme.typography.titleMedium.copy(
                  fontSize = 14.sp,
                  fontWeight = FontWeight.ExtraBold,
                ),
                color = Color.White,
                maxLines = 1,
              )
            }
          }
        }
      }
    }

    // Protruding Center Level Shield
    Box(
      modifier = Modifier
        .width(64.dp)
        .height(68.dp),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val shield = Path().apply {
          moveTo(w * 0.14f, h * 0.05f)
          quadraticTo(w * 0.50f, h * 0.01f, w * 0.86f, h * 0.05f)
          quadraticTo(w * 0.96f, h * 0.07f, w * 0.96f, h * 0.18f)
          lineTo(w * 0.96f, h * 0.62f)
          cubicTo(w * 0.96f, h * 0.78f, w * 0.68f, h * 0.91f, w * 0.50f, h * 0.97f)
          cubicTo(w * 0.32f, h * 0.91f, w * 0.04f, h * 0.78f, w * 0.04f, h * 0.62f)
          lineTo(w * 0.04f, h * 0.18f)
          quadraticTo(w * 0.04f, h * 0.07f, w * 0.14f, h * 0.05f)
          close()
        }

        // Outer soft violet halo
        drawPath(
          path = shield,
          color = VioletGlow.copy(alpha = 0.35f),
          style = Stroke(width = 4.dp.toPx(), join = StrokeJoin.Round),
        )

        // Shield glass core gradient
        drawPath(
          path = shield,
          brush = Brush.verticalGradient(
            colors = listOf(
              Color(0xEE8B5CF6),
              Color(0xEE5B21B6),
              Color(0xF22E1065),
            ),
          ),
        )

        // Top glossy highlight inside shield
        val sheen = Path().apply {
          moveTo(w * 0.16f, h * 0.09f)
          quadraticTo(w * 0.50f, h * 0.05f, w * 0.84f, h * 0.09f)
          lineTo(w * 0.84f, h * 0.34f)
          quadraticTo(w * 0.50f, h * 0.28f, w * 0.16f, h * 0.34f)
          close()
        }
        drawPath(
          path = sheen,
          brush = Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.42f), Color.Transparent),
            startY = h * 0.05f,
            endY = h * 0.35f,
          ),
        )

        // Bright crystal double border
        drawPath(
          path = shield,
          brush = Brush.linearGradient(
            colors = listOf(Color.White.copy(alpha = 0.95f), Color(0xFFD8B4FE), Color(0xFF9333EA)),
            start = Offset.Zero,
            end = Offset(w, h),
          ),
          style = Stroke(width = 1.8.dp.toPx(), join = StrokeJoin.Round),
        )
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(bottom = 2.dp),
      ) {
        Text(
          text = "Level",
          style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
          ),
          color = Color.White.copy(alpha = 0.95f),
        )
        EmbossedArcadeText(
          text = "$level",
          style = MaterialTheme.typography.titleLarge.copy(
            fontSize = 21.sp,
            fontWeight = FontWeight.ExtraBold,
          ),
          color = Color.White,
        )
      }
    }
  }
}
