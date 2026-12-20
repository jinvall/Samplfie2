package com.example.audio

import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeckMemorySafetyTest {

    @Test
    fun readDurationSecondsMatchesWrittenStereoWavHeader() {
        val sr = 48000
        val frames = sr * 3 // 3 seconds stereo
        val samples = FloatArray(frames * 2) { i ->
            sin(2.0 * PI * 440.0 * (i / 2) / sr).toFloat() * 0.5f
        }
        val buf = AudioBuffer(samples, sr, channels = 2, name = "THREE_SEC", sampleFormat = AudioSampleFormat.PCM_16)
        val tmp = File.createTempFile("samplfie_dur_test_", ".wav")
        try {
            WavCodec.writeWav(buf, tmp, AudioSampleFormat.PCM_16)
            val dur = WavCodec.readDurationSeconds(tmp)
            assertNotNull(dur)
            assertEquals(3.0f, dur!!, 0.01f)

            val roundTrip = WavCodec.readWav(tmp)
            assertEquals(frames, roundTrip.frameCount)
            assertEquals(2, roundTrip.channels)
            assertEquals(sr, roundTrip.sampleRate)
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun readMonoWindowAndAnalyzersWorkWithoutFullMonoCopy() {
        val sr = 44100
        val frames = sr * 2
        val samples = FloatArray(frames * 2)
        for (f in 0 until frames) {
            val s = (sin(2.0 * PI * 220.0 * f / sr) * 0.6).toFloat()
            samples[f * 2] = s
            samples[f * 2 + 1] = -s // out of phase cancel check
        }
        val stereo = AudioBuffer(samples, sr, channels = 2, name = "PHASE_TEST")

        val win = stereo.readMonoWindow(startFrame = 1000, count = 4096)
        assertEquals(4096, win.size)
        assertTrue(win.all { abs(it) < 1e-5f })

        val peaks = AudioAnalyzer.computeWaveformPeaks(stereo, 140)
        assertEquals(140, peaks.minPeaks.size)
        assertEquals(140, peaks.maxPeaks.size)
        assertEquals(140, peaks.rmsPeaks.size)

        val spectrum = AudioAnalyzer.computeSpectrumBands(stereo, frames / 2, 512, 32)
        assertEquals(32, spectrum.size)

        val spec = SpectrogramAnalyzer.compute(stereo, maxFrames = 64, freqBins = 32)
        assertEquals(64, spec.frames)
        assertEquals(32, spec.bins)
    }

    @Test
    fun stridedPeakComputationHandlesLargeStereoBufferQuickly() {
        val sr = 48000
        val frames = sr * 15 // 15s stereo = 1.44M floats
        val samples = FloatArray(frames * 2) { i ->
            if (i % 1000 == 0) 0.8f else 0.1f
        }
        val big = AudioBuffer(samples, sr, channels = 2, name = "BIG_BUF")
        val peaks = AudioAnalyzer.computeWaveformPeaks(big, 140)
        assertEquals(140, peaks.maxPeaks.size)
        assertTrue(peaks.maxPeaks.all { it in 0f..1f })
        assertTrue(peaks.rmsPeaks.all { it in 0f..1f })
    }
}
