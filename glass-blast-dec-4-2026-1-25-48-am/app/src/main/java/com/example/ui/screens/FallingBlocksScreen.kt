package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardDoubleArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PlayerProfile
import com.example.ui.components.BoardWellCell
import com.example.ui.components.EmbossedArcadeText
import com.example.ui.components.GlassBlockCell
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassPillButton
import com.example.ui.components.GlowingArcadeButton
import com.example.ui.components.ObsidianBoardTray
import com.example.ui.components.PlayTriangle3DIcon
import com.example.ui.components.PreviewCell
import com.example.ui.components.PurpleDreamBackground
import com.example.ui.components.PurpleGlassCard
import com.example.ui.components.TopArcadeHudBar
import com.example.ui.components.Trophy3DIcon
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.LavenderSoft
import com.example.ui.theme.VioletGlow
import com.example.viewmodel.FALLING_COLS
import com.example.viewmodel.FALLING_ROWS
import com.example.viewmodel.FallingBlocksUiState
import java.text.NumberFormat
import java.util.Locale

@Composable
fun FallingBlocksScreen(
  state: FallingBlocksUiState,
  profile: PlayerProfile,
  onMoveLeft: () -> Unit,
  onMoveRight: () -> Unit,
  onRotate: () -> Unit,
  onSoftDrop: () -> Unit,
  onHardDrop: () -> Unit,
  onToggleSound: () -> Unit,
  onToggleFacets: () -> Unit,
  onSetPaused: (Boolean) -> Unit,
  onRestart: () -> Unit,
  onExitHome: () -> Unit,
) {
  BackHandler {
    if (state.isPaused) {
      onSetPaused(false)
    } else if (!state.isGameOver) {
      onSetPaused(true)
    } else {
      onExitHome()
    }
  }

  val numberFormat = remember { NumberFormat.getIntegerInstance(Locale.US) }

  val activeCells = remember(state.activePiece) {
    state.activePiece?.let { p ->
      p.cells.map { (p.anchorRow + it.row) to (p.anchorCol + it.col) }.toSet()
    } ?: emptySet()
  }

  val ghostCells = remember(state.activePiece, state.grid) {
    val active = state.activePiece
    if (active == null) {
      emptySet()
    } else {
      var ghostRow = active.anchorRow
      while (true) {
        val nextRow = ghostRow + 1
        val valid = active.cells.all { off ->
          val r = nextRow + off.row
          val c = active.anchorCol + off.col
          r in 0 until FALLING_ROWS && c in 0 until FALLING_COLS && state.grid[r][c] == null
        }
        if (valid) ghostRow = nextRow else break
      }
      active.cells.map { (ghostRow + it.row) to (active.anchorCol + it.col) }.toSet()
    }
  }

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
          .widthIn(max = 540.dp)
          .fillMaxSize()
          .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        // 1. Reference-Matched Curved HUD Bar + Protruding Center Level Shield
        TopArcadeHudBar(
          scoreText = numberFormat.format(state.score),
          bestLabel = "Best",
          bestText = numberFormat.format(maxOf(profile.fallingBestScore, state.score)),
          level = state.level,
          combo = (1 + state.lines / 4),
          rightLabel = "Lines",
          rightValue = "${state.lines}",
        )

        // 2. Main 10x16 Board + Reference-Matched Right Rail (Next Box + 3 Circular Glass Buttons)
        Row(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .padding(vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          BoxWithConstraints(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight(),
            contentAlignment = Alignment.Center,
          ) {
            val ratio = FALLING_COLS.toFloat() / FALLING_ROWS.toFloat()
            val boardW = minOf(maxWidth, maxHeight * ratio)
            ObsidianBoardTray(
              columns = FALLING_COLS,
              rows = FALLING_ROWS,
              cornerRadius = 22.dp,
              trayPadding = 8.dp,
              modifier = Modifier
                .width(boardW)
                .aspectRatio(ratio)
                .testTag("falling_board"),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                for (r in 0 until FALLING_ROWS) {
                  Row(
                    modifier = Modifier
                      .weight(1f)
                      .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                  ) {
                    for (c in 0 until FALLING_COLS) {
                      val lockedColor = state.grid[r][c]
                      val isActive = (r to c) in activeCells
                      val isGhost = (r to c) in ghostCells
                      Box(
                        modifier = Modifier
                          .weight(1f)
                          .fillMaxSize(),
                      ) {
                        when {
                          isActive && state.activePiece != null -> {
                            GlassBlockCell(
                              glassColor = state.activePiece.shape.color,
                              showFacetSymbol = profile.facetSymbolsEnabled,
                              modifier = Modifier.fillMaxSize(),
                            )
                          }
                          lockedColor != null -> {
                            GlassBlockCell(
                              glassColor = lockedColor,
                              showFacetSymbol = profile.facetSymbolsEnabled,
                              modifier = Modifier.fillMaxSize(),
                            )
                          }
                          isGhost -> {
                            PreviewCell(isValid = true, modifier = Modifier.fillMaxSize())
                          }
                          else -> {
                            BoardWellCell(modifier = Modifier.fillMaxSize())
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          // Right Sidebar Rail: "Next" Crystal Card + 3 Circular Action Buttons
          Column(
            modifier = Modifier
              .width(74.dp)
              .fillMaxHeight()
              .padding(top = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            PurpleGlassCard(
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                EmbossedArcadeText(
                  text = "Next",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = Color.White,
                )
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x881A0B3B))
                    .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(10.dp)),
                  contentAlignment = Alignment.Center,
                ) {
                  val nextCells = state.nextShape.cells
                  val maxR = (nextCells.maxOfOrNull { it.row } ?: 0) + 1
                  val maxC = (nextCells.maxOfOrNull { it.col } ?: 0) + 1
                  val occ = nextCells.map { it.row to it.col }.toSet()
                  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (r in 0 until maxR) {
                      Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (c in 0 until maxC) {
                          if ((r to c) in occ) {
                            GlassBlockCell(
                              glassColor = state.nextShape.color,
                              showFacetSymbol = false,
                              modifier = Modifier.size(11.dp),
                            )
                          } else {
                            Spacer(Modifier.size(11.dp))
                          }
                        }
                      }
                    }
                  }
                }
              }
            }

            GlassIconButton(
              onClick = onToggleSound,
              isActive = profile.soundEnabled,
              modifier = Modifier
                .size(48.dp)
                .testTag("falling_sound_button"),
            ) {
              Icon(
                imageVector = if (profile.soundEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                contentDescription = "Toggle Sound",
                tint = if (profile.soundEnabled) Color.White else Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(22.dp),
              )
            }

            GlassIconButton(
              onClick = onToggleFacets,
              isActive = profile.facetSymbolsEnabled,
              modifier = Modifier
                .size(48.dp)
                .testTag("falling_facets_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Category,
                contentDescription = "Toggle Facet Symbols",
                tint = if (profile.facetSymbolsEnabled) Color.White else Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(22.dp),
              )
            }

            GlassIconButton(
              onClick = { onSetPaused(true) },
              modifier = Modifier
                .size(48.dp)
                .testTag("falling_pause_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Pause,
                contentDescription = "Pause",
                tint = Color.White,
                modifier = Modifier.size(22.dp),
              )
            }
          }
        }

        // 3. Glowing Arcade Touch Controls
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassIconButton(
              onClick = onMoveLeft,
              modifier = Modifier.size(54.dp).testTag("falling_left"),
            ) {
              Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Move Left", tint = Color.White, modifier = Modifier.size(28.dp))
            }
            GlassIconButton(
              onClick = onSoftDrop,
              modifier = Modifier.size(54.dp).testTag("falling_down"),
            ) {
              Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Soft Drop", tint = Color.White, modifier = Modifier.size(28.dp))
            }
            GlassIconButton(
              onClick = onMoveRight,
              modifier = Modifier.size(54.dp).testTag("falling_right"),
            ) {
              Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Move Right", tint = Color.White, modifier = Modifier.size(28.dp))
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassIconButton(
              onClick = onHardDrop,
              modifier = Modifier.size(54.dp).testTag("falling_drop"),
            ) {
              Icon(Icons.Filled.KeyboardDoubleArrowDown, contentDescription = "Hard Drop", tint = GoldAmber, modifier = Modifier.size(26.dp))
            }
            GlowingArcadeButton(
              onClick = onRotate,
              modifier = Modifier
                .width(104.dp)
                .height(54.dp)
                .testTag("falling_rotate"),
            ) {
              Icon(Icons.Filled.RotateRight, contentDescription = "Rotate", tint = Color.White, modifier = Modifier.size(26.dp))
            }
          }
        }
      }

      // 4. Frosted Translucent Purple Pause / Game Over Modal
      if (state.isPaused || state.isGameOver) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color(0x52070212))
            .clickable(enabled = false) {},
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier = Modifier
              .widthIn(max = 330.dp)
              .fillMaxWidth()
              .padding(horizontal = 24.dp),
            contentAlignment = Alignment.TopCenter,
          ) {
            PurpleGlassCard(
              shape = RoundedCornerShape(24.dp),
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 28.dp),
            ) {
              Column(
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 38.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                EmbossedArcadeText(
                  text = if (state.isGameOver) "Stack Full!" else "Game Paused",
                  style = MaterialTheme.typography.headlineMedium,
                  color = Color.White,
                )
                Text(
                  text = if (state.isPaused && !state.isGameOver) "Take a break and come back soon!" else "Score: ${numberFormat.format(state.score)}  •  Lines: ${state.lines}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = LavenderSoft,
                )
                if (state.isPaused && !state.isGameOver) {
                  GlowingArcadeButton(onClick = { onSetPaused(false) }, modifier = Modifier.fillMaxWidth()) {
                    PlayTriangle3DIcon(modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    EmbossedArcadeText("Resume", style = MaterialTheme.typography.titleMedium, color = Color.White)
                  }
                } else {
                  GlowingArcadeButton(onClick = onRestart, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(6.dp))
                    EmbossedArcadeText("PLAY AGAIN", style = MaterialTheme.typography.titleMedium, color = Color.White)
                  }
                }
                GlassPillButton(onClick = onRestart, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                  Icon(Icons.Filled.Refresh, contentDescription = null, tint = LavenderSoft)
                  Spacer(Modifier.width(8.dp))
                  Text("Restart", style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
                GlassPillButton(onClick = onExitHome, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                  Icon(Icons.Filled.Home, contentDescription = null, tint = LavenderSoft)
                  Spacer(Modifier.width(8.dp))
                  Text("Home", style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
              }
            }
            Box(
              modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(
                  if (state.isGameOver) Brush.verticalGradient(listOf(GoldAmber, Color(0xFFB45309)))
                  else Brush.verticalGradient(listOf(VioletGlow, Color(0xFF5B21B6))),
                )
                .border(2.dp, Color.White.copy(alpha = 0.92f), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              if (state.isGameOver) {
                Trophy3DIcon(modifier = Modifier.size(30.dp))
              } else {
                Icon(
                  imageVector = Icons.Filled.Pause,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(28.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}
