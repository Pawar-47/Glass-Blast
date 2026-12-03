package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.PlayerProfile
import com.example.model.BlockPiece
import com.example.model.CellOffset
import com.example.model.GlassColor
import com.example.model.PuzzleMode
import com.example.model.ShatterBurst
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
import com.example.ui.theme.AmberTop
import com.example.ui.theme.AmethystTop
import com.example.ui.theme.CyanTop
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldTop
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.LavenderSoft
import com.example.ui.theme.RubyTop
import com.example.ui.theme.SapphireTop
import com.example.ui.theme.SurfaceContainerHighest
import com.example.ui.theme.SurfaceContainerLowest
import com.example.ui.theme.VioletGlow
import com.example.viewmodel.BOARD_SIZE
import com.example.viewmodel.Board8x8UiState
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun Gameplay8x8Screen(
  state: Board8x8UiState,
  profile: PlayerProfile,
  onSelectTrayPiece: (Int) -> Unit,
  onUpdateHover: (CellOffset?, Int?) -> Unit,
  onPlaceAt: (Int, Int, Int?) -> Boolean,
  onClearHover: () -> Unit,
  onUndo: () -> Unit,
  onRefreshZen: () -> Unit,
  onToggleFacets: () -> Unit,
  onToggleSound: () -> Unit,
  onSetPaused: (Boolean) -> Unit,
  onRestart: () -> Unit,
  onNextJourneyStage: () -> Unit,
  onExitHome: () -> Unit,
) {
  BackHandler {
    if (state.isPaused) {
      onSetPaused(false)
    } else if (!state.isGameOver && !state.isStageCleared) {
      onSetPaused(true)
    } else {
      onExitHome()
    }
  }

  val haptics = LocalHapticFeedback.current
  val density = LocalDensity.current
  val numberFormat = remember { NumberFormat.getIntegerInstance(Locale.US) }

  var boardBoundsInRoot by remember { mutableStateOf<Rect?>(null) }
  var draggedTrayIndex by remember { mutableStateOf<Int?>(null) }
  var dragRootPosition by remember { mutableStateOf<Offset?>(null) }

  // Finger lift offset so player clearly sees cells beneath their finger while dragging
  val dragLiftPx = with(density) { 54.dp.toPx() }

  fun mapRootPointToCell(rootPoint: Offset): CellOffset? {
    val rect = boardBoundsInRoot ?: return null
    val lifted = Offset(rootPoint.x, rootPoint.y - dragLiftPx)
    if (!rect.contains(lifted)) return null
    val col = (((lifted.x - rect.left) / rect.width) * BOARD_SIZE).toInt().coerceIn(0, BOARD_SIZE - 1)
    val row = (((lifted.y - rect.top) / rect.height) * BOARD_SIZE).toInt().coerceIn(0, BOARD_SIZE - 1)
    return CellOffset(row, col)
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
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        // 1. Reference-Matched Curved HUD Bar + Mode Chip & Pause Action
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          val displayedBest = state.targetScore ?: maxOf(profile.bestScore, state.score)
          TopArcadeHudBar(
            scoreText = numberFormat.format(state.score),
            bestLabel = if (state.targetScore != null) "Goal" else "Best",
            bestText = numberFormat.format(displayedBest),
            level = if (state.mode == PuzzleMode.JOURNEY) state.journeyStage else profile.playerLevel,
            combo = state.combo,
            rightLabel = "Streak",
            rightValue = "${state.streak}",
            scoreTestTag = "gameplay_score",
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            PurpleGlassCard(shape = CircleShape) {
              val modeTitle = if (state.mode == PuzzleMode.JOURNEY) {
                "Journey • Stage ${state.journeyStage}"
              } else {
                state.mode.label
              }
              Text(
                text = modeTitle,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
              )
            }

            GlassIconButton(
              onClick = { onSetPaused(true) },
              modifier = Modifier
                .size(48.dp)
                .testTag("pause_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Pause,
                contentDescription = "Pause game",
                tint = Color.White,
                modifier = Modifier.size(22.dp),
              )
            }
          }
        }

        // 2. 8x8 Purple Glass Frame + 3D Faceted Jewel Blocks
        BoxWithConstraints(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .padding(vertical = 8.dp),
          contentAlignment = Alignment.Center,
        ) {
          val boardEdge = minOf(maxWidth, maxHeight)
          ObsidianBoardTray(
            columns = BOARD_SIZE,
            rows = BOARD_SIZE,
            cornerRadius = 24.dp,
            modifier = Modifier
              .size(boardEdge)
              .testTag("board_8x8"),
          ) {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .padding(3.dp)
                .onGloballyPositioned { coords ->
                  boardBoundsInRoot = coords.boundsInRoot()
                }
                .pointerInput(state.selectedTrayIndex, state.isPaused, state.isGameOver) {
                  detectTapGestures { offset ->
                    val col = ((offset.x / size.width) * BOARD_SIZE).toInt().coerceIn(0, BOARD_SIZE - 1)
                    val row = ((offset.y / size.height) * BOARD_SIZE).toInt().coerceIn(0, BOARD_SIZE - 1)
                    val placed = onPlaceAt(row, col, state.selectedTrayIndex)
                    if (placed && profile.hapticsEnabled) {
                      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                  }
                },
            ) {
              Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                for (r in 0 until BOARD_SIZE) {
                  Row(
                    modifier = Modifier
                      .weight(1f)
                      .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    for (c in 0 until BOARD_SIZE) {
                      val cellColor = state.grid[r][c]
                      val isPreview = (r to c) in state.previewCells
                      val isLineReady = (r in state.readyToClearRows) || (c in state.readyToClearCols)
                      Box(
                        modifier = Modifier
                          .weight(1f)
                          .fillMaxSize(),
                      ) {
                        when {
                          cellColor != null -> {
                            GlassBlockCell(
                              glassColor = cellColor,
                              showFacetSymbol = profile.facetSymbolsEnabled,
                              isLineReady = isLineReady,
                              modifier = Modifier.fillMaxSize(),
                            )
                          }
                          isPreview -> {
                            PreviewCell(
                              isValid = state.isHoverValid,
                              modifier = Modifier.fillMaxSize(),
                            )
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

              // Shatter Particle Burst Overlay
              state.lastBurst?.let { burst ->
                ShatterBurstOverlay(
                  burst = burst,
                  modifier = Modifier.fillMaxSize(),
                )
              }
            }
          }
        }

        // 3. 3 Available Pieces Tray + Bottom Purple Glass Controls
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          PurpleGlassCard(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(104.dp),
          ) {
            Row(
              modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              state.tray.forEachIndexed { idx, piece ->
                var slotOriginInRoot by remember { mutableStateOf(Offset.Zero) }
                val isSelected = state.selectedTrayIndex == idx && piece != null
                val liftDp by animateDpAsState(
                  targetValue = if (isSelected) (-4).dp else 0.dp,
                  animationSpec = spring(dampingRatio = 0.65f, stiffness = 480f),
                  label = "tray_lift",
                )

                val slotModifier = Modifier
                  .weight(1f)
                  .fillMaxSize()
                  .offset(y = liftDp)
                  .onGloballyPositioned { coords ->
                    slotOriginInRoot = coords.localToRoot(Offset.Zero)
                  }
                  .testTag("tray_slot_$idx")

                if (piece == null) {
                  // "Used" dashed slot
                  Box(
                    modifier = slotModifier
                      .clip(RoundedCornerShape(12.dp))
                      .drawBehind {
                        drawRoundRect(
                          color = VioletGlow.copy(alpha = 0.40f),
                          cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                          style = Stroke(
                            width = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()), 0f),
                          ),
                        )
                      },
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = "Used",
                      style = MaterialTheme.typography.labelSmall,
                      color = Color.White.copy(alpha = 0.72f),
                    )
                  }
                } else {
                  val bgColor = if (isSelected) {
                    SurfaceContainerHighest.copy(alpha = 0.85f)
                  } else {
                    SurfaceContainerLowest.copy(alpha = 0.72f)
                  }
                  val borderColor = if (isSelected) EmeraldSuccess else VioletGlow.copy(alpha = 0.28f)
                  val borderWidth = if (isSelected) 2.dp else 1.dp

                  Column(
                    modifier = slotModifier
                      .clip(RoundedCornerShape(12.dp))
                      .background(bgColor)
                      .border(borderWidth, borderColor, RoundedCornerShape(12.dp))
                      .pointerInput(piece.id, state.isPaused, state.isGameOver) {
                        detectTapGestures {
                          onSelectTrayPiece(idx)
                        }
                      }
                      .pointerInput(piece.id, state.isPaused, state.isGameOver) {
                        detectDragGestures(
                          onDragStart = { startOffset ->
                            onSelectTrayPiece(idx)
                            draggedTrayIndex = idx
                            val rootPos = slotOriginInRoot + startOffset
                            dragRootPosition = rootPos
                            onUpdateHover(mapRootPointToCell(rootPos), idx)
                          },
                          onDrag = { change, _ ->
                            change.consume()
                            val rootPos = slotOriginInRoot + change.position
                            dragRootPosition = rootPos
                            onUpdateHover(mapRootPointToCell(rootPos), idx)
                          },
                          onDragEnd = {
                            val cell = dragRootPosition?.let { mapRootPointToCell(it) }
                            if (cell != null) {
                              val placed = onPlaceAt(cell.row, cell.col, idx)
                              if (placed && profile.hapticsEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                              }
                            } else {
                              onClearHover()
                            }
                            draggedTrayIndex = null
                            dragRootPosition = null
                          },
                          onDragCancel = {
                            onClearHover()
                            draggedTrayIndex = null
                            dragRootPosition = null
                          },
                        )
                      }
                      .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                  ) {
                    val isDraggingThis = draggedTrayIndex == idx
                    if (!isDraggingThis) {
                      MiniPiecePreview(
                        piece = piece,
                        cellSize = if (piece.rows >= 3 || piece.cols >= 4) 13.dp else 17.dp,
                        showFacetSymbol = profile.facetSymbolsEnabled,
                      )
                      if (isSelected) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                          text = "Placing",
                          style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                          ),
                          color = EmeraldSuccess,
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          // Bottom Purple Glass Controls: Undo + Facets + Sound
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              GlassPillButton(
                onClick = onUndo,
                enabled = state.canUndo,
                modifier = Modifier
                  .height(48.dp)
                  .testTag("undo_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.Undo,
                  contentDescription = null,
                  tint = if (state.canUndo) LavenderSoft else Color.White.copy(alpha = 0.4f),
                  modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                EmbossedArcadeText(
                  text = "Undo",
                  style = MaterialTheme.typography.labelLarge,
                  color = if (state.canUndo) Color.White else Color.White.copy(alpha = 0.45f),
                )
              }

              if (state.mode == PuzzleMode.ZEN) {
                GlassPillButton(
                  onClick = onRefreshZen,
                  modifier = Modifier
                    .height(48.dp)
                    .testTag("zen_refresh_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Refresh pieces",
                    tint = LavenderSoft,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }

            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              GlassIconButton(
                onClick = onToggleFacets,
                isActive = profile.facetSymbolsEnabled,
                modifier = Modifier
                  .size(48.dp)
                  .testTag("toggle_facets_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Category,
                  contentDescription = "Toggle block facet symbols",
                  tint = if (profile.facetSymbolsEnabled) Color.White else Color.White.copy(alpha = 0.55f),
                  modifier = Modifier.size(22.dp),
                )
              }
              GlassIconButton(
                onClick = onToggleSound,
                isActive = profile.soundEnabled,
                modifier = Modifier
                  .size(48.dp)
                  .testTag("toggle_sound_button"),
              ) {
                Icon(
                  imageVector = if (profile.soundEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                  contentDescription = "Toggle sound effects",
                  tint = if (profile.soundEnabled) Color.White else Color.White.copy(alpha = 0.55f),
                  modifier = Modifier.size(22.dp),
                )
              }
            }
          }
        }
      }

      // Floating Dragged Piece Overlay (following touch above finger)
      val activeDragIdx = draggedTrayIndex
      val activeRootPos = dragRootPosition
      val draggedPiece = activeDragIdx?.let { state.tray.getOrNull(it) }
      if (draggedPiece != null && activeRootPos != null && boardBoundsInRoot != null) {
        val boardRect = boardBoundsInRoot!!
        val boardCellDp = with(density) { (boardRect.width / BOARD_SIZE).toDp() }
        val totalW = boardCellDp * draggedPiece.cols
        val totalH = boardCellDp * draggedPiece.rows
        val totalWPx = with(density) { totalW.toPx() }
        val totalHPx = with(density) { totalH.toPx() }

        Box(
          modifier = Modifier
            .zIndex(50f)
            .offset {
              IntOffset(
                x = (activeRootPos.x - totalWPx / 2f).roundToInt(),
                y = (activeRootPos.y - dragLiftPx - totalHPx / 2f).roundToInt(),
              )
            },
        ) {
          MiniPiecePreview(
            piece = draggedPiece,
            cellSize = boardCellDp * 0.92f,
            gap = 3.dp,
            showFacetSymbol = profile.facetSymbolsEnabled,
          )
        }
      }

      // Pause / Stage Cleared / Game Over Glossy Overlay
      val showOverlay = state.isPaused || state.isGameOver || state.isStageCleared
      AnimatedVisibility(
        visible = showOverlay,
        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.92f, animationSpec = tween(220)),
        exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.94f, animationSpec = tween(150)),
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color(0x52070212))
            .clickable(enabled = false) {},
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier = Modifier
              .widthIn(max = 340.dp)
              .fillMaxWidth()
              .padding(horizontal = 24.dp),
            contentAlignment = Alignment.TopCenter,
          ) {
            PurpleGlassCard(
              shape = RoundedCornerShape(24.dp),
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 30.dp),
            ) {
              Column(
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 40.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                val headline = when {
                  state.isStageCleared -> if (state.mode == PuzzleMode.DAILY_CHALLENGE) "Daily Clear!" else "Stage Cleared!"
                  state.isGameOver -> "No Moves Left"
                  else -> "Game Paused"
                }
                EmbossedArcadeText(
                  text = headline,
                  style = MaterialTheme.typography.headlineMedium,
                  color = Color.White,
                )
                Text(
                  text = if (state.isPaused) "Take a break and come back soon!" else "Score: ${numberFormat.format(state.score)}  •  Lines: ${state.linesCleared}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = LavenderSoft,
                )

                if (state.isStageCleared && state.mode == PuzzleMode.JOURNEY) {
                  GlowingArcadeButton(
                    onClick = onNextJourneyStage,
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    PlayTriangle3DIcon(modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    EmbossedArcadeText("Next Stage", style = MaterialTheme.typography.titleMedium, color = Color.White)
                  }
                } else if (state.isPaused) {
                  GlowingArcadeButton(
                    onClick = { onSetPaused(false) },
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    PlayTriangle3DIcon(modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    EmbossedArcadeText("Resume", style = MaterialTheme.typography.titleMedium, color = Color.White)
                  }
                } else {
                  GlowingArcadeButton(
                    onClick = onRestart,
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(6.dp))
                    EmbossedArcadeText("PLAY AGAIN", style = MaterialTheme.typography.titleMedium, color = Color.White)
                  }
                }

                if (state.isPaused) {
                  GlassPillButton(
                    onClick = onRestart,
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(48.dp),
                  ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = LavenderSoft)
                    Spacer(Modifier.width(8.dp))
                    Text("Restart Board", style = MaterialTheme.typography.labelLarge, color = Color.White)
                  }
                }

                GlassPillButton(
                  onClick = onExitHome,
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                ) {
                  Icon(Icons.Filled.Home, contentDescription = null, tint = LavenderSoft)
                  Spacer(Modifier.width(8.dp))
                  Text("Back to Home", style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
              }
            }

            // Glowing top emblem badge
            val badgeBrush = if (state.isStageCleared || state.isGameOver) {
              Brush.verticalGradient(listOf(GoldAmber, Color(0xFFB45309)))
            } else {
              Brush.verticalGradient(listOf(VioletGlow, Color(0xFF5B21B6)))
            }
            Box(
              modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(badgeBrush)
                .border(2.dp, Color.White.copy(alpha = 0.92f), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              if (state.isStageCleared || state.isGameOver) {
                Trophy3DIcon(modifier = Modifier.size(30.dp))
              } else {
                Icon(
                  imageVector = Icons.Filled.Pause,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(30.dp),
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
private fun MiniPiecePreview(
  piece: BlockPiece,
  cellSize: Dp,
  gap: Dp = 3.dp,
  showFacetSymbol: Boolean = true,
) {
  val occupied = remember(piece.id) { piece.offsets.map { it.row to it.col }.toSet() }
  Column(verticalArrangement = Arrangement.spacedBy(gap)) {
    for (r in 0 until piece.rows) {
      Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
        for (c in 0 until piece.cols) {
          if ((r to c) in occupied) {
            GlassBlockCell(
              glassColor = piece.color,
              showFacetSymbol = showFacetSymbol,
              modifier = Modifier.size(cellSize),
            )
          } else {
            Spacer(modifier = Modifier.size(cellSize))
          }
        }
      }
    }
  }
}

@Composable
private fun ShatterBurstOverlay(
  burst: ShatterBurst,
  modifier: Modifier = Modifier,
) {
  val progress = remember(burst.id) { Animatable(0f) }
  LaunchedEffect(burst.id) {
    progress.snapTo(0f)
    progress.animateTo(1f, animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing))
  }

  val p = progress.value
  if (p < 1f) {
    Box(modifier = modifier) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val cellW = size.width / BOARD_SIZE
        val cellH = size.height / BOARD_SIZE
        burst.cells.forEachIndexed { idx, (r, c, color) ->
          val baseColor = when (color) {
            GlassColor.SAPPHIRE -> SapphireTop
            GlassColor.RUBY -> RubyTop
            GlassColor.AMBER -> AmberTop
            GlassColor.EMERALD -> EmeraldTop
            GlassColor.AMETHYST -> AmethystTop
            GlassColor.CYAN -> CyanTop
          }
          val cx = (c + 0.5f) * cellW
          val cy = (r + 0.5f) * cellH
          for (shard in 0 until 4) {
            val angle = (idx * 0.7f + shard * 1.57f).toDouble()
            val dist = p * cellW * 0.85f
            val sx = cx + (cos(angle) * dist).toFloat()
            val sy = cy + (sin(angle) * dist).toFloat()
            drawCircle(
              color = baseColor.copy(alpha = (1f - p) * 0.9f),
              radius = (1f - p * 0.5f) * 4.dp.toPx(),
              center = Offset(sx, sy),
            )
          }
        }
      }

      if (burst.combo >= 2 || burst.pointsAwarded >= 150) {
        Box(
          modifier = Modifier
            .align(Alignment.Center)
            .offset(y = ((-28) * p).dp)
            .clip(CircleShape)
            .background(Color(0xCC3B0764).copy(alpha = 1f - p * 0.7f))
            .border(1.dp, GoldAmber.copy(alpha = 1f - p * 0.7f), CircleShape)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
          Text(
            text = if (burst.combo >= 2) "+${burst.pointsAwarded}  x${burst.combo}!" else "+${burst.pointsAwarded}!",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = GoldAmber.copy(alpha = 1f - p * 0.5f),
          )
        }
      }
    }
  }
}
