package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PlayerProfile
import com.example.model.AchievementItem
import com.example.model.AppScreen
import com.example.model.JourneyStage
import com.example.ui.components.EmbossedArcadeText
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassPillButton
import com.example.ui.components.GlowingArcadeButton
import com.example.ui.components.JourneyPath3DIcon
import com.example.ui.components.PlayTriangle3DIcon
import com.example.ui.components.PurpleDreamBackground
import com.example.ui.components.PurpleGlassCard
import com.example.ui.components.Star3DIcon
import com.example.ui.components.Trophy3DIcon
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.LavenderSoft
import com.example.ui.theme.RubyError
import com.example.ui.theme.ScoreMediumStyle
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.VioletGlow

@Composable
fun JourneyMapScreen(
  stages: List<JourneyStage>,
  unlockedUpTo: Int,
  onSelectStage: (JourneyStage) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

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
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        ScreenTopHeader(
          title = "Glass Journey",
          subtitle = "Complete crystal target goals to unlock stages",
          onBack = onBack,
        )

        LazyVerticalGrid(
          columns = GridCells.Fixed(2),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          contentPadding = PaddingValues(bottom = 16.dp),
          modifier = Modifier.weight(1f),
        ) {
          items(stages, key = { it.stageNumber }) { stage ->
            val unlocked = stage.stageNumber <= unlockedUpTo
            val cleared = stage.stageNumber < unlockedUpTo
            PurpleGlassCard(
              shape = RoundedCornerShape(18.dp),
              borderColor = when {
                cleared -> EmeraldSuccess.copy(alpha = 0.85f)
                unlocked -> Color.White.copy(alpha = 0.85f)
                else -> Color.White.copy(alpha = 0.30f)
              },
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(enabled = unlocked) { onSelectStage(stage) }
                .testTag("journey_stage_${stage.stageNumber}"),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    when {
                      cleared -> Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(20.dp),
                      )
                      unlocked -> JourneyPath3DIcon(modifier = Modifier.size(24.dp))
                      else -> Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = LavenderSoft.copy(alpha = 0.55f),
                        modifier = Modifier.size(20.dp),
                      )
                    }
                    EmbossedArcadeText(
                      text = "Stage ${stage.stageNumber}",
                      style = MaterialTheme.typography.titleMedium,
                      color = if (unlocked) Color.White else Color.White.copy(alpha = 0.55f),
                    )
                  }
                  if (unlocked && !cleared) {
                    PlayTriangle3DIcon(modifier = Modifier.size(18.dp))
                  }
                }
                Text(
                  text = stage.title,
                  style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                  color = if (unlocked) LavenderSoft else LavenderSoft.copy(alpha = 0.5f),
                )
                Text(
                  text = "Goal: ${stage.targetScore} pts",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (unlocked) GoldAmber else LavenderSoft.copy(alpha = 0.45f),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun AchievementsScreen(
  profile: PlayerProfile,
  achievements: List<AchievementItem>,
  onNavigateTab: (AppScreen) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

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
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        ScreenTopHeader(
          title = "Achievements",
          subtitle = "${achievements.count { it.unlocked }} of ${achievements.size} Crystal Trophies Earned",
          onBack = onBack,
        )

        // Summary Capsule
        PurpleGlassCard(shape = RoundedCornerShape(18.dp)) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            StatBadge("Best Score", "${profile.bestScore}")
            StatBadge("Lines", "${profile.totalLinesCleared}")
            StatBadge("Max Combo", "x${profile.maxComboReached}")
          }
        }

        LazyColumn(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          contentPadding = PaddingValues(bottom = 8.dp),
        ) {
          items(achievements, key = { it.id }) { item ->
            PurpleGlassCard(
              shape = RoundedCornerShape(16.dp),
              borderColor = if (item.unlocked) GoldAmber.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.40f),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (item.unlocked) GoldAmber.copy(alpha = 0.22f) else SurfaceContainerHigh)
                    .border(
                      width = 1.dp,
                      color = if (item.unlocked) GoldAmber else VioletGlow.copy(alpha = 0.35f),
                      shape = CircleShape,
                    ),
                  contentAlignment = Alignment.Center,
                ) {
                  if (item.unlocked) {
                    Trophy3DIcon(modifier = Modifier.size(26.dp))
                  } else {
                    Star3DIcon(modifier = Modifier.size(22.dp))
                  }
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                  )
                  Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = LavenderSoft,
                  )
                }
                Text(
                  text = if (item.unlocked) "Unlocked" else item.progressText,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = if (item.unlocked) EmeraldSuccess else GoldAmber,
                )
              }
            }
          }
        }

        GlassBottomDock(
          currentTab = AppScreen.ACHIEVEMENTS,
          onNavigateTab = onNavigateTab,
        )
      }
    }
  }
}

@Composable
fun SettingsScreen(
  profile: PlayerProfile,
  onToggleSound: () -> Unit,
  onToggleFacets: () -> Unit,
  onToggleHaptics: () -> Unit,
  onResetProgress: () -> Unit,
  onNavigateTab: (AppScreen) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  var confirmReset by remember { mutableStateOf(false) }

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
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          ScreenTopHeader(
            title = "Settings",
            subtitle = "Customize crystal audio, facets, and feel",
            onBack = onBack,
          )

          PurpleGlassCard(shape = RoundedCornerShape(18.dp)) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              SettingToggleRow(
                icon = Icons.Filled.VolumeUp,
                title = "Crystal Sound Effects",
                subtitle = "Play harmonic glass chimes on clear & snap",
                checked = profile.soundEnabled,
                onCheckedChange = { onToggleSound() },
                testTag = "setting_sound_switch",
              )
              SettingToggleRow(
                icon = Icons.Filled.Category,
                title = "Block Facet Symbols",
                subtitle = "Display distinct gem cut shapes inside tiles",
                checked = profile.facetSymbolsEnabled,
                onCheckedChange = { onToggleFacets() },
                testTag = "setting_facets_switch",
              )
              SettingToggleRow(
                icon = Icons.Filled.Vibration,
                title = "Haptic Snap Feedback",
                subtitle = "Subtle tactile pulse when blocks lock into place",
                checked = profile.hapticsEnabled,
                onCheckedChange = { onToggleHaptics() },
                testTag = "setting_haptics_switch",
              )
            }
          }

          PurpleGlassCard(shape = RoundedCornerShape(18.dp)) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = "Player Data",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
              )
              if (!confirmReset) {
                GlassPillButton(
                  onClick = { confirmReset = true },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("reset_progress_button"),
                ) {
                  Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = RubyError)
                  Spacer(Modifier.width(8.dp))
                  Text("Reset Scores & Progress", style = MaterialTheme.typography.labelLarge, color = RubyError)
                }
              } else {
                Text(
                  text = "Tap confirm to clear high scores, journey stages, and trophies.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = GoldAmber,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  GlassPillButton(
                    onClick = { confirmReset = false },
                    modifier = Modifier.weight(1f).height(48.dp),
                  ) {
                    Text("Cancel", style = MaterialTheme.typography.labelLarge, color = Color.White)
                  }
                  GlowingArcadeButton(
                    onClick = {
                      onResetProgress()
                      confirmReset = false
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                  ) {
                    Text("Confirm Reset", style = MaterialTheme.typography.labelLarge, color = Color.White)
                  }
                }
              }
            }
          }
        }

        GlassBottomDock(
          currentTab = AppScreen.SETTINGS,
          onNavigateTab = onNavigateTab,
        )
      }
    }
  }
}

@Composable
private fun ScreenTopHeader(
  title: String,
  subtitle: String,
  onBack: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    GlassIconButton(
      onClick = onBack,
      modifier = Modifier
        .size(48.dp)
        .testTag("screen_back_button"),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
        contentDescription = "Back",
        tint = Color.White,
      )
    }
    Column {
      EmbossedArcadeText(
        text = title,
        style = MaterialTheme.typography.headlineMedium,
        color = Color.White,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = LavenderSoft,
      )
    }
  }
}

@Composable
private fun StatBadge(label: String, value: String) {
  Column(
    modifier = Modifier
      .clip(RoundedCornerShape(12.dp))
      .background(Color(0x331E0B3B))
      .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
      .padding(horizontal = 12.dp, vertical = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(text = label, style = MaterialTheme.typography.labelSmall, color = LavenderSoft)
    EmbossedArcadeText(text = value, style = ScoreMediumStyle, color = Color.White)
  }
}

@Composable
private fun SettingToggleRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: () -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onCheckedChange() },
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      modifier = Modifier.weight(1f).padding(end = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(icon, contentDescription = null, tint = GoldAmber, modifier = Modifier.size(22.dp))
      Column {
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = Color.White)
        Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = LavenderSoft)
      }
    }
    Switch(
      checked = checked,
      onCheckedChange = { onCheckedChange() },
      modifier = Modifier.testTag(testTag),
      colors = SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = ElectricViolet,
        uncheckedThumbColor = LavenderSoft,
        uncheckedTrackColor = SurfaceContainerHigh,
      ),
    )
  }
}
