package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class UiSoundEngine(private val context: Context) {

    @Volatile
    var isEnabled: Boolean = true

    private val sampleRate = 24000
    private val tapPcm: ShortArray by lazy { generateSineClick(freqStart = 1280.0, freqEnd = 680.0, durationMs = 16, amplitude = 0.20) }
    private val toggleOnPcm: ShortArray by lazy { generateSineClick(freqStart = 740.0, freqEnd = 1120.0, durationMs = 28, amplitude = 0.22) }
    private val toggleOffPcm: ShortArray by lazy { generateSineClick(freqStart = 960.0, freqEnd = 580.0, durationMs = 28, amplitude = 0.20) }
    private val chimePcm: ShortArray by lazy { generateDualChime() }

    fun playClick() {
        if (!isEnabled) return
        playBuffer(tapPcm)
    }

    fun playToggle(on: Boolean) {
        if (!isEnabled) return
        playBuffer(if (on) toggleOnPcm else toggleOffPcm)
    }

    fun playChime() {
        if (!isEnabled) return
        playBuffer(chimePcm)
    }

    private fun playBuffer(pcm: ShortArray) {
        try {
            val bufferBytes = pcm.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(bufferBytes)
                .build()

            track.write(pcm, 0, pcm.size)
            track.setNotificationMarkerPosition(pcm.size)
            track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
                override fun onMarkerReached(t: AudioTrack) {
                    runCatching {
                        t.stop()
                        t.release()
                    }
                }

                override fun onPeriodicNotification(t: AudioTrack) = Unit
            })
            track.play()
        } catch (_: Exception) {
            // Audio device unavailable in headless/test environment
        }
    }

    private fun generateSineClick(
        freqStart: Double,
        freqEnd: Double,
        durationMs: Int,
        amplitude: Double
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = freqStart + (freqEnd - freqStart) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = sin(PI * t) * exp(-4.2 * t)
            val sample = (sin(phase) * env * amplitude * Short.MAX_VALUE).toInt()
            out[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun generateDualChime(): ShortArray {
        val count = (sampleRate * 95) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val env = exp(-5.0 * t) * sin(PI * t.coerceAtMost(0.5) * 2.0)
            val s1 = sin(2.0 * PI * 880.0 * i / sampleRate)
            val s2 = sin(2.0 * PI * 1318.5 * i / sampleRate) * 0.65
            val sample = ((s1 + s2) * 0.5 * env * 0.24 * Short.MAX_VALUE).toInt()
            out[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }
}
