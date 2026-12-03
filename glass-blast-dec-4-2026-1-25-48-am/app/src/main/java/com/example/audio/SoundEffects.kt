package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundEffects {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  fun playPickup(enabled: Boolean) {
    if (!enabled) return
    playCrystalTone(freqStart = 580.0, freqEnd = 740.0, durationMs = 55)
  }

  fun playPlace(enabled: Boolean) {
    if (!enabled) return
    playCrystalTone(freqStart = 420.0, freqEnd = 520.0, durationMs = 75)
  }

  fun playClear(enabled: Boolean, combo: Int) {
    if (!enabled) return
    val baseFreq = 523.25 * (1.0 + ((combo - 1).coerceAtMost(6) * 0.12))
    scope.launch {
      playPcmChime(baseFreq, 130)
      playPcmChime(baseFreq * 1.25, 160)
    }
  }

  fun playUndo(enabled: Boolean) {
    if (!enabled) return
    playCrystalTone(freqStart = 540.0, freqEnd = 380.0, durationMs = 70)
  }

  fun playInvalid(enabled: Boolean) {
    if (!enabled) return
    playCrystalTone(freqStart = 210.0, freqEnd = 165.0, durationMs = 90)
  }

  fun playVictory(enabled: Boolean) {
    if (!enabled) return
    scope.launch {
      playPcmChime(523.25, 110)
      playPcmChime(659.25, 110)
      playPcmChime(783.99, 130)
      playPcmChime(1046.50, 220)
    }
  }

  private fun playCrystalTone(freqStart: Double, freqEnd: Double, durationMs: Int) {
    scope.launch {
      runCatching {
        val sampleRate = 22050
        val count = (sampleRate * durationMs / 1000).coerceAtLeast(1)
        val buffer = ShortArray(count)
        for (i in 0 until count) {
          val t = i.toDouble() / sampleRate
          val progress = i.toDouble() / count
          val freq = freqStart + (freqEnd - freqStart) * progress
          val envelope = exp(-progress * 5.2)
          val sample = (sin(2.0 * PI * freq * t) + 0.35 * sin(4.0 * PI * freq * t)) * envelope
          buffer[i] = (sample * 0.32 * Short.MAX_VALUE).toInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        writeBuffer(buffer, sampleRate)
      }
    }
  }

  private fun playPcmChime(freq: Double, durationMs: Int) {
    runCatching {
      val sampleRate = 22050
      val count = (sampleRate * durationMs / 1000).coerceAtLeast(1)
      val buffer = ShortArray(count)
      for (i in 0 until count) {
        val t = i.toDouble() / sampleRate
        val progress = i.toDouble() / count
        val envelope = exp(-progress * 4.5)
        val sample = (sin(2.0 * PI * freq * t) + 0.25 * sin(6.0 * PI * freq * t)) * envelope
        buffer[i] = (sample * 0.30 * Short.MAX_VALUE).toInt()
          .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
      }
      writeBuffer(buffer, sampleRate)
    }
  }

  private fun writeBuffer(buffer: ShortArray, sampleRate: Int) {
    val byteSize = buffer.size * 2
    val track = AudioTrack.Builder()
      .setAudioAttributes(
        AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_GAME)
          .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
          .build(),
      )
      .setAudioFormat(
        AudioFormat.Builder()
          .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
          .setSampleRate(sampleRate)
          .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
          .build(),
      )
      .setBufferSizeInBytes(byteSize.coerceAtLeast(AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)))
      .setTransferMode(AudioTrack.MODE_STATIC)
      .build()
    try {
      track.write(buffer, 0, buffer.size)
      track.play()
      Thread.sleep((buffer.size * 1000L / sampleRate) + 20L)
    } finally {
      runCatching { track.stop() }
      track.release()
    }
  }
}
