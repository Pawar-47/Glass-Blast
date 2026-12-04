package com.glassblast.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.glassblast.app.R

/**
 * The background music.
 *
 * It is one recorded track, not a synthesiser: **Heavenly Loop** by isaiah658, from OpenGameArt,
 * released CC0 — about 1.2 MB of OGG in `res/raw/heavenly_loop.ogg`, which is the whole of the
 * music in the APK. The previous bed was synthesised in code and it is gone rather than
 * retuned: a pad built from a handful of sine partials has no space in it, and lowering its
 * volume only made a poor sound quieter.
 *
 * The rules that keep it background music rather than a nuisance:
 *
 * 1. **One player, ever.** It is created once, looped, and paused and resumed — never
 *    restarted — so a recomposition, a move or a screen change cannot restart the track.
 * 2. **Low.** It sits well under the effect bus, and the effects are louder, so a shatter is
 *    audible over it.
 * 3. **It stops with the app.** The lifecycle observer pauses it on `ON_STOP` and resumes it
 *    on `ON_START`, so pocketing the phone does not play it and returning does not restart it.
 * 4. **It is released when it is disposed**, and a second instance is never created while a
 *    first one is alive, so two tracks can never overlap.
 * 5. **A failure is silent, not fatal.** A device that refuses the file gets no music rather
 *    than a crash.
 */
class GlassAmbient(private val context: Context) {

    private val attributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private var player: MediaPlayer? = null

    /** The preference, so a resume after `ON_STOP` knows whether it should start at all. */
    private var wanted = true

    fun setEnabled(value: Boolean) {
        wanted = value
        if (value) start() else pause()
    }

    private fun start() {
        if (!wanted) return
        val ready = player ?: open()?.also { player = it }
        if (ready == null) return
        runCatching {
            if (!ready.isPlaying) ready.start()
        }
    }

    private fun pause() {
        runCatching {
            player?.let { if (it.isPlaying) it.pause() }
        }
    }

    private fun open(): MediaPlayer? = runCatching {
        MediaPlayer().apply {
            setAudioAttributes(attributes)
            // The raw asset is opened as a descriptor rather than a URI: the descriptor is the
            // one form every API level and every OEM reads a bundled raw resource from.
            context.resources.openRawResourceFd(R.raw.heavenly_loop).use { descriptor ->
                setDataSource(descriptor.fileDescriptor, descriptor.startOffset, descriptor.length)
            }
            // The track is written to loop; the player loops it at the stream level, so
            // there is no re-open between passes and therefore no gap and no click.
            isLooping = true
            setVolume(VOLUME, VOLUME)
            prepare()
            start()
        }
    }.getOrNull()

    fun release() {
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
    }

    private companion object {
        /**
         * Music level. Low enough to sit under the effects, high enough to be heard on a
         * phone speaker at a quiet hour — the track itself is already soft.
         */
        const val VOLUME = 0.34f
    }
}

/**
 * Remembers the one music player of the composition.
 *
 * The player outlives every screen, because it is remembered at the application root: a screen
 * change therefore cannot stop and start it. It pauses with the app's lifecycle and resumes
 * only if the Music setting is still on, so returning to a game never restarts the track and a
 * pocketed phone is silent.
 */
@Composable
fun rememberGlassAmbient(enabled: Boolean): GlassAmbient {
    val context = LocalContext.current
    val ambient = remember(context) { GlassAmbient(context) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    // The observer is created once, so it must read the *current* preference: a player who
    // switches the music off and then backgrounds the app must not get it back on returning.
    val current = rememberUpdatedState(enabled)
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> ambient.setEnabled(false)
                Lifecycle.Event.ON_START -> ambient.setEnabled(current.value)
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
        // Only a change of the setting reaches this: a recomposition with the same value does
        // not run it, which is what keeps the track from restarting on every move.
        ambient.setEnabled(enabled)
    }
    return ambient
}
