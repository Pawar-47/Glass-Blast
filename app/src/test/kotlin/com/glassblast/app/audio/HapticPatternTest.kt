package com.glassblast.app.audio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The haptic patterns are data, so they are tested on the JVM.
 *
 * These tests are the whole of the haptic verification that does not need a device: they
 * check the rules a vibration has to obey (short, even, within range, one pattern per event,
 * monotonic strength) rather than what a device does with them.
 */
class HapticPatternTest {

    @Test
    fun everyPatternIsShortEvenAndInRange() {
        for (event in HapticEvent.entries) {
            for (strength in HapticStrength.entries) {
                val pattern = HapticPatterns.forEvent(event, strength, intensity = 2)
                assertTrue(
                    pattern.timingsMs.size % 2 == 0,
                    "$event at $strength must alternate off and on",
                )
                assertEquals(
                    pattern.timingsMs.size,
                    pattern.amplitudes.size,
                    "$event at $strength must pair every duration with one amplitude",
                )
                assertTrue(
                    pattern.totalMs <= HapticPatterns.MAX_TOTAL_MS,
                    "$event at $strength is ${pattern.totalMs}ms, over the ${HapticPatterns.MAX_TOTAL_MS}ms ceiling",
                )
                assertTrue(
                    pattern.amplitudes.all { it in 0..255 },
                    "$event at $strength leaves the 0..255 amplitude range",
                )
                assertTrue(pattern.amplitudes.any { it > 0 }, "$event must actually be felt")
            }
        }
    }

    @Test
    fun strengthScalesEveryEventWithoutChangingItsShape() {
        for (event in HapticEvent.entries) {
            val light = HapticPatterns.forEvent(event, HapticStrength.LIGHT)
            val medium = HapticPatterns.forEvent(event, HapticStrength.MEDIUM)
            val strong = HapticPatterns.forEvent(event, HapticStrength.STRONG)
            val veryStrong = HapticPatterns.forEvent(event, HapticStrength.VERY_STRONG)

            assertTrue(medium.peakAmplitude >= light.peakAmplitude, "$event: medium over light")
            assertTrue(strong.peakAmplitude >= medium.peakAmplitude, "$event: strong over medium")
            assertTrue(veryStrong.peakAmplitude >= strong.peakAmplitude, "$event: very strong over strong")

            // Strength is amplitude only: the rhythm of an event never changes with it.
            assertEquals(light.timingsMs.toList(), strong.timingsMs.toList())
            assertEquals(light.timingsMs.toList(), veryStrong.timingsMs.toList())
        }
    }

    @Test
    fun everyEventHasItsOwnPattern() {
        val signatures = HapticEvent.entries.map { event ->
            val pattern = HapticPatterns.forEvent(event, HapticStrength.STRONG)
            pattern.timingsMs.joinToString(",") + ":" + pattern.amplitudes.joinToString(",")
        }
        assertEquals(
            signatures.size,
            signatures.toSet().size,
            "two events share one pattern, so they cannot be told apart by feel",
        )
    }

    @Test
    fun theEventsAreOrderedByWeight() {
        val strong = HapticStrength.STRONG
        val tap = HapticPatterns.forEvent(HapticEvent.TAP, strong)
        val select = HapticPatterns.forEvent(HapticEvent.SELECT, strong)
        val pickup = HapticPatterns.forEvent(HapticEvent.PICKUP, strong)
        val place = HapticPatterns.forEvent(HapticEvent.PLACE, strong)
        val shatter = HapticPatterns.forEvent(HapticEvent.SHATTER, strong, intensity = 1)
        val impact = HapticPatterns.forEvent(HapticEvent.IMPACT, strong)

        assertTrue(tap.peakAmplitude < select.peakAmplitude)
        assertTrue(select.peakAmplitude < pickup.peakAmplitude)
        assertTrue(pickup.peakAmplitude < place.peakAmplitude)
        assertTrue(place.peakAmplitude < shatter.peakAmplitude)
        assertTrue(shatter.peakAmplitude < impact.peakAmplitude)
    }

    @Test
    fun aRefusalIsADoubleKnockAndAPlaceIsOneBeat() {
        val strong = HapticStrength.STRONG
        val invalid = HapticPatterns.forEvent(HapticEvent.INVALID, strong)
        val place = HapticPatterns.forEvent(HapticEvent.PLACE, strong)

        assertEquals(2, invalid.amplitudes.count { it > 0 })
        assertEquals(1, place.amplitudes.count { it > 0 })
    }

    @Test
    fun aBiggerClearBreaksHarderButNeverLonger() {
        val single = HapticPatterns.forEvent(HapticEvent.SHATTER, HapticStrength.STRONG, 1)
        val four = HapticPatterns.forEvent(HapticEvent.SHATTER, HapticStrength.STRONG, 4)
        val clamped = HapticPatterns.forEvent(HapticEvent.SHATTER, HapticStrength.STRONG, 99)

        assertTrue(four.peakAmplitude > single.peakAmplitude)
        assertEquals(single.totalMs, four.totalMs)
        assertEquals(four.amplitudes.toList(), clamped.amplitudes.toList())
    }

    @Test
    fun celebrationsGrowWithTheTierAndAreClamped() {
        var previousTotal = 0L
        for (tier in 1..4) {
            val pattern = HapticPatterns.celebrate(tier, HapticStrength.MEDIUM)
            assertTrue(pattern.timingsMs.size % 2 == 0)
            assertTrue(pattern.totalMs <= HapticPatterns.MAX_TOTAL_MS)
            assertTrue(pattern.totalMs > previousTotal, "tier $tier must be longer than the one before")
            previousTotal = pattern.totalMs
        }
        assertEquals(
            HapticPatterns.celebrate(1, HapticStrength.MEDIUM).totalMs,
            HapticPatterns.celebrate(0, HapticStrength.MEDIUM).totalMs,
        )
        assertEquals(
            HapticPatterns.celebrate(4, HapticStrength.MEDIUM).totalMs,
            HapticPatterns.celebrate(99, HapticStrength.MEDIUM).totalMs,
        )
    }

    @Test
    fun aStoredIndexFallsBackToMedium() {
        assertEquals(HapticStrength.LIGHT, HapticStrength.fromIndex(0))
        assertEquals(HapticStrength.MEDIUM, HapticStrength.fromIndex(1))
        assertEquals(HapticStrength.STRONG, HapticStrength.fromIndex(2))
        assertEquals(HapticStrength.VERY_STRONG, HapticStrength.fromIndex(3))
        assertEquals(HapticStrength.MEDIUM, HapticStrength.fromIndex(-1))
        assertEquals(HapticStrength.MEDIUM, HapticStrength.fromIndex(99))
    }
}
