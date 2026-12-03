package com.glassblast.engine.rng

/**
 * A small, fast, fully reproducible generator (SplitMix64).
 *
 * The whole RNG state is one [ULong], so a game save records 8 bytes and resumes the exact
 * same piece sequence. Every random decision in the engine — piece shapes, colours,
 * special material placement — draws from a stream of these, which is what makes the
 * Daily Challenge identical for every player and what makes the generator tests
 * deterministic.
 */
class Rng private constructor(private var state: ULong) {

    /** Raw state, for saving. */
    val stateValue: Long get() = state.toLong()

    fun nextLong(): Long {
        state += GAMMA
        var z = state
        z = (z xor (z shr 30)) * MIX_A
        z = (z xor (z shr 27)) * MIX_B
        return (z xor (z shr 31)).toLong()
    }

    /** Uniform in `0 until bound`. Returns 0 for a bound of 1 or less. */
    fun nextInt(bound: Int): Int {
        if (bound <= 1) return 0
        val positive = (nextLong() ushr 1)
        return (positive % bound.toLong()).toInt()
    }

    /** Uniform in `0f until 1f`. */
    fun nextFloat(): Float {
        val bits = (nextLong() ushr 40).toInt()
        return bits.toFloat() / (1 shl 24).toFloat()
    }

    fun chance(probability: Float): Boolean = nextFloat() < probability

    fun <T> pick(items: List<T>): T {
        require(items.isNotEmpty()) { "Cannot pick from an empty list" }
        return items[nextInt(items.size)]
    }

    fun copy(): Rng = Rng(state)

    companion object {
        private const val GAMMA: ULong = 0x9E3779B97F4A7C15uL
        private const val MIX_A: ULong = 0xBF58476D1CE4E5B9uL
        private const val MIX_B: ULong = 0x94D049BB133111EBuL

        fun of(seed: Long): Rng = Rng(seed.toULong())

        fun fromState(state: Long): Rng = Rng(state.toULong())
    }
}

/**
 * Mixes several values into a well-distributed seed. Used for daily seeds and for
 * deriving independent streams (pieces, colours) that must not correlate.
 */
fun mixSeed(vararg values: Long): Long {
    var acc = 0x243F6A8885A308D3uL
    for (value in values) {
        acc = acc xor value.toULong()
        acc = (acc xor (acc shr 30)) * 0xBF58476D1CE4E5B9uL
        acc = (acc xor (acc shr 27)) * 0x94D049BB133111EBuL
        acc = acc xor (acc shr 31)
    }
    return acc.toLong()
}
