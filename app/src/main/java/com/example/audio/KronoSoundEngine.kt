package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class KronoSfx {
    TAP,
    PRIORITY_A,
    PRIORITY_B,
    PRIORITY_C,
    PRIORITY_D,
    PRIORITY_E,
    DEADLINE_SHIFT,
    COMPLETE,
    WELCOME
}

class KronoSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 44100

    @Volatile
    var enabled: Boolean = true

    private val buffers: Map<KronoSfx, ShortArray> by lazy {
        mapOf(
            KronoSfx.TAP to synthChirp(startHz = 1050.0, endHz = 620.0, durationMs = 38, gain = 0.28),
            KronoSfx.PRIORITY_A to synthHarmonic(baseHz = 880.0, durationMs = 75, gain = 0.30),
            KronoSfx.PRIORITY_B to synthHarmonic(baseHz = 740.0, durationMs = 75, gain = 0.28),
            KronoSfx.PRIORITY_C to synthHarmonic(baseHz = 659.25, durationMs = 75, gain = 0.26),
            KronoSfx.PRIORITY_D to synthHarmonic(baseHz = 587.33, durationMs = 75, gain = 0.25),
            KronoSfx.PRIORITY_E to synthHarmonic(baseHz = 493.88, durationMs = 75, gain = 0.24),
            KronoSfx.DEADLINE_SHIFT to synthChirp(startHz = 540.0, endHz = 960.0, durationMs = 62, gain = 0.26),
            KronoSfx.COMPLETE to synthChord(freqs = doubleArrayOf(523.25, 659.25, 783.99, 1046.5), durationMs = 240, gain = 0.28),
            KronoSfx.WELCOME to synthChord(freqs = doubleArrayOf(440.0, 554.37, 659.25), durationMs = 280, gain = 0.20)
        )
    }

    fun play(sfx: KronoSfx) {
        if (!enabled) return
        scope.launch {
            playBufferSafe(buffers[sfx] ?: return@launch)
        }
    }

    fun playPriority(priorityCode: String) {
        val sfx = when (priorityCode.uppercase()) {
            "A" -> KronoSfx.PRIORITY_A
            "B" -> KronoSfx.PRIORITY_B
            "C" -> KronoSfx.PRIORITY_C
            "D" -> KronoSfx.PRIORITY_D
            else -> KronoSfx.PRIORITY_E
        }
        play(sfx)
    }

    private fun playBufferSafe(samples: ShortArray) {
        var track: AudioTrack? = null
        try {
            val byteSize = samples.size * 2
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setSampleRate(sampleRate)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            track = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(byteSize)
                .build()
            if (track.state != AudioTrack.STATE_INITIALIZED) {
                track.release()
                return
            }
            track.write(samples, 0, samples.size)
            track.play()
            val sleepMs = (samples.size * 1000L / sampleRate) + 30L
            Thread.sleep(sleepMs)
        } catch (t: Throwable) {
            Log.d("KronoSoundEngine", "Audio playback skipped: ${t.message}")
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun synthChirp(startHz: Double, endHz: Double, durationMs: Int, gain: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val attack = (i / (sampleRate * 0.004)).coerceAtMost(1.0)
            val decay = exp(-6.5 * t)
            val sample = sin(phase) * attack * decay * gain
            out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthHarmonic(baseHz: Double, durationMs: Int, gain: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val sec = i.toDouble() / sampleRate
            val attack = (i / (sampleRate * 0.005)).coerceAtMost(1.0)
            val decay = exp(-7.0 * t)
            val wave = 0.72 * sin(2.0 * PI * baseHz * sec) + 0.28 * sin(2.0 * PI * (baseHz * 2.0) * sec)
            val sample = wave * attack * decay * gain
            out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthChord(freqs: DoubleArray, durationMs: Int, gain: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val sec = i.toDouble() / sampleRate
            var sum = 0.0
            for (idx in freqs.indices) {
                val staggerStart = idx * 0.09
                if (t >= staggerStart) {
                    val localT = (t - staggerStart) / (1.0 - staggerStart)
                    val attack = (localT * 12.0).coerceAtMost(1.0)
                    val decay = exp(-4.8 * localT)
                    sum += sin(2.0 * PI * freqs[idx] * sec) * attack * decay
                }
            }
            val sample = (sum / freqs.size) * gain
            out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }
}
