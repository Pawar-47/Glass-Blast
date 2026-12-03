package com.glassblast.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import java.io.File

/**
 * The ambient bed.
 *
 * A twelve-second synthesised pad, looped. It lives on its own [MediaPlayer] so the music
 * toggle and the effects toggle are genuinely independent, and so the loop keeps playing
 * across screen changes rather than restarting with each composition.
 */
class GlassAmbient(context: Context) {

    private var player: MediaPlayer? = null
    private var enabled = true

    private val file: File by lazy {
        val directory = File(context.cacheDir, "glass-sounds").apply { mkdirs() }
        File(directory, "ambient.wav").also { target ->
            if (!target.exists() || target.length() < 64) {
                GlassSynth.writeWav(target, GlassSynth.renderAmbientLoop())
            }
        }
    }

    fun setEnabled(value: Boolean) {
        enabled = value
        if (value) start() else stop()
    }

    private fun start() {
        if (player?.isPlaying == true) return
        runCatching {
            val created = MediaPlayer()
            created.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            created.setDataSource(file.absolutePath)
            created.isLooping = true
            created.setVolume(0.28f, 0.28f)
            created.prepare()
            created.start()
            player = created
        }
    }

    private fun stop() {
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
    }

    fun release() {
        stop()
    }
}

@Composable
fun rememberGlassAmbient(enabled: Boolean): GlassAmbient {
    val context = LocalContext.current
    val ambient = remember { GlassAmbient(context) }
    DisposableEffect(Unit) {
        onDispose { ambient.release() }
    }
    LaunchedEffect(enabled) {
        ambient.setEnabled(enabled)
    }
    return ambient
}
