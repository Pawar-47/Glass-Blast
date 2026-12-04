package com.glassblast.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

/**
 * The ambient bed, in two layers.
 *
 * Two sixteen-second loops are synthesised: a calm pad and a softer lift built on the same
 * harmony an octave up. Both loop from the moment music is enabled; the lift is simply mixed
 * to silence. Building a streak raises its level and lowers the pad's, so the music gets more
 * energetic *without* cutting to a different track — and when the streak ends the crossfade
 * runs the other way. The mix is ramped over about a third of a second, so no step is audible.
 *
 * Both players are paused and resumed with the lifecycle, so music never plays over the home
 * screen and never restarts when the player comes back.
 */
class GlassAmbient(context: Context) {

    private var calm: MediaPlayer? = null
    private var lift: MediaPlayer? = null
    private var enabled = true
    private var intensity = 0f

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var ramp: Job? = null

    private val directory: File by lazy {
        File(context.cacheDir, "glass-sounds").apply { mkdirs() }
    }

    private fun fileFor(name: String, render: () -> ShortArray): File =
        File(directory, "$name.wav").also { target ->
            if (!target.exists() || target.length() < 64) {
                GlassSynth.writeWav(target, render())
            }
        }

    fun setEnabled(value: Boolean) {
        enabled = value
        if (value) start() else stop()
    }

    /**
     * 0 = the calm bed alone; 1 = the lift at full strength. Called whenever the streak
     * changes; the ramp is restarted from the current mix rather than from a default.
     */
    fun setIntensity(value: Float) {
        val target = value.coerceIn(0f, 1f)
        if (target == intensity && ramp?.isActive != true) return
        ramp?.cancel()
        val from = intensity
        ramp = scope.launch {
            val steps = 12
            for (step in 1..steps) {
                applyMix(from + (target - from) * (step / steps.toFloat()))
                delay(24)
            }
            intensity = target
        }
    }

    private fun applyMix(value: Float) {
        val mix = value.coerceIn(0f, 1f)
        runCatching {
            calm?.setVolume(BASE_VOLUME * (1f - 0.55f * mix), BASE_VOLUME * (1f - 0.55f * mix))
            lift?.setVolume(BASE_VOLUME * 0.85f * mix, BASE_VOLUME * 0.85f * mix)
        }
    }

    private fun open(file: File, volume: Float): MediaPlayer? = runCatching {
        val created = MediaPlayer()
        created.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build(),
        )
        created.setDataSource(file.absolutePath)
        created.isLooping = true
        created.setVolume(volume, volume)
        created.prepare()
        created.start()
        created
    }.getOrNull()

    private fun start() {
        if (calm?.isPlaying == true) return
        runCatching { lift?.release() }
        runCatching { calm?.release() }
        calm = open(fileFor("ambient") { GlassSynth.renderAmbientLoop() }, BASE_VOLUME)
        lift = open(fileFor("ambient_lift") { GlassSynth.renderAmbientLift() }, 0f)
        applyMix(intensity)
    }

    private fun stop() {
        ramp?.cancel()
        runCatching {
            calm?.stop()
            calm?.release()
        }
        runCatching {
            lift?.stop()
            lift?.release()
        }
        calm = null
        lift = null
    }

    fun release() {
        stop()
        scope.cancel()
    }

    private companion object {
        const val BASE_VOLUME = 0.26f
    }
}

@Composable
fun rememberGlassAmbient(enabled: Boolean): GlassAmbient {
    val context = LocalContext.current
    val ambient = remember { GlassAmbient(context) }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        // Music pauses with the app and resumes where it left off: a game that keeps playing in a
        // pocket is not a game a player will leave switched on.
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> ambient.setEnabled(false)
                androidx.lifecycle.Lifecycle.Event.ON_START -> ambient.setEnabled(enabled)
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            ambient.release()
        }
    }
    LaunchedEffect(enabled) {
        ambient.setEnabled(enabled)
    }
    return ambient
}
