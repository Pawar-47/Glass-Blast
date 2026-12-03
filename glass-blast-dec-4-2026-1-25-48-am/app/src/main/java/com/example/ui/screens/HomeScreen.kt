package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PlayerProfile
import com.example.model.AppScreen
import com.example.ui.components.DailyCalendar3DIcon
import com.example.ui.components.EmbossedArcadeText
import com.example.ui.components.FallingBlocksMiniIcon
import com.example.ui.components.FloatingJewelCluster3D
import com.example.ui.components.GlassEmblem3D
import com.example.ui.components.GlowingArcadeButton
import com.example.ui.components.JourneyPath3DIcon
import com.example.ui.components.LotusZen3DIcon
import com.example.ui.components.PlayTriangle3DIcon
import com.example.ui.components.PurpleDreamBackground
import com.example.ui.components.PurpleGlassCard
import com.example.ui.components.Star3DIcon
import com.example.ui.components.Trophy3DIcon
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.LavenderSubtle
import com.example.ui.theme.ScoreSmallStyle
import java.text.NumberFormat
import java.util.Locale

@Composable
fun HomeScreen(
  profile: PlayerProfile,
  onPlayClassic: () -> Unit,
  onOpenJourney: () -> Unit,
  onPlayDaily: () -> Unit,
  onPlayFalling: () -> Unit,
  onPlayZen: () -> Unit,
  onNavigateTab: (AppScreen) -> Unit,
) {
  val numberFormat = remember { NumberFormat.getIntegerInstance(Locale.US) }

  PurpleDreamBackground {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding(),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 520.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Top Translucent Crystal Pills: Best Score & Level
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          PurpleGlassCard(
            shape = CircleShape,
            modifier = Modifier.testTag("home_best_score_pill"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Trophy3DIcon(modifier = Modifier.size(26.dp))
              Column {
                Text(
                  text = "Best Score",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White.copy(alpha = 0.90f),
                )
                EmbossedArcadeText(
                  text = numberFormat.format(profile.bestScore),
                  style = ScoreSmallStyle,
                  color = Color.White,
                )
              }
            }
          }

          PurpleGlassCard(
            shape = CircleShape,
            modifier = Modifier.testTag("home_level_pill"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Star3DIcon(modifier = Modifier.size(24.dp))
              Column(horizontalAlignment = Alignment.End) {
                Text(
                  text = "Level",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White.copy(alpha = 0.90f),
                )
                EmbossedArcadeText(
                  text = "${profile.playerLevel}",
                  style = ScoreSmallStyle,
                  color = Color.White,
                )
              }
            }
          }
        }

        // 3D Crowned GLASS BLAST Emblem + Floating 3D Jewel Cluster
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          GlassEmblem3D()
          FloatingJewelCluster3D()
        }

        // Primary Glossy CTA + 2x2 Mode Grid + Bottom Crystal Dock
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          GlowingArcadeButton(
            onClick = onPlayClassic,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("play_classic_button"),
          ) {
            PlayTriangle3DIcon(modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(8.dp))
            EmbossedArcadeText(
              text = "PLAY CLASSIC",
              style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
              ),
              color = Color.White,
            )
          }

          // 2x2 Translucent Crystal Mode Grid
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              ModeGridTile(
                titleTop = "Glass",
                titleBottom = "Journey",
                onClick = onOpenJourney,
                modifier = Modifier
                  .weight(1f)
                  .testTag("mode_journey_card"),
                iconContent = {
                  JourneyPath3DIcon(modifier = Modifier.size(32.dp))
                },
              )
              ModeGridTile(
                titleTop = "Daily",
                titleBottom = "Challenge",
                onClick = onPlayDaily,
                modifier = Modifier
                  .weight(1f)
                  .testTag("mode_daily_card"),
                iconContent = {
                  DailyCalendar3DIcon(modifier = Modifier.size(30.dp))
                },
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              ModeGridTile(
                titleTop = "Falling",
                titleBottom = "Blocks",
                onClick = onPlayFalling,
                modifier = Modifier
                  .weight(1f)
                  .testTag("mode_falling_card"),
                iconContent = {
                  FallingBlocksMiniIcon()
                },
              )
              ModeGridTile(
                titleTop = "Zen",
                titleBottom = "Glass",
                onClick = onPlayZen,
                modifier = Modifier
                  .weight(1f)
                  .testTag("mode_zen_card"),
                iconContent = {
                  LotusZen3DIcon(modifier = Modifier.size(32.dp))
                },
              )
            }
          }

          // Bottom Translucent Crystal Dock
          GlassBottomDock(
            currentTab = AppScreen.HOME,
            onNavigateTab = onNavigateTab,
          )
        }
      }
    }
  }
}


@Composable
private fun ModeGridTile(
  titleTop: String,
  titleBottom: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  iconContent: @Composable () -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed) 0.97f else 1f,
    animationSpec = spring(dampingRatio = 0.65f, stiffness = 520f),
    label = "mode_tile_scale",
  )

  PurpleGlassCard(
    shape = RoundedCornerShape(16.dp),
    modifier = modifier
      .scale(scale)
      .defaultMinSize(minHeight = 58.dp)
      .clip(RoundedCornerShape(16.dp))
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(color = Color.White),
        onClick = onClick,
      ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier = Modifier.size(38.dp),
          contentAlignment = Alignment.Center,
        ) {
          iconContent()
        }
        Column {
          EmbossedArcadeText(
            text = titleTop,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
          )
          EmbossedArcadeText(
            text = titleBottom,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
          )
        }
      }
      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = Color.White.copy(alpha = 0.9f),
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
fun GlassBottomDock(
  currentTab: AppScreen,
  onNavigateTab: (AppScreen) -> Unit,
  modifier: Modifier = Modifier,
) {
  PurpleGlassCard(
    shape = CircleShape,
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      DockNavItem(
        label = "Home",
        selected = currentTab == AppScreen.HOME,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        onClick = { onNavigateTab(AppScreen.HOME) },
        modifier = Modifier
          .weight(1f)
          .testTag("dock_home"),
      )
      VerticalDivider(
        modifier = Modifier.height(28.dp),
        thickness = 1.dp,
        color = Color.White.copy(alpha = 0.28f),
      )
      DockNavItem(
        label = "Achievements",
        selected = currentTab == AppScreen.ACHIEVEMENTS,
        selectedIcon = Icons.Filled.EmojiEvents,
        unselectedIcon = Icons.Outlined.EmojiEvents,
        onClick = { onNavigateTab(AppScreen.ACHIEVEMENTS) },
        modifier = Modifier
          .weight(1f)
          .testTag("dock_achievements"),
      )
      VerticalDivider(
        modifier = Modifier.height(28.dp),
        thickness = 1.dp,
        color = Color.White.copy(alpha = 0.28f),
      )
      DockNavItem(
        label = "Settings",
        selected = currentTab == AppScreen.SETTINGS,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        onClick = { onNavigateTab(AppScreen.SETTINGS) },
        modifier = Modifier
          .weight(1f)
          .testTag("dock_settings"),
      )
    }
  }
}

@Composable
private fun DockNavItem(
  label: String,
  selected: Boolean,
  selectedIcon: ImageVector,
  unselectedIcon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .defaultMinSize(minHeight = 48.dp)
      .clip(CircleShape)
      .clickable(onClick = onClick)
      .padding(vertical = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Icon(
      imageVector = if (selected) selectedIcon else unselectedIcon,
      contentDescription = label,
      tint = if (selected) GoldAmber else Color.White.copy(alpha = 0.88f),
      modifier = Modifier.size(20.dp),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      ),
      color = if (selected) Color.White else LavenderSubtle,
    )
  }
}
