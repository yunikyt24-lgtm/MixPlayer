package com.mixplayer.app.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

@OptIn(UnstableApi::class)
class GainAudioProcessorTest {

    @Test
    fun gainFactorForPercent_mapsAndClampsCorrectly() {
        assertEquals(1.0f, GainAudioProcessor.gainFactorForPercent(100), 0.001f)
        assertEquals(2.75f, GainAudioProcessor.gainFactorForPercent(150), 0.001f)
        assertEquals(4.5f, GainAudioProcessor.gainFactorForPercent(200), 0.001f)
        assertEquals(1.0f, GainAudioProcessor.gainFactorForPercent(50), 0.001f)
        assertEquals(4.5f, GainAudioProcessor.gainFactorForPercent(300), 0.001f)
    }

    @Test
    fun softLimitSample_preservesQuietAndLimitsPeaks() {
        assertEquals(0.4f, GainAudioProcessor.softLimitSample(0.4f), 0.0001f)
        val highPositive = GainAudioProcessor.softLimitSample(4.0f)
        assertTrue(highPositive in 0.7f..1.0f)
        val highNegative = GainAudioProcessor.softLimitSample(-4.0f)
        assertTrue(highNegative in -1.0f..-0.7f)
    }

    @Test
    fun queueInput_scalesPcm16SamplesWhenBoosted() {
        val processor = GainAudioProcessor().apply { boostPercent = 200 }
        processor.configure(AudioProcessor.AudioFormat(44100, 1, C.ENCODING_PCM_16BIT))
        processor.flush()

        val input = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder())
        input.putShort(2000)
        input.putShort(-2000)
        input.flip()

        processor.queueInput(input)
        val out = processor.output

        assertEquals(4, out.remaining())
        val first = out.short
        val second = out.short
        assertTrue("Expected boosted positive sample > 7000, got $first", first > 7000)
        assertTrue("Expected boosted negative sample < -7000, got $second", second < -7000)
    }
}
