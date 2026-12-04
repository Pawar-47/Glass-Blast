package com.glassblast.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import com.glassblast.app.audio.GlassHaptics
import com.glassblast.app.game.GameViewModel
import com.glassblast.app.ui.GlassBlastApp

/**
 * The single Activity.
 *
 * All state lives in [GameViewModel] and all rendering in Compose, so this class has exactly
 * one job: install the tree. Because the view model survives configuration changes and the
 * live position is written to disk after every move, a rotation, a backgrounding, or the
 * process being killed all leave the player where they left off.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val haptics = GlassHaptics(this)

        setContent {
            val viewModel: GameViewModel = viewModel()
            val rememberedHaptics = remember { haptics }
            // Exiting is the Activity's own job, so it is handed to the tree rather than a
            // screen reaching for the platform. finishAndRemoveTask leaves no empty task behind.
            GlassBlastApp(
                viewModel = viewModel,
                haptics = rememberedHaptics,
                onExit = { finishAndRemoveTask() },
            )
        }
    }
}
