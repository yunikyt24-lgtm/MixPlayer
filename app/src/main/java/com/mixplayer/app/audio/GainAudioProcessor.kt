package com.mixplayer.app.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.tanh

/**
 * Software PCM gain processor with smooth soft-clipping limiter.
 * Works across speakers, wired headsets, and Bluetooth regardless of device LoudnessEnhancer HAL quirks.
 */
@UnstableApi
class GainAudioProcessor : BaseAudioProcessor() {

    @Volatile
    var boostPercent: Int = 100
        set(value) {
            field = value.coerceIn(100, 200)
        }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT &&
            inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT
        ) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val order = inputBuffer.order()
        val out = replaceOutputBuffer(remaining)
        out.order(order)

        val gain = gainFactorForPercent(boostPercent)
        if (gain <= 1.001f) {
            out.put(inputBuffer)
            out.flip()
            return
        }

        when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT -> {
                while (inputBuffer.remaining() >= 2) {
                    val sample = inputBuffer.short
                    val scaled = (sample / 32768f) * gain
                    val limited = softLimitSample(scaled)
                    val pcm = (limited * 32767f).roundToInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    out.putShort(pcm.toShort())
                }
            }

            C.ENCODING_PCM_FLOAT -> {
                while (inputBuffer.remaining() >= 4) {
                    val sample = inputBuffer.float
                    out.putFloat(softLimitSample(sample * gain))
                }
            }
        }

        if (inputBuffer.hasRemaining()) {
            out.put(inputBuffer)
        }
        out.flip()
    }

    companion object {
        fun gainFactorForPercent(percent: Int): Float {
            val clamped = percent.coerceIn(100, 200)
            // Maps 100% -> 1.0x (0 dB), 150% -> 2.75x (~+8.8 dB), 200% -> 4.5x (~+13 dB)
            return 1.0f + ((clamped - 100) / 100f) * 3.5f
        }

        fun softLimitSample(x: Float): Float {
            val ax = abs(x)
            if (ax <= 0.7f) return x
            val excess = (ax - 0.7f) / 0.3f
            val compressed = 0.7f + 0.295f * tanh(excess.toDouble()).toFloat()
            return if (x >= 0f) compressed else -compressed
        }
    }
}
