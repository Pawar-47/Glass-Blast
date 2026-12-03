package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppScreen
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.FallingBlocksScreen
import com.example.ui.screens.Gameplay8x8Screen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.JourneyMapScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.GlassBlastTheme
import com.example.viewmodel.GlassBlastViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )
    setContent {
      GlassBlastTheme {
        GlassBlastApp()
      }
    }
  }
}

@Composable
fun GlassBlastApp(
  viewModel: GlassBlastViewModel = viewModel(),
) {
  val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
  val profile by viewModel.profile.collectAsStateWithLifecycle()
  val boardState by viewModel.boardState.collectAsStateWithLifecycle()
  val fallingState by viewModel.fallingState.collectAsStateWithLifecycle()
  val achievements by viewModel.achievements.collectAsStateWithLifecycle()

  when (currentScreen) {
    AppScreen.HOME -> {
      HomeScreen(
        profile = profile,
        onPlayClassic = { viewModel.startClassicGame() },
        onOpenJourney = { viewModel.navigateTo(AppScreen.JOURNEY_MAP) },
        onPlayDaily = { viewModel.startDailyChallenge() },
        onPlayFalling = { viewModel.startFallingBlocks() },
        onPlayZen = { viewModel.startZenGame() },
        onNavigateTab = { viewModel.navigateTo(it) },
      )
    }

    AppScreen.GAMEPLAY_8X8 -> {
      Gameplay8x8Screen(
        state = boardState,
        profile = profile,
        onSelectTrayPiece = { viewModel.selectTrayPiece(it) },
        onUpdateHover = { anchor, idx -> viewModel.updateHoverAnchor(anchor, idx) },
        onPlaceAt = { r, c, idx -> viewModel.placePieceAtCell(r, c, idx) },
        onClearHover = { viewModel.clearHover() },
        onUndo = { viewModel.undoLastMove() },
        onRefreshZen = { viewModel.refreshZenTray() },
        onToggleFacets = { viewModel.toggleFacetSymbols() },
        onToggleSound = { viewModel.toggleSound() },
        onSetPaused = { viewModel.setPaused8x8(it) },
        onRestart = { viewModel.restartCurrent8x8() },
        onNextJourneyStage = {
          val nextStageNum = (boardState.journeyStage + 1).coerceAtMost(viewModel.journeyStages.size)
          val stage = viewModel.journeyStages.first { it.stageNumber == nextStageNum }
          viewModel.startJourneyStage(stage)
        },
        onExitHome = { viewModel.navigateHome() },
      )
    }

    AppScreen.JOURNEY_MAP -> {
      JourneyMapScreen(
        stages = viewModel.journeyStages,
        unlockedUpTo = profile.journeyUnlockedStage,
        onSelectStage = { viewModel.startJourneyStage(it) },
        onBack = { viewModel.navigateHome() },
      )
    }

    AppScreen.FALLING_BLOCKS -> {
      FallingBlocksScreen(
        state = fallingState,
        profile = profile,
        onMoveLeft = { viewModel.moveFallingHorizontal(-1) },
        onMoveRight = { viewModel.moveFallingHorizontal(1) },
        onRotate = { viewModel.rotateFallingPiece() },
        onSoftDrop = { viewModel.stepFallingDown() },
        onHardDrop = { viewModel.hardDropFallingPiece() },
        onToggleSound = { viewModel.toggleSound() },
        onToggleFacets = { viewModel.toggleFacetSymbols() },
        onSetPaused = { viewModel.setFallingPaused(it) },
        onRestart = { viewModel.startFallingBlocks() },
        onExitHome = { viewModel.navigateHome() },
      )
    }

    AppScreen.ACHIEVEMENTS -> {
      AchievementsScreen(
        profile = profile,
        achievements = achievements,
        onNavigateTab = { viewModel.navigateTo(it) },
        onBack = { viewModel.navigateHome() },
      )
    }

    AppScreen.SETTINGS -> {
      SettingsScreen(
        profile = profile,
        onToggleSound = { viewModel.toggleSound() },
        onToggleFacets = { viewModel.toggleFacetSymbols() },
        onToggleHaptics = { viewModel.toggleHaptics() },
        onResetProgress = { viewModel.resetAllProgress() },
        onNavigateTab = { viewModel.navigateTo(it) },
        onBack = { viewModel.navigateHome() },
      )
    }
  }
}
