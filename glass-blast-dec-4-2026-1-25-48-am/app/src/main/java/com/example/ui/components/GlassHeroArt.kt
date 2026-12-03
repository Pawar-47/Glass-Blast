package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

@Composable
fun GlassEmblem3D(
  modifier: Modifier = Modifier,
) {
  val emblemBitmap = ImageBitmap.imageResource(id = R.drawable.img_glass_blast_logo_1796329274143)
  val infiniteTransition = rememberInfiniteTransition(label = "emblem_glow")
  val auraAlpha by infiniteTransition.animateFloat(
    initialValue = 0.28f,
    targetValue = 0.46f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "aura_alpha",
  )

  Column(
    modifier = modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier
        .width(336.dp)
        .height(166.dp),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        // Soft purple halo behind the 3D emblem so letters pop cleanly over sky
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              Color(0x993B0764),
              Color(0x4D9333EA).copy(alpha = auraAlpha),
              Color.Transparent,
            ),
            center = Offset(size.width * 0.5f, size.height * 0.54f),
            radius = size.width * 0.50f,
          ),
          radius = size.width * 0.50f,
          center = Offset(size.width * 0.5f, size.height * 0.54f),
        )

        // Draw photorealistic 3D emblem with Screen blend so pure black becomes 100% transparent
        val aspect = emblemBitmap.width.toFloat() / emblemBitmap.height.toFloat()
        val drawW = size.width.toInt()
        val drawH = (drawW / aspect).toInt().coerceAtMost(size.height.toInt())
        val finalW = (drawH * aspect).toInt()
        val offX = ((size.width - finalW) / 2f).toInt()
        val offY = ((size.height - drawH) / 2f).toInt()

        drawImage(
          image = emblemBitmap,
          dstOffset = IntOffset(offX, offY),
          dstSize = IntSize(finalW, drawH),
          blendMode = BlendMode.Screen,
        )
      }
    }

    // Tagline with crisp horizontal dividers
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.offset(y = (-6).dp),
    ) {
      HorizontalDivider(
        modifier = Modifier.width(28.dp),
        thickness = 1.dp,
        color = Color.White.copy(alpha = 0.65f),
      )
      Text(
        text = "Shape. Clear. Shatter.",
        color = Color.White,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.4.sp,
      )
      HorizontalDivider(
        modifier = Modifier.width(28.dp),
        thickness = 1.dp,
        color = Color.White.copy(alpha = 0.65f),
      )
    }
  }
}

@Composable
fun FloatingJewelCluster3D(
  modifier: Modifier = Modifier,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "cluster_float")
  val bob by infiniteTransition.animateFloat(
    initialValue = -3f,
    targetValue = 3f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "float_bob",
  )

  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(178.dp)
      .offset(y = bob.dp),
    contentAlignment = Alignment.Center,
  ) {
    Image(
      painter = painterResource(id = R.drawable.img_hero_jewel_cluster_1796325886251),
      contentDescription = "3D stacked translucent crystal jewel blocks on a glowing purple stage",
      contentScale = ContentScale.Crop,
      modifier = Modifier
        .width(310.dp)
        .height(178.dp)
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
          drawContent()
          drawRect(
            brush = Brush.radialGradient(
              colors = listOf(
                Color.Black,
                Color.Black.copy(alpha = 0.94f),
                Color.Transparent,
              ),
              center = Offset(size.width * 0.5f, size.height * 0.52f),
              radius = size.width * 0.49f,
            ),
            blendMode = BlendMode.DstIn,
          )
        },
    )
  }
}
