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

enum class ClubSound {
    TAP,
    SWISH,
    SUCCESS,
    WHISTLE,
    GOAL
}

class ClubSoundEngine(initialEnabled: Boolean = true) {
    @Volatile
    var enabled: Boolean = initialEnabled

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050

    fun play(sound: ClubSound, force: Boolean = false) {
        if (!enabled && !force) return
        scope.launch {
            runCatching {
                val pcm = when (sound) {
                    ClubSound.TAP -> synthesizeTap()
                    ClubSound.SWISH -> synthesizeSwish()
                    ClubSound.SUCCESS -> synthesizeChime(listOf(587.33, 880.0), 0.11, 0.25)
                    ClubSound.WHISTLE -> synthesizeRefereeWhistle()
                    ClubSound.GOAL -> synthesizeGoalFanfare()
                }
                playPcm(pcm)
            }
        }
    }

    private fun synthesizeTap(): ShortArray {
        val durationSec = 0.045
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val freq = 920.0 - (t / durationSec) * 420.0
            val env = exp(-t * 85.0)
            out[i] = (sin(2.0 * PI * freq * t) * env * 0.28 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthesizeSwish(): ShortArray {
        val durationSec = 0.09
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val freq = 360.0 + (t / durationSec) * 440.0
            val env = sin(PI * (t / durationSec))
            out[i] = (sin(2.0 * PI * freq * t) * env * 0.22 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthesizeChime(freqs: List<Double>, noteSec: Double, gain: Double): ShortArray {
        val noteSamples = (sampleRate * noteSec).toInt()
        val out = ShortArray(noteSamples * freqs.size)
        freqs.forEachIndexed { idx, freq ->
            for (i in 0 until noteSamples) {
                val t = i.toDouble() / sampleRate
                val attack = (t / 0.01).coerceIn(0.0, 1.0)
                val decay = exp(-t * 14.0)
                val sample = (sin(2.0 * PI * freq * t) + 0.3 * sin(4.0 * PI * freq * t)) * attack * decay * gain
                out[idx * noteSamples + i] = (sample * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        return out
    }

    private fun synthesizeRefereeWhistle(): ShortArray {
        val durationSec = 0.42
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var phase1 = 0.0
        var phase2 = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val trill = sin(2.0 * PI * 36.0 * t)
            val f1 = 2780.0 + trill * 140.0
            val f2 = 3090.0 - trill * 110.0
            phase1 += 2.0 * PI * f1 / sampleRate
            phase2 += 2.0 * PI * f2 / sampleRate

            val attack = (t / 0.025).coerceIn(0.0, 1.0)
            val release = ((durationSec - t) / 0.05).coerceIn(0.0, 1.0)
            val peaMod = 0.78 + 0.22 * trill
            val raw = (0.62 * sin(phase1) + 0.38 * sin(phase2)) * attack * release * peaMod * 0.34
            out[i] = (raw * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthesizeGoalFanfare(): ShortArray {
        // Energetic ascending C5-E5-G5-C6 stadium chord chime
        return synthesizeChime(listOf(523.25, 659.25, 783.99, 1046.50), 0.11, 0.28)
    }

    private fun playPcm(pcm: ShortArray) {
        if (pcm.isEmpty()) return
        val bufferBytes = pcm.size * 2
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(bufferBytes)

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
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            val durationMs = (pcm.size * 1000L / sampleRate) + 40L
            Thread.sleep(durationMs)
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }
}
