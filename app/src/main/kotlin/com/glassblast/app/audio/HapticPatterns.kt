package com.glassblast.app.audio

/**
 * How strongly a haptic event is felt.
 *
 * The four levels the settings screen offers, in the order it offers them. [gain] scales every
 * amplitude of a pattern; it never changes a pattern's shape, because the shape is what makes one
 * event distinguishable from another.
 */
enum class HapticStrength(val label: String, val gain: Float) {
    LIGHT("Light", 0.45f),
    MEDIUM("Medium", 0.68f),
    STRONG("Strong", 1f),
    VERY_STRONG("Very strong", 1.12f);

    companion object {
        /** The stored preference is an index; anything out of range falls back to [MEDIUM]. */
        fun fromIndex(index: Int): HapticStrength = entries.getOrNull(index) ?: MEDIUM
    }
}

/** Everything the game is allowed to feel like. */
enum class HapticEvent {
    /** An ordinary button press. */
    TAP,

    /** A dock slot or a tile chosen, without lifting it. */
    SELECT,

    /** A piece lifted out of the dock. */
    PICKUP,

    /** A piece moved or turned, mid-gesture. */
    MOVE,

    /** A piece settled into the board. */
    PLACE,

    /** A drop the rules refused. */
    INVALID,

    /** Glass broken. */
    SHATTER,

    /** The heaviest impact: an explosive pane or a multi-line break. */
    IMPACT,

    /** A combo or a chain. */
    COMBO,

    /** A milestone reached. */
    MILESTONE,

    /** A level won. */
    WIN,
}

/**
 * One vibration pattern: alternating off/on durations in milliseconds, and one amplitude each.
 *
 * The arrays are the exact arguments of `VibrationEffect.createWaveform`, so an engine never
 * has to reinterpret them. They are always the same length, always even, and always end on a
 * vibration — which is what keeps every pattern a short, single burst rather than a repeat.
 */
class HapticPattern(val timingsMs: LongArray, val amplitudes: IntArray) {

    init {
        require(timingsMs.size == amplitudes.size) { "timings and amplitudes must match" }
        require(timingsMs.size % 2 == 0 && timingsMs.isNotEmpty()) {
            "a pattern must alternate off and on, and end on a vibration"
        }
    }

    val totalMs: Long get() = timingsMs.sum()

    /** The strongest beat, which is what a test compares between levels and events. */
    val peakAmplitude: Int get() = amplitudes.maxOrNull() ?: 0
}

/**
 * The patterns themselves, as data.
 *
 * Pure Kotlin on purpose: this is the one part of the haptic system that can be unit-tested on
 * the JVM, so it holds every decision about shape and strength. [GlassHaptics] only decides
 * whether a device can play them.
 *
 * Three rules are enforced here rather than left to a caller:
 *
 * 1. every event is short — the longest pattern is [MAX_TOTAL_MS], so nothing can become a
 *    sustained buzz;
 * 2. amplitudes scale with the chosen strength but never exceed 255, which is the platform's
 *    own maximum;
 * 3. each event has its own shape, so a shatter, a place and a refusal cannot be mistaken for
 *    one another.
 */
object HapticPatterns {

    /** No pattern may last longer than this: a tap is a tick, not a vibration. */
    const val MAX_TOTAL_MS = 400L

    private const val MAX_AMPLITUDE = 255

    fun forEvent(
        event: HapticEvent,
        strength: HapticStrength,
        /** 0..4 cleared lines, for [HapticEvent.SHATTER] only. */
        intensity: Int = 0,
    ): HapticPattern {
        val lines = intensity.coerceIn(0, 4)
        val timings: LongArray = when (event) {
            HapticEvent.TAP -> longArrayOf(0, 8)
            HapticEvent.SELECT -> longArrayOf(0, 10)
            HapticEvent.PICKUP -> longArrayOf(0, 12)
            HapticEvent.MOVE -> longArrayOf(0, 9)
            HapticEvent.PLACE -> longArrayOf(0, 16)
            HapticEvent.INVALID -> longArrayOf(0, 12, 34, 10)
            HapticEvent.SHATTER -> longArrayOf(0, 16, 30, 10)
            HapticEvent.IMPACT -> longArrayOf(0, 40)
            HapticEvent.COMBO -> longArrayOf(0, 20, 36, 14)
            HapticEvent.MILESTONE -> longArrayOf(0, 16, 46, 18, 46, 22)
            HapticEvent.WIN -> longArrayOf(0, 22, 60, 34, 60, 26)
        }
        val amplitudes: IntArray = when (event) {
            HapticEvent.TAP -> intArrayOf(0, 42)
            HapticEvent.SELECT -> intArrayOf(0, 52)
            HapticEvent.PICKUP -> intArrayOf(0, 66)
            HapticEvent.MOVE -> intArrayOf(0, 48)
            HapticEvent.PLACE -> intArrayOf(0, 104)
            HapticEvent.INVALID -> intArrayOf(0, 140, 0, 80)
            HapticEvent.SHATTER -> intArrayOf(0, 130 + lines * 10, 0, 70)
            HapticEvent.IMPACT -> intArrayOf(0, 210)
            HapticEvent.COMBO -> intArrayOf(0, 160, 0, 100)
            HapticEvent.MILESTONE -> intArrayOf(0, 140, 0, 160, 0, 180)
            HapticEvent.WIN -> intArrayOf(0, 150, 0, 180, 0, 200)
        }
        return HapticPattern(timings, scale(amplitudes, strength))
    }

    /**
     * The celebration, one beat longer per tier: a reward may be felt, never shaken.
     */
    fun celebrate(tier: Int, strength: HapticStrength): HapticPattern {
        val timings: LongArray = when (tier.coerceIn(1, 4)) {
            1 -> longArrayOf(0, 18)
            2 -> longArrayOf(0, 22, 46, 18)
            3 -> longArrayOf(0, 20, 52, 24)
            else -> longArrayOf(0, 18, 46, 18, 46, 24)
        }
        val amplitudes: IntArray = when (tier.coerceIn(1, 4)) {
            1 -> intArrayOf(0, 90)
            2 -> intArrayOf(0, 110, 0, 80)
            3 -> intArrayOf(0, 130, 0, 150)
            else -> intArrayOf(0, 140, 0, 170, 0, 200)
        }
        return HapticPattern(timings, scale(amplitudes, strength))
    }

    private fun scale(amplitudes: IntArray, strength: HapticStrength): IntArray =
        IntArray(amplitudes.size) { index ->
            val base = amplitudes[index]
            if (base <= 0) 0 else (base * strength.gain).toInt().coerceIn(1, MAX_AMPLITUDE)
        }
}
