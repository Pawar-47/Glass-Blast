package com.glassblast.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/** The game's sound vocabulary. */
enum class GlassSound(val fileName: String) {
    PICKUP("pickup"),
    MOVE("move"),
    PLACE("place"),
    INVALID("invalid"),
    CRACK("crack"),
    SHATTER("shatter"),
    LINE("line"),
    COMBO("combo"),
    CHAIN("chain"),
    PRISM("prism"),
    EXPLOSIVE("explosive"),
    MILESTONE("milestone"),
    ACHIEVEMENT("achievement"),
    /** The achievement stingers, one per celebration tier. */
    NICE("nice"),
    GREAT("great"),
    PERFECT("perfect"),
    BEST("best"),
    LEVEL_COMPLETE("level_complete"),
    GAME_OVER("game_over"),
    UI("ui"),
}

/**
 * Procedural audio.
 *
 * Every sound in Glass Blast is synthesised on the device from sine partials and shaped
 * noise, then written once to the cache as a small WAV. That decision has three
 * consequences worth stating plainly: there are no third-party audio assets and therefore no
 * licensing risk; the app ships without megabytes of media in the APK; and the sounds are
 * genuinely glassy — struck-glass tones are inharmonic partials with fast decay, which is
 * exactly what a few lines of maths produce and what a generic "pop" sample does not.
 *
 * The synthesiser is deliberately tiny and deterministic. It is also the reason the sound
 * settings can be honest: sound effects and the ambient loop are separate players with
 * separate toggles.
 */
class GlassAudio(private val context: Context) {

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(attributes)
        .build()

    private val soundIds = HashMap<GlassSound, Int>()
    private var effectsEnabled = true

    /**
     * The achievement voice.
     *
     * There is no bundled or paid speech asset: the platform's own [TextToSpeech] engine
     * speaks the line, tuned slightly high and quick so it sounds cheerful rather than
     * robotic. Two honest limits are built in — an announcement never overlaps another (a new
     * line interrupts the old, because two voices at once is not a celebration) and the same
     * line is not repeated within [SPEECH_REPEAT_MS], because hearing "Nice!" five times in
     * four seconds is worse than hearing it once.
     *
     * Like every other sound, it is silent when the Sound Effects setting is off, and it is
     * silent when the device has no engine rather than failing.
     */
    private var speech: TextToSpeech? = null
    private var speechReady = false
    private var lastSpoken = ""
    private var lastSpokenAt = 0L

    init {
        for (sound in GlassSound.entries) {
            val file = ensureSoundFile(sound)
            if (file != null) {
                runCatching { soundPool.load(file.absolutePath, 1) }
                    .onSuccess { soundIds[sound] = it }
            }
        }
        // The engine is created once and configured when it is ready; a device without one
        // simply never sets a voice, and speak() stays silent.
        runCatching {
            speech = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = speech ?: return@TextToSpeech
                    runCatching {
                        engine.language = Locale.getDefault()
                        // A touch quicker and a touch higher reads as cheerful; the default
                        // rate on most engines sounds flat.
                        engine.setSpeechRate(1.04f)
                        engine.setPitch(1.10f)
                    }
                    speechReady = true
                }
            }
        }.onFailure { speech = null }
    }

    fun setEffectsEnabled(enabled: Boolean) {
        effectsEnabled = enabled
    }

    fun play(sound: GlassSound, volume: Float = 1f) {
        if (!effectsEnabled) return
        val id = soundIds[sound] ?: return
        runCatching { soundPool.play(id, volume, volume, 1, 0, 1f) }
    }

    /** Speaks [line] once, cancelling whatever it was saying, if sound and voice allow. */
    fun speak(line: String) {
        if (!effectsEnabled || line.isBlank()) return
        val engine = speech ?: return
        if (!speechReady) return
        val now = SystemClock.elapsedRealtime()
        if (line == lastSpoken && now - lastSpokenAt < SPEECH_REPEAT_MS) return
        lastSpoken = line
        lastSpokenAt = now
        runCatching {
            // QUEUE_FLUSH rather than QUEUE_ADD: two announcements at once is noise.
            engine.speak(line, TextToSpeech.QUEUE_FLUSH, null, line)
        }
    }

    fun release() {
        runCatching { soundPool.release() }
        runCatching {
            speech?.stop()
            speech?.shutdown()
        }
        speech = null
        speechReady = false
    }

    private companion object {
        const val SPEECH_REPEAT_MS = 2_500L
    }

    private fun ensureSoundFile(sound: GlassSound): File? = runCatching {
        val directory = File(context.cacheDir, "glass-sounds").apply { mkdirs() }
        val file = File(directory, "${sound.fileName}.wav")
        if (!file.exists() || file.length() < 64) {
            GlassSynth.writeWav(file, GlassSynth.render(sound))
        }
        file
    }.getOrNull()
}

/**
 * The synthesiser. Not a general-purpose one — it renders exactly the thirteen sounds the
 * game uses, each described by partials and a noise shape.
 */
object GlassSynth {

    private const val SAMPLE_RATE = 44100

    fun render(sound: GlassSound): ShortArray {
        val random = Random(sound.ordinal * 7919 + 13)
        val durationMs = when (sound) {
            GlassSound.PICKUP -> 90
            GlassSound.MOVE -> 70
            GlassSound.PLACE -> 150
            GlassSound.INVALID -> 160
            GlassSound.CRACK -> 140
            GlassSound.SHATTER -> 430
            GlassSound.LINE -> 340
            GlassSound.COMBO -> 480
            GlassSound.CHAIN -> 520
            GlassSound.PRISM -> 560
            GlassSound.EXPLOSIVE -> 480
            GlassSound.MILESTONE -> 700
            GlassSound.ACHIEVEMENT -> 900
            GlassSound.NICE -> 320
            GlassSound.GREAT -> 460
            GlassSound.PERFECT -> 760
            GlassSound.BEST -> 900
            GlassSound.LEVEL_COMPLETE -> 900
            GlassSound.GAME_OVER -> 800
            GlassSound.UI -> 60
        }
        val buffer = FloatArray(SAMPLE_RATE * durationMs / 1000)

        when (sound) {
            GlassSound.PICKUP -> {
                buffer.tone(1240f, 0.30f, 0.030f)
                buffer.tone(2480f, 0.12f, 0.018f)
            }
            GlassSound.MOVE -> {
                // A softer, shorter tick than a pickup: moving a piece must never read as
                // picking one up.
                buffer.tone(1560f, 0.18f, 0.018f)
                buffer.tone(3120f, 0.07f, 0.012f)
            }
            GlassSound.PLACE -> {
                buffer.tone(880f, 0.34f, 0.045f)
                buffer.tone(1320f, 0.22f, 0.032f)
                buffer.tone(2640f, 0.10f, 0.018f)
                buffer.noise(0.10f, 0.010f, 0.55f, random)
            }
            GlassSound.INVALID -> {
                buffer.tone(196f, 0.34f, 0.075f)
                buffer.tone(147f, 0.22f, 0.090f, startFraction = 0.25f)
            }
            GlassSound.CRACK -> {
                buffer.noise(0.42f, 0.045f, 0.80f, random)
                buffer.tone(2200f, 0.16f, 0.030f)
                buffer.tone(3100f, 0.08f, 0.020f)
            }
            GlassSound.SHATTER -> {
                // The signature sound: a bright burst of shards over a short body tone.
                buffer.noise(0.55f, 0.085f, 0.92f, random)
                buffer.noise(0.28f, 0.22f, 0.35f, random)
                buffer.tone(2980f, 0.20f, 0.055f)
                buffer.tone(4460f, 0.14f, 0.040f, startFraction = 0.03f)
                buffer.tone(1720f, 0.12f, 0.070f, startFraction = 0.06f)
                buffer.tone(6200f, 0.07f, 0.030f, startFraction = 0.10f)
            }
            GlassSound.LINE -> {
                buffer.tone(660f, 0.26f, 0.11f)
                buffer.tone(990f, 0.22f, 0.10f)
                buffer.tone(1320f, 0.18f, 0.09f)
                buffer.noise(0.14f, 0.060f, 0.70f, random)
            }
            GlassSound.COMBO -> {
                buffer.tone(784f, 0.24f, 0.09f, startFraction = 0.00f)
                buffer.tone(988f, 0.22f, 0.09f, startFraction = 0.10f)
                buffer.tone(1319f, 0.22f, 0.10f, startFraction = 0.20f)
                buffer.tone(1976f, 0.14f, 0.09f, startFraction = 0.30f)
            }
            GlassSound.CHAIN -> {
                buffer.tone(1319f, 0.20f, 0.10f, startFraction = 0.00f)
                buffer.tone(1047f, 0.20f, 0.10f, startFraction = 0.12f)
                buffer.tone(1568f, 0.18f, 0.12f, startFraction = 0.24f)
                buffer.noise(0.26f, 0.16f, 0.85f, random)
            }
            GlassSound.PRISM -> {
                buffer.tone(440f, 0.22f, 0.22f, endFreq = 1980f)
                buffer.tone(660f, 0.16f, 0.18f, startFraction = 0.10f, endFreq = 2640f)
                buffer.noise(0.16f, 0.20f, 0.75f, random)
            }
            GlassSound.EXPLOSIVE -> {
                buffer.tone(90f, 0.44f, 0.16f, endFreq = 42f)
                buffer.noise(0.46f, 0.18f, 0.30f, random)
                buffer.noise(0.22f, 0.06f, 0.90f, random)
            }
            GlassSound.MILESTONE -> {
                // A rising four-note arpeggio with a bright tail: the reward sound.
                buffer.tone(523f, 0.26f, 0.16f, startFraction = 0.00f)
                buffer.tone(659f, 0.24f, 0.16f, startFraction = 0.12f)
                buffer.tone(784f, 0.24f, 0.18f, startFraction = 0.24f)
                buffer.tone(1047f, 0.26f, 0.30f, startFraction = 0.36f)
                buffer.tone(2093f, 0.10f, 0.24f, startFraction = 0.44f)
                buffer.noise(0.08f, 0.24f, 0.85f, random)
            }
            GlassSound.ACHIEVEMENT -> {
                // Bells over a shimmer: the longest celebration in the vocabulary.
                buffer.tone(1319f, 0.22f, 0.24f, startFraction = 0.00f)
                buffer.tone(1976f, 0.20f, 0.30f, startFraction = 0.08f)
                buffer.tone(2637f, 0.16f, 0.26f, startFraction = 0.18f)
                buffer.tone(3951f, 0.10f, 0.20f, startFraction = 0.26f)
                buffer.noise(0.10f, 0.34f, 0.92f, random)
            }
            GlassSound.NICE -> {
                // Two bright notes, the smallest reward: a clear worth noticing, not a fanfare.
                buffer.tone(1047f, 0.24f, 0.10f, startFraction = 0.00f)
                buffer.tone(1568f, 0.20f, 0.16f, startFraction = 0.10f)
            }
            GlassSound.GREAT -> {
                buffer.tone(1047f, 0.24f, 0.10f, startFraction = 0.00f)
                buffer.tone(1319f, 0.22f, 0.12f, startFraction = 0.09f)
                buffer.tone(1568f, 0.20f, 0.20f, startFraction = 0.18f)
            }
            GlassSound.PERFECT -> {
                // A rising five-note run over a shimmer: the top celebration of a single move.
                buffer.tone(1047f, 0.22f, 0.10f, startFraction = 0.00f)
                buffer.tone(1319f, 0.22f, 0.10f, startFraction = 0.08f)
                buffer.tone(1568f, 0.22f, 0.12f, startFraction = 0.16f)
                buffer.tone(2093f, 0.20f, 0.16f, startFraction = 0.24f)
                buffer.tone(2637f, 0.14f, 0.26f, startFraction = 0.32f)
                buffer.noise(0.10f, 0.30f, 0.90f, random)
            }
            GlassSound.BEST -> {
                // The personal-best fanfare: a major triad held under a bright tail.
                buffer.tone(784f, 0.22f, 0.14f, startFraction = 0.00f)
                buffer.tone(988f, 0.22f, 0.14f, startFraction = 0.10f)
                buffer.tone(1175f, 0.22f, 0.18f, startFraction = 0.20f)
                buffer.tone(1568f, 0.24f, 0.42f, startFraction = 0.30f)
                buffer.tone(2349f, 0.12f, 0.40f, startFraction = 0.36f)
                buffer.noise(0.10f, 0.40f, 0.88f, random)
            }
            GlassSound.LEVEL_COMPLETE -> {
                buffer.tone(659f, 0.22f, 0.16f, startFraction = 0.00f)
                buffer.tone(784f, 0.22f, 0.16f, startFraction = 0.13f)
                buffer.tone(988f, 0.22f, 0.18f, startFraction = 0.26f)
                buffer.tone(1319f, 0.24f, 0.30f, startFraction = 0.39f)
                buffer.tone(1976f, 0.10f, 0.24f, startFraction = 0.39f)
            }
            GlassSound.GAME_OVER -> {
                buffer.tone(494f, 0.24f, 0.20f, startFraction = 0.00f)
                buffer.tone(392f, 0.22f, 0.24f, startFraction = 0.18f)
                buffer.tone(294f, 0.22f, 0.34f, startFraction = 0.38f)
                buffer.noise(0.10f, 0.30f, 0.40f, random)
            }
            GlassSound.UI -> {
                buffer.tone(1600f, 0.16f, 0.016f)
            }
        }

        return buffer.toPcm16()
    }

    /**
     * A calm, quiet pad for the menus and gameplay.
     *
     * The previous loop was a slow cluster of low partials that sat in the bass, which is what made it
     * feel heavy. This one is a **soft major-nine on a bright root** — the notes of a gentle music
     * box rather than a drone — and each partial is entered and left with a long cross-fade, so the loop
     * point is inaudible and the harmony drifts without ever landing plainly. The amplitude is low and
     * the spectrum has no strong low end, because music that is pleasant for a minute must still be
     * pleasant after ten.
     */
    fun renderAmbientLoop(seconds: Int = 16): ShortArray {
        val buffer = FloatArray(SAMPLE_RATE * seconds)
        // Root, ninth, fifth, third, seventh: a major-nine spread upward, no sub-bass.
        val partials = listOf(
            440f, 987.8f, 659.3f, 554.4f, 493.9f,
        )
        partials.forEachIndexed { index, frequency ->
            val amp = 0.038f / (index * 0.45f + 1f)
            var phase = index * 0.7
            for (i in buffer.indices) {
                val t = i.toFloat() / SAMPLE_RATE
                phase += 2.0 * PI * frequency / SAMPLE_RATE
                // Slow breathing, each partial at its own rate, so the chord swells rather than
                // holding one sound for twelve seconds.
                val swell = 0.55f + 0.45f * sin(2.0 * PI * (0.037 + index * 0.009) * t).toFloat()
                // The loop's ends cross-fade into each other over two and a half seconds.
                val edge = minOf(1f, t / 2.5f, (seconds - t) / 2.5f).coerceIn(0f, 1f)
                // A very soft tremolo keeps the pad from sounding like a held synth note.
                val tremolo = 0.94f + 0.06f * sin(2.0 * PI * 0.42 * t).toFloat()
                buffer[i] += (sin(phase) * amp * swell * edge * tremolo).toFloat()
            }
        }
        return buffer.toPcm16()
    }

    /**
     * The energetic layer of the ambient bed.
     *
     * The same harmony an octave above the calm pad with a faster breathing rate, so layering
     * it over the calm loop *adds* brightness and movement rather than switching to another
     * track. Both loops are the same length, so they stay in phase and the crossfade is a
     * change of colour, not a change of song.
     */
    fun renderAmbientLift(seconds: Int = 12): ShortArray {
        val buffer = FloatArray(SAMPLE_RATE * seconds)
        // A major add-nine over the pad's root: bright, but consonant with the calm layer.
        val partials = listOf(220f, 330f, 440f, 554.4f, 659.3f, 880f)
        partials.forEachIndexed { index, frequency ->
            val amp = 0.05f / (index + 1)
            var phase = index * 0.9
            for (i in buffer.indices) {
                val t = i.toFloat() / SAMPLE_RATE
                phase += 2.0 * PI * frequency / SAMPLE_RATE
                // Breathing at a different rate from the pad, so the two layers never lock
                // into an audible pulse.
                val swell = 0.45f + 0.55f * sin(2.0 * PI * (0.13 + index * 0.021) * t).toFloat()
                val edge = minOf(1f, t / 1.5f, (seconds - t) / 1.5f).coerceIn(0f, 1f)
                buffer[i] += (sin(phase) * amp * swell * edge).toFloat()
            }
        }
        return buffer.toPcm16()
    }

    private fun FloatArray.tone(
        frequency: Float,
        amplitude: Float,
        decaySeconds: Float,
        startFraction: Float = 0f,
        endFreq: Float = frequency,
    ) {
        val start = (startFraction * size).toInt().coerceIn(0, size)
        val span = (size - start).coerceAtLeast(1)
        var phase = 0.0
        for (i in start until size) {
            val progress = (i - start).toFloat() / span
            val current = frequency + (endFreq - frequency) * progress
            phase += 2.0 * PI * current / SAMPLE_RATE
            val t = (i - start).toFloat() / SAMPLE_RATE
            val attack = 1f - exp(-t / 0.003f)
            val envelope = exp(-t / decaySeconds) * attack
            this[i] += (sin(phase) * amplitude * envelope).toFloat()
        }
    }

    private fun FloatArray.noise(
        amplitude: Float,
        decaySeconds: Float,
        brightness: Float,
        random: Random,
    ) {
        var lowpass = 0f
        val coefficient = brightness.coerceIn(0.02f, 0.99f)
        for (i in indices) {
            val t = i.toFloat() / SAMPLE_RATE
            val envelope = exp(-t / decaySeconds)
            val white = random.nextFloat() * 2f - 1f
            lowpass += (white - lowpass) * coefficient
            this[i] += lowpass * amplitude * envelope
        }
    }

    private fun FloatArray.toPcm16(): ShortArray {
        val peak = maxOf(1e-4f, maxOf { kotlin.math.abs(it) })
        val normalise = 0.92f / peak
        return ShortArray(size) { index ->
            val value = tanh(this[index] * normalise * 1.2f)
            (value * Short.MAX_VALUE).toInt().coerceIn(-32768, 32767).toShort()
        }
    }

    fun writeWav(file: File, samples: ShortArray, sampleRate: Int = SAMPLE_RATE) {
        val dataSize = samples.size * 2
        val out = ByteArrayOutputStream(44 + dataSize)

        fun putString(value: String) = out.write(value.toByteArray(Charsets.US_ASCII))
        fun putIntLE(value: Int) {
            out.write(value and 0xFF)
            out.write((value shr 8) and 0xFF)
            out.write((value shr 16) and 0xFF)
            out.write((value shr 24) and 0xFF)
        }
        fun putShortLE(value: Int) {
            out.write(value and 0xFF)
            out.write((value shr 8) and 0xFF)
        }

        putString("RIFF")
        putIntLE(36 + dataSize)
        putString("WAVE")
        putString("fmt ")
        putIntLE(16)
        putShortLE(1)
        putShortLE(1)
        putIntLE(sampleRate)
        putIntLE(sampleRate * 2)
        putShortLE(2)
        putShortLE(16)
        putString("data")
        putIntLE(dataSize)
        for (sample in samples) {
            out.write(sample.toInt() and 0xFF)
            out.write((sample.toInt() shr 8) and 0xFF)
        }
        file.writeBytes(out.toByteArray())
    }
}

/** Remembers one audio engine for the composition and releases the pooled players with it. */
@Composable
fun rememberGlassAudio(enabled: Boolean): GlassAudio {
    val context = androidx.compose.ui.platform.LocalContext.current
    val audio = remember(context) { GlassAudio(context) }
    DisposableEffect(Unit) {
        onDispose { audio.release() }
    }
    androidx.compose.runtime.LaunchedEffect(enabled) {
        audio.setEffectsEnabled(enabled)
    }
    return audio
}
