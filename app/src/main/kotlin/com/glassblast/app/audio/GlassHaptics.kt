package com.glassblast.app.audio

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Haptics.
 *
 * Every pattern is data: [HapticPatterns] decides what a shatter, a place or a refusal feels
 * like, and this class only decides whether and how a device can play it. That split is why
 * the patterns can be unit-tested on the JVM and why a change of strength cannot change the
 * shape of an event.
 *
 * The rules the engine enforces, in the order they matter:
 *
 * 1. **The player's switch wins.** [enabled] is written from the Haptics setting on every
 *    recomposition, and it silences every call, including a celebration.
 * 2. **The system's switch wins too.** Android's own "touch feedback" setting is read before
 *    every effect, so a player who has turned haptics off at the OS level is never buzzed.
 * 3. **One effect at a time.** A new effect cancels the one still playing rather than adding
 *    to it, so two events in the same frame cannot overlap into a buzz.
 * 4. **Frequency is capped.** The ordinary ticks (tap, select, pickup, move, place, shatter)
 *    share a [MIN_TICK_GAP_MS] gate, so a drag that fires many callbacks still feels like a
 *    tap. Rewards and celebrations bypass it, because they are rare and must never be lost.
 * 5. **Devices without amplitude control still work.** Android ignores an amplitude array on
 *    those devices, which is exactly the graceful behaviour wanted: the pattern's rhythm is
 *    still felt, only its strength is not.
 */
class GlassHaptics(context: Context) {

    private val resolver = context.contentResolver

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(VibratorManager::class.java)
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    /** Written from the Haptics setting, so switching it off silences everything at once. */
    var enabled: Boolean = true

    /** Written from the Haptics strength setting. */
    var strength: HapticStrength = HapticStrength.MEDIUM

    private var lastTickAt = 0L

    private fun systemAllows(): Boolean = runCatching {
        Settings.System.getInt(
            resolver,
            Settings.System.HAPTIC_FEEDBACK_ENABLED,
            1,
        ) == 1
    }.getOrDefault(true)

    private fun ready(): Boolean {
        if (!enabled || !systemAllows()) return false
        val device = vibrator ?: return false
        return device.hasVibrator()
    }

    /** A frequent tick: gated by [MIN_TICK_GAP_MS], so one gesture cannot become a buzz. */
    private fun tick(event: HapticEvent, intensity: Int = 0) {
        if (!ready()) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastTickAt < MIN_TICK_GAP_MS) return
        lastTickAt = now
        play(HapticPatterns.forEvent(event, strength, intensity))
    }

    /** A rare reward: never suppressed by the tick gate, which exists for frequent events. */
    private fun reward(event: HapticEvent) {
        if (!ready()) return
        play(HapticPatterns.forEvent(event, strength))
    }

    private fun play(pattern: HapticPattern) {
        val device = vibrator ?: return
        // Cradle the whole call: a device or an OEM that refuses a waveform must never take
        // the game down, and a haptic is never worth an exception.
        runCatching {
            device.cancel()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                device.vibrate(
                    VibrationEffect.createWaveform(
                        pattern.timingsMs,
                        pattern.amplitudes,
                        -1,
                    ),
                )
            } else {
                @Suppress("DEPRECATION")
                device.vibrate(pattern.totalMs)
            }
        }
    }

    /** An ordinary button press: the subtlest tick in the vocabulary. */
    fun tap() = tick(HapticEvent.TAP)

    /** A dock slot or a board tile chosen, without lifting it. */
    fun select() = tick(HapticEvent.SELECT)

    /** A piece lifted out of the dock. */
    fun pickup() = tick(HapticEvent.PICKUP)

    /** A falling piece moved or turned. */
    fun move() = tick(HapticEvent.MOVE)

    /** A piece settled into the board. */
    fun place() = tick(HapticEvent.PLACE)

    /** A drop the rules refused: a short double knock. */
    fun invalid() = tick(HapticEvent.INVALID)

    /** Glass broken; more lines break a little harder, never longer. */
    fun shatter(lines: Int) = tick(HapticEvent.SHATTER, intensity = lines)

    /** A combo or a chain. */
    fun combo() = tick(HapticEvent.COMBO)

    /**
     * The heaviest impact in the game: an explosive pane, a multi-line break.
     *
     * The brief calls this the hammer's weight. There is no hammer tool in Glass Blast, so
     * this is the impact the heaviest clear earns rather than a tool the game does not have.
     */
    fun impact() = tick(HapticEvent.IMPACT)

    /** A milestone reached. */
    fun milestone() = reward(HapticEvent.MILESTONE)

    /** A level won. */
    fun win() = reward(HapticEvent.WIN)

    /** A celebration, scaled by tier: one beat up to four, never a sustained shake. */
    fun celebrate(tier: Int) {
        if (!ready()) return
        play(HapticPatterns.celebrate(tier, strength))
    }

    private companion object {
        /**
         * The least time between two ordinary ticks. Long enough that a drag's own stream of
         * callbacks reads as one tap, short enough that a fast player never misses one.
         */
        const val MIN_TICK_GAP_MS = 28L
    }
}

/**
 * The one haptics engine of the composition, for the components that draw buttons.
 *
 * It is a local rather than a parameter so that every button in the game — home, settings,
 * sheets, gameplay — gains the same subtle press without each screen handing one down, and a
 * screen previewed on its own simply gets no haptic rather than a crash.
 */
val LocalGlassHaptics = staticCompositionLocalOf<GlassHaptics?> { null }
