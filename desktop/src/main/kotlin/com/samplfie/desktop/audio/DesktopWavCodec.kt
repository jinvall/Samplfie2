package com.samplfie.desktop.audio

import com.samplfie.desktop.model.DesktopAudioBuffer
import com.samplfie.desktop.model.DesktopSampleFormat
import de.sciss.jump3r.Main
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

/**
 * Multi-format RIFF/WAVE PCM (8/16/24/32) & IEEE Float (32/64) reader/writer + LAME MP3 exporter.
 */
object DesktopWavCodec {

    fun floatToPcm16Bytes(samples: FloatArray): ByteArray {
        val out = ByteArray(samples.size * 2)
        val bb = ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) {
            val clamped = s.coerceIn(-1f, 1f)
            val v = (clamped * 32767f).roundToInt().coerceIn(-32768, 32767).toShort()
            bb.putShort(v)
        }
        return out
    }

    fun pcm16BytesToFloats(bytes: ByteArray, length: Int = bytes.size): FloatArray {
        val count = length / 2
        val bb = ByteBuffer.wrap(bytes, 0, count * 2).order(ByteOrder.LITTLE_ENDIAN)
        return FloatArray(count) { (bb.short.toFloat() / 32768f).coerceIn(-1f, 1f) }
    }

    fun encodeSamplesToPayload(
        samples: FloatArray,
        targetFormat: DesktopSampleFormat,
        dither: Boolean = false
    ): ByteArray {
        val src = if (dither && !targetFormat.isFloat) {
            DesktopSampleFormat.quantizeSamples(samples, targetFormat, dither = true)
        } else {
            samples
        }
        return when (targetFormat) {
            DesktopSampleFormat.PCM_8 -> ByteArray(src.size) { i ->
                ((src[i].coerceIn(-1f, 1f) * 127f).roundToInt() + 128).coerceIn(0, 255).toByte()
            }
            DesktopSampleFormat.PCM_16 -> floatToPcm16Bytes(src)
            DesktopSampleFormat.PCM_24 -> {
                val out = ByteArray(src.size * 3)
                for (i in src.indices) {
                    val v = (src[i].coerceIn(-1f, 1f).toDouble() * 8388607.0).roundToInt().coerceIn(-8388608, 8388607)
                    val base = i * 3
                    out[base] = (v and 0xFF).toByte()
                    out[base + 1] = ((v ushr 8) and 0xFF).toByte()
                    out[base + 2] = ((v ushr 16) and 0xFF).toByte()
                }
                out
            }
            DesktopSampleFormat.PCM_32 -> {
                val out = ByteArray(src.size * 4)
                val bb = ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN)
                for (s in src) {
                    val v = (s.coerceIn(-1f, 1f).toDouble() * 2147483647.0).toLong().coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()
                    bb.putInt(v)
                }
                out
            }
            DesktopSampleFormat.FLOAT_32 -> {
                val out = ByteArray(src.size * 4)
                val bb = ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN)
                for (s in src) bb.putFloat(s.coerceIn(-1f, 1f))
                out
            }
            DesktopSampleFormat.FLOAT_64 -> {
                val out = ByteArray(src.size * 8)
                val bb = ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN)
                for (s in src) bb.putDouble(s.coerceIn(-1f, 1f).toDouble())
                out
            }
        }
    }

    fun decodePayloadToFloats(
        bytes: ByteArray,
        offset: Int,
        length: Int,
        format: DesktopSampleFormat
    ): FloatArray {
        val safeLen = length.coerceIn(0, bytes.size - offset)
        val bb = ByteBuffer.wrap(bytes, offset, safeLen).order(ByteOrder.LITTLE_ENDIAN)
        return when (format) {
            DesktopSampleFormat.PCM_8 -> FloatArray(safeLen) { i ->
                val unsigned = bytes[offset + i].toInt() and 0xFF
                ((unsigned - 128) / 128f).coerceIn(-1f, 1f)
            }
            DesktopSampleFormat.PCM_16 -> FloatArray(safeLen / 2) {
                (bb.short.toFloat() / 32768f).coerceIn(-1f, 1f)
            }
            DesktopSampleFormat.PCM_24 -> {
                val count = safeLen / 3
                FloatArray(count) { i ->
                    val b = offset + i * 3
                    var v = (bytes[b].toInt() and 0xFF) or
                        ((bytes[b + 1].toInt() and 0xFF) shl 8) or
                        ((bytes[b + 2].toInt() and 0xFF) shl 16)
                    if ((v and 0x800000) != 0) v = v or -0x1000000
                    (v.toDouble() / 8388608.0).toFloat().coerceIn(-1f, 1f)
                }
            }
            DesktopSampleFormat.PCM_32 -> FloatArray(safeLen / 4) {
                (bb.int.toDouble() / 2147483648.0).toFloat().coerceIn(-1f, 1f)
            }
            DesktopSampleFormat.FLOAT_32 -> FloatArray(safeLen / 4) {
                val f = bb.float
                if (f.isFinite()) f.coerceIn(-1f, 1f) else 0f
            }
            DesktopSampleFormat.FLOAT_64 -> FloatArray(safeLen / 8) {
                val d = bb.double
                if (d.isFinite()) d.toFloat().coerceIn(-1f, 1f) else 0f
            }
        }
    }

    fun encodeToBytes(
        buffer: DesktopAudioBuffer,
        targetFormat: DesktopSampleFormat = buffer.sampleFormat,
        dither: Boolean = false
    ): ByteArray {
        val payload = encodeSamplesToPayload(buffer.samples, targetFormat, dither)
        val dataLen = payload.size
        val bps = targetFormat.bytesPerSample
        val byteRate = buffer.sampleRate * buffer.channels * bps
        val blockAlign = buffer.channels * bps
        val out = ByteArrayOutputStream(44 + dataLen)
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(36 + dataLen)
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16)
        header.putShort(targetFormat.wavFormatCode.toShort())
        header.putShort(buffer.channels.toShort())
        header.putInt(buffer.sampleRate)
        header.putInt(byteRate)
        header.putShort(blockAlign.toShort())
        header.putShort(targetFormat.bitsPerSample.toShort())
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(dataLen)
        out.write(header.array())
        out.write(payload)
        return out.toByteArray()
    }

    fun writeWav(
        buffer: DesktopAudioBuffer,
        file: File,
        targetFormat: DesktopSampleFormat = buffer.sampleFormat,
        dither: Boolean = false
    ) {
        file.parentFile?.mkdirs()
        file.writeBytes(encodeToBytes(buffer, targetFormat, dither))
    }

    fun readWav(file: File): DesktopAudioBuffer = readWav(file.readBytes(), file.nameWithoutExtension)

    fun readWav(bytes: ByteArray, name: String = "WAV"): DesktopAudioBuffer {
        require(bytes.size >= 44) { "WAV file too small (${bytes.size} bytes)" }
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val riff = ByteArray(4).also { bb.get(it) }.toString(Charsets.US_ASCII)
        bb.int // chunk size
        val wave = ByteArray(4).also { bb.get(it) }.toString(Charsets.US_ASCII)
        require(riff == "RIFF" && wave == "WAVE") { "Unsupported audio container (expected RIFF/WAVE)" }

        var formatTag = 1
        var sampleRate = 44100
        var channels = 1
        var bitsPerSample = 16
        var validBits = 0
        var subFormatCode = 0
        var dataOffset = -1
        var dataSize = 0

        while (bb.remaining() >= 8) {
            val id = ByteArray(4).also { bb.get(it) }.toString(Charsets.US_ASCII)
            val size = bb.int
            if (size < 0 || size > bb.remaining()) break
            when (id) {
                "fmt " -> {
                    val startPos = bb.position()
                    formatTag = bb.short.toInt() and 0xFFFF
                    channels = (bb.short.toInt() and 0xFFFF).coerceIn(1, 2)
                    sampleRate = bb.int
                    bb.int // byteRate
                    bb.short // blockAlign
                    bitsPerSample = bb.short.toInt() and 0xFFFF
                    if (formatTag == 0xFFFE && size >= 40) {
                        bb.short // cbSize
                        validBits = bb.short.toInt() and 0xFFFF
                        bb.int // channelMask
                        subFormatCode = bb.short.toInt() and 0xFFFF
                    }
                    bb.position(startPos + size)
                }
                "data" -> {
                    dataOffset = bb.position()
                    dataSize = size
                    break
                }
                else -> bb.position(bb.position() + size + (size and 1))
            }
        }
        val effectiveTag = if (formatTag == 0xFFFE && subFormatCode != 0) subFormatCode else formatTag
        val effectiveBits = if (validBits > 0) validBits else bitsPerSample
        val sampleFormat = DesktopSampleFormat.fromWavHeader(effectiveTag, effectiveBits)
            ?: throw IllegalArgumentException("Unsupported WAV format (tag=$effectiveTag, bits=$effectiveBits)")
        require(dataOffset >= 0 && dataSize >= sampleFormat.bytesPerSample) { "Missing WAV audio data chunk" }

        val floats = decodePayloadToFloats(bytes, dataOffset, dataSize, sampleFormat)
        return DesktopAudioBuffer(floats, sampleRate, channels, name, sampleFormat)
    }
}

object DesktopMp3Exporter {
    fun encodeToFile(buffer: DesktopAudioBuffer, targetMp3: File, bitrateKbps: Int = 192): Result<File> {
        return try {
            targetMp3.parentFile?.mkdirs()
            val tempWav = File.createTempFile("samplfie2_dt_", ".wav")
            try {
                DesktopWavCodec.writeWav(buffer, tempWav, DesktopSampleFormat.PCM_16, dither = false)
                val main = Main()
                val args = arrayOf(
                    "--silent",
                    "-b", bitrateKbps.coerceIn(64, 320).toString(),
                    "--cbr",
                    "-q", "2",
                    tempWav.absolutePath,
                    targetMp3.absolutePath
                )
                val code = main.run(args)
                require(code == 0 && targetMp3.exists() && targetMp3.length() > 0L) {
                    "MP3 encoder exited with code $code"
                }
                Result.success(targetMp3)
            } finally {
                tempWav.delete()
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

object DesktopMp3Decoder {
    private const val CHUNK_BYTES = 4096
    private const val MAX_PCM_SAMPLES_PER_CH = 1152 * 2
    private const val MAX_DECODE_FRAMES = 44100 * 600 // 10 min safety cap

    fun isLikelyMp3(bytes: ByteArray, fileName: String = ""): Boolean {
        if (fileName.endsWith(".mp3", ignoreCase = true)) return true
        if (bytes.size >= 3 &&
            bytes[0] == 'I'.code.toByte() &&
            bytes[1] == 'D'.code.toByte() &&
            bytes[2] == '3'.code.toByte()
        ) return true
        val off = skipId3v2Offset(bytes)
        if (off + 1 < bytes.size) {
            val b0 = bytes[off].toInt() and 0xFF
            val b1 = bytes[off + 1].toInt() and 0xFF
            if (b0 == 0xFF && (b1 and 0xE0) == 0xE0) return true
        }
        return false
    }

    private fun skipId3v2Offset(bytes: ByteArray): Int {
        var pos = 0
        if (bytes.size >= 10 &&
            bytes[0] == 'I'.code.toByte() &&
            bytes[1] == 'D'.code.toByte() &&
            bytes[2] == '3'.code.toByte()
        ) {
            val s0 = bytes[6].toInt() and 0x7F
            val s1 = bytes[7].toInt() and 0x7F
            val s2 = bytes[8].toInt() and 0x7F
            val s3 = bytes[9].toInt() and 0x7F
            val tagSize = (s0 shl 21) or (s1 shl 14) or (s2 shl 7) or s3
            pos = (10 + tagSize).coerceIn(0, bytes.size)
        }
        val scanEnd = minOf(bytes.size - 1, pos + 4096)
        var i = pos
        while (i < scanEnd) {
            val b0 = bytes[i].toInt() and 0xFF
            val b1 = bytes[i + 1].toInt() and 0xFF
            if (b0 == 0xFF && (b1 and 0xE0) == 0xE0 && (b1 and 0x06) != 0x00) {
                return i
            }
            i++
        }
        return pos
    }

    fun decodeMp3Bytes(bytes: ByteArray, trackName: String = "MP3_TRACK"): Result<DesktopAudioBuffer> = runCatching {
        require(bytes.size >= 16) { "MP3 payload is empty or too short (${bytes.size} bytes)" }
        val startOffset = skipId3v2Offset(bytes)
        require(startOffset < bytes.size) { "MP3 payload contains only ID3 metadata without audio frames" }

        val common = de.sciss.jump3r.mpg.Common()
        val vbrTag = de.sciss.jump3r.mp3.VBRTag()
        val interf = de.sciss.jump3r.mpg.Interface().apply { setModules(vbrTag, common) }
        val mpg = de.sciss.jump3r.mpg.MPGLib().apply { setModules(interf, common) }
        val mp = mpg.hip_decode_init()
            ?: throw IllegalStateException("jump3r MPGLib.hip_decode_init() returned null")

        val pcmL = ShortArray(MAX_PCM_SAMPLES_PER_CH)
        val pcmR = ShortArray(MAX_PCM_SAMPLES_PER_CH)
        val emptyInput = ByteArray(0)
        val mp3Data = de.sciss.jump3r.mp3.MP3Data()

        var detectedSampleRate = 44100
        var detectedChannels = 2
        var headerSeen = false
        var framesDecoded = 0
        var errorCount = 0
        var out = FloatArray(maxOf(4096, minOf(bytes.size * 6, 44100 * 60)))
        var outSize = 0

        fun ensureCap(extra: Int) {
            if (outSize + extra > out.size) {
                var nextCap = out.size * 2
                while (nextCap < outSize + extra) nextCap *= 2
                out = out.copyOf(nextCap)
            }
        }

        fun appendPcm(count: Int, channels: Int) {
            val n = minOf(count, minOf(pcmL.size, pcmR.size))
            if (channels == 1) {
                ensureCap(n)
                for (i in 0 until n) out[outSize++] = (pcmL[i] / 32768f).coerceIn(-1f, 1f)
            } else {
                ensureCap(n * 2)
                for (i in 0 until n) {
                    out[outSize++] = (pcmL[i] / 32768f).coerceIn(-1f, 1f)
                    out[outSize++] = (pcmR[i] / 32768f).coerceIn(-1f, 1f)
                }
            }
        }

        try {
            var offset = startOffset
            while (offset < bytes.size && framesDecoded < MAX_DECODE_FRAMES) {
                val chunkLen = minOf(CHUNK_BYTES, bytes.size - offset)
                val chunk = bytes.copyOfRange(offset, offset + chunkLen)
                offset += chunkLen
                var decoded = mpg.hip_decode1_headers(mp, chunk, chunkLen, pcmL, pcmR, mp3Data)
                var zeroStreak = 0
                while ((decoded > 0 || (decoded == 0 && mp3Data.header_parsed && zeroStreak < 4)) && framesDecoded < MAX_DECODE_FRAMES) {
                    if (mp3Data.header_parsed) {
                        headerSeen = true
                        if (mp3Data.samplerate in 8000..192000) detectedSampleRate = mp3Data.samplerate
                        if (mp3Data.stereo in 1..2) detectedChannels = mp3Data.stereo
                    }
                    if (decoded > 0) {
                        zeroStreak = 0
                        appendPcm(decoded, detectedChannels)
                        framesDecoded += decoded
                    } else {
                        zeroStreak++
                    }
                    decoded = mpg.hip_decode1_headers(mp, emptyInput, 0, pcmL, pcmR, mp3Data)
                }
                if (decoded < 0) {
                    errorCount++
                    if (!headerSeen && errorCount > 6) {
                        throw IllegalArgumentException("Invalid or unsupported MP3 bitstream")
                    }
                }
            }
            var tailGuard = 0
            var tailZeroStreak = 0
            while (tailGuard < 64 && framesDecoded < MAX_DECODE_FRAMES) {
                val decoded = mpg.hip_decode1_headers(mp, emptyInput, 0, pcmL, pcmR, mp3Data)
                if (decoded < 0) break
                if (decoded == 0) {
                    tailZeroStreak++
                    if (tailZeroStreak > 6) break
                    tailGuard++
                    continue
                }
                tailZeroStreak = 0
                if (mp3Data.header_parsed) {
                    if (mp3Data.samplerate in 8000..192000) detectedSampleRate = mp3Data.samplerate
                    if (mp3Data.stereo in 1..2) detectedChannels = mp3Data.stereo
                }
                appendPcm(decoded, detectedChannels)
                framesDecoded += decoded
                tailGuard++
            }
        } finally {
            runCatching { mpg.hip_decode_exit(mp) }
        }

        require(framesDecoded > 0 && outSize > 0) { "No MP3 audio frames decoded by jump3r" }
        DesktopAudioBuffer(
            samples = out.copyOf(outSize),
            sampleRate = detectedSampleRate.coerceIn(8000, 192000),
            channels = detectedChannels.coerceIn(1, 2),
            name = trackName.ifBlank { "MP3_TRACK" },
            sampleFormat = DesktopSampleFormat.PCM_16
        )
    }
}

