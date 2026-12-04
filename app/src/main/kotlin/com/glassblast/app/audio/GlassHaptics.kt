package com.glassblast.app.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Haptics.
 *
 * Glass Blast uses short, low-amplitude taps: a tick when a piece lifts, a slightly firmer
 * tap when it settles, a texture of taps when a clear happens. Nothing buzzes for a whole
 * animation, and the whole system switches off from settings.
 */
class GlassHaptics(context: Context) {

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(VibratorManager::class.java)
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    var enabled: Boolean = true

    private fun oneShot(durationMs: Long, amplitude: Int) {
        if (!enabled) return
        val device = vibrator ?: return
        if (!device.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                device.vibrate(
                    VibrationEffect.createOneShot(
                        durationMs,
                        amplitude.coerceIn(1, VibrationEffect.DEFAULT_AMPLITUDE),
                    ),
                )
            } else {
                @Suppress("DEPRECATION")
                device.vibrate(durationMs)
            }
        }
    }

    fun pickup() = oneShot(12, 60)

    fun place() = oneShot(18, 90)

    fun invalid() = oneShot(30, 140)

    fun shatter(intensity: Int) {
        // Longer, stronger clears get a slightly longer tick — never a long buzz.
        val duration = (22 + intensity * 4).toLong().coerceAtMost(60)
        oneShot(duration, 120)
    }

    fun combo() = oneShot(26, 150)

    /** A short three-beat pattern: a milestone is felt as well as heard. */
    fun milestone() {
        if (!enabled) return
        val device = vibrator ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                device.vibrate(
                    VibrationEffect.createWaveform(
                        longArrayOf(0, 20, 40, 20, 40, 30),
                        intArrayOf(0, 140, 0, 160, 0, 190),
                        -1,
                    ),
                )
            } else {
                @Suppress("DEPRECATION")
                device.vibrate(90)
            }
        }
    }

    fun win() {
        if (!enabled) return
        val device = vibrator ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                device.vibrate(
                    VibrationEffect.createWaveform(longArrayOf(0, 24, 60, 40), intArrayOf(0, 120, 0, 160), -1),
                )
            } else {
                @Suppress("DEPRECATION")
                device.vibrate(120)
            }
        }
    }

    /**
     * A celebration, scaled by tier.
     *
     * One beat for an achievement worth noticing, two for a bigger one, and a short four-beat
     * pattern for the top tier. Amplitudes stay inside the comfortable range — this is a
     * reward, not a jolt — and the whole thing is silent when the setting is off.
     */
    fun celebrate(tier: Int) {
        if (!enabled) return
        val timings = when {
            tier >= 4 -> longArrayOf(0, 18, 46, 18, 46, 24)
            tier == 3 -> longArrayOf(0, 20, 52, 26)
            tier == 2 -> longArrayOf(0, 22, 50)
            else -> longArrayOf(0, 18)
        }
        val amplitudes = when {
            tier >= 4 -> intArrayOf(0, 140, 0, 170, 0, 200)
            tier == 3 -> intArrayOf(0, 130, 0, 170)
            tier == 2 -> intArrayOf(0, 120, 0)
            else -> intArrayOf(0, 100)
        }
        val device = vibrator ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                device.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                device.vibrate(40L + tier * 10L)
            }
        }
    }
}
