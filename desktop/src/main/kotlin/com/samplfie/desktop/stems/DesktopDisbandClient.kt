package com.samplfie.desktop.stems

import com.samplfie.desktop.audio.DesktopMp3Decoder
import com.samplfie.desktop.audio.DesktopMp3Exporter
import com.samplfie.desktop.audio.DesktopWavCodec
import com.samplfie.desktop.model.DesktopAudioBuffer
import com.samplfie.desktop.model.DesktopSampleFormat
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max

enum class DesktopStemProvider(val label: String, val badge: String) {
    DISBAND("Disband API", "DISBAND"),
    MVSEP("MVSEP API", "MVSEP")
}

enum class DesktopStemUploadEncoding(val label: String, val shortTag: String) {
    AUTO_COMPACT("Auto <=4.2MB", "AUTO"),
    MP3_STEREO("MP3 Stereo", "MP3 ST"),
    MP3_MONO("MP3 Mono <=4.2MB", "MP3 MONO"),
    WAV_MONO("WAV Mono", "WAV MONO")
}

enum class DesktopMvsepAlgorithm(val sepType: Int, val label: String, val addOpt1: Int? = null) {
    BS_ROFORMER(40, "BS-Roformer (Vox/Inst)"),
    MELBAND_ROFORMER(48, "MelBand Roformer"),
    HTDEMUCS_4STEM(20, "Demucs4 HT (4-Stem)"),
    HTDEMUCS_6STEM(25, "Demucs4 6-Stem"),
    MDX23C(37, "MDX23C (Inst/Vox)"),
    DRUMSEP(30, "DrumSep (Kit Splits)")
}

enum class DesktopMvsepOutputFormat(val apiCode: String, val label: String, val ext: String) {
    WAV_16("1", "WAV 16-bit", "wav"),
    MP3_320("0", "MP3 320k", "mp3")
}

enum class DesktopDisbandStem(
    val apiId: String,
    val label: String,
    val shortTag: String,
    val isCoreAllStem: Boolean,
    val isPrimary: Boolean
) {
    VOCALS("vocals", "Vocals", "VOX", true, true),
    INSTRUMENTAL("instrumental", "Instrumental", "INST", false, true),
    DRUMS("drums", "Drums", "DRM", true, true),
    BASS("bass", "Bass", "BAS", true, true),
    GUITAR("guitar", "Guitar", "GTR", true, true),
    PIANO("piano", "Piano", "PNO", true, true),
    OTHER("other", "Other", "OTH", true, true),
    LEAD_VOCALS("lead_vocals", "Lead Vox", "LVOX", false, false),
    BACKING_VOCALS("backing_vocals", "Backing Vox", "BVOX", false, false),
    KICK("kick", "Kick", "KCK", false, false),
    SNARE("snare", "Snare", "SNR", false, false),
    TOMS("toms", "Toms", "TOM", false, false),
    HIHAT("hihat", "Hi-Hat", "HAT", false, false);

    companion object {
        val ALL_STEMS_DEFAULT: List<DesktopDisbandStem> = entries.filter { it.isCoreAllStem }
    }
}

enum class DesktopStemPreset(val label: String, val stems: Set<DesktopDisbandStem>) {
    VOCALS_ONLY("Vocals Only", setOf(DesktopDisbandStem.VOCALS)),
    VOCALS_DRUMS("Vocals + Drums", setOf(DesktopDisbandStem.VOCALS, DesktopDisbandStem.DRUMS)),
    VOCALS_INST("Vocals + Inst", setOf(DesktopDisbandStem.VOCALS, DesktopDisbandStem.INSTRUMENTAL)),
    DRUMS_BASS("Drums + Bass", setOf(DesktopDisbandStem.DRUMS, DesktopDisbandStem.BASS)),
    FOUR_STEM_BAND("Band (Vox/Drm/Bas/Gtr)", setOf(DesktopDisbandStem.VOCALS, DesktopDisbandStem.DRUMS, DesktopDisbandStem.BASS, DesktopDisbandStem.GUITAR)),
    UNSPECIFIED_ALL("All Stems (Clear)", emptySet())
}

data class DesktopSeparatedStem(
    val stemId: String,
    val label: String,
    val format: String,
    val buffer: DesktopAudioBuffer,
    val sizeBytes: Int,
    val creditCharge: Int
)

data class DesktopStemState(
    val provider: DesktopStemProvider = DesktopStemProvider.DISBAND,
    val selectedStems: Set<DesktopDisbandStem> = emptySet(),
    val useSelectionOnly: Boolean = false,
    val uploadUrlOnly: Boolean = true,
    val uploadEncoding: DesktopStemUploadEncoding = DesktopStemUploadEncoding.AUTO_COMPACT,
    val remoteAudioUrl: String = "",
    val mvsepAlgorithm: DesktopMvsepAlgorithm = DesktopMvsepAlgorithm.HTDEMUCS_4STEM,
    val mvsepOutputFormat: DesktopMvsepOutputFormat = DesktopMvsepOutputFormat.WAV_16,
    val customMvsepSepType: String = "",
    val showAllStemsConfirmation: Boolean = false,
    val pendingAllStemsEstimatedCredits: Int = 0,
    val pendingAudioDurationSec: Float = 0f,
    val isRunning: Boolean = false,
    val activeJobId: String? = null,
    val jobStatusLabel: String = "IDLE",
    val lastCreditCharge: Int? = null,
    val separatedStems: List<DesktopSeparatedStem> = emptyList(),
    val errorMessage: String? = null,
    val errorPayloadDetail: String? = null,
    val debugLog: String = "",
    val lastLogFilePath: String? = null,
    val lastToastMessage: String? = null,
    val statusMessage: String = "PICK SPECIFIC STEMS OR SWITCH TO MVSEP — UPLOAD URL ONLY + <=4.2MB MONO/MP3 ACTIVE"
) {
    companion object {
        fun estimateAllStemsCredits(durationSec: Float): Int {
            val mins = max(1, ceil(durationSec / 60.0).toInt())
            return mins * 60
        }
    }
}

data class DesktopHttpResponse(
    val statusCode: Int,
    val body: ByteArray,
    val headers: Map<String, List<String>> = emptyMap(),
    val statusMessage: String = ""
)

interface DesktopDisbandHttpTransport {
    fun request(
        method: String,
        url: String,
        headers: Map<String, String>,
        body: ByteArray? = null,
        readTimeoutMs: Int = 65_000
    ): DesktopHttpResponse
}

class DesktopHttpUrlTransport : DesktopDisbandHttpTransport {
    override fun request(
        method: String,
        url: String,
        headers: Map<String, String>,
        body: ByteArray?,
        readTimeoutMs: Int
    ): DesktopHttpResponse {
        val conn = (URI.create(url).toURL().openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 25_000
            readTimeout = readTimeoutMs
            useCaches = false
            instanceFollowRedirects = true
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
            if (body != null) {
                doOutput = true
                setFixedLengthStreamingMode(body.size)
            }
        }
        try {
            if (body != null) conn.outputStream.use { it.write(body) }
            val code = conn.responseCode
            val statusMsg = runCatching { conn.responseMessage.orEmpty() }.getOrDefault("")
            val respHeaders = linkedMapOf<String, List<String>>()
            runCatching { conn.headerFields }.getOrNull()?.forEach { (k, v) ->
                val key = k ?: "Status-Line"
                respHeaders[key] = v ?: emptyList()
            }
            val stream: InputStream? = if (code in 200..399) conn.inputStream else conn.errorStream
            val bytes = stream?.use { it.readBytes() } ?: ByteArray(0)
            return DesktopHttpResponse(code, bytes, respHeaders, statusMsg)
        } finally {
            conn.disconnect()
        }
    }
}

data class DesktopDisbandStemRef(val stemId: String, val format: String, val url: String?, val bytes: Int)

data class DesktopDisbandJobResponse(
    val id: String,
    val status: String,
    val charge: Int?,
    val durationSec: Float?,
    val error: String?,
    val stemRefs: List<DesktopDisbandStemRef>,
    val uploadUrl: String? = null,
    val rawDiagnostics: String? = null
)

data class DesktopDisbandPreparedUpload(
    val bytes: ByteArray,
    val fileName: String,
    val contentType: String,
    val summaryLabel: String = "${bytes.size / 1024}KB"
)

class DesktopDisbandApiException(
    val httpCode: Int,
    message: String,
    val fullDiagnostics: String = message
) : RuntimeException(message)

internal object DesktopDisbandDiagnosticsFormatter {
    fun formatHttpExchange(
        stage: String,
        method: String,
        url: String,
        requestHeaders: Map<String, String>,
        requestBody: ByteArray?,
        response: DesktopHttpResponse?,
        errorSummary: String,
        cause: Throwable? = null,
        title: String = "STEM API ERROR DIAGNOSTICS"
    ): String = buildString {
        appendLine("=== $title ===")
        appendLine("STAGE: $stage")
        appendLine("SUMMARY: $errorSummary")
        appendLine()
        appendLine("--- HTTP REQUEST ---")
        appendLine("$method $url")
        appendLine("Request Headers:")
        if (requestHeaders.isEmpty()) {
            appendLine("  (none)")
        } else {
            requestHeaders.forEach { (k, v) ->
                appendLine("  $k: $v")
            }
        }
        if (requestBody != null && !requestHeaders.keys.any { it.equals("Content-Length", ignoreCase = true) }) {
            appendLine("  Content-Length: ${requestBody.size}")
        }
        appendLine("Request Payload:")
        appendLine(formatRequestBody(requestBody))
        appendLine()
        appendLine("--- HTTP RESPONSE ---")
        if (response == null) {
            appendLine("(No HTTP response received — transport/client failure before response)")
        } else {
            val statusSuffix = if (response.statusMessage.isNotBlank()) " ${response.statusMessage}" else ""
            appendLine("HTTP ${response.statusCode}$statusSuffix")
            appendLine("Response Headers:")
            if (response.headers.isEmpty()) {
                appendLine("  (none reported by transport)")
            } else {
                response.headers.forEach { (k, vals) ->
                    appendLine("  $k: ${vals.joinToString(", ")}")
                }
            }
            appendLine("Response Body (${response.body.size} bytes):")
            val bodyText = String(response.body, Charsets.UTF_8)
            appendLine(bodyText.ifEmpty { "(empty response body)" })
        }
        if (cause != null) {
            appendLine()
            appendLine("--- EXCEPTION TRACE ---")
            appendLine("${cause::class.java.name}: ${cause.message}")
            cause.stackTrace.take(12).forEach { frame ->
                appendLine("  at $frame")
            }
        }
    }.trimEnd()

    private fun formatRequestBody(body: ByteArray?): String {
        if (body == null) return "  (empty — no request body)"
        if (body.isEmpty()) return "  (0 bytes)"
        val sha256 = runCatching {
            java.security.MessageDigest.getInstance("SHA-256")
                .digest(body)
                .joinToString("") { "%02x".format(it) }
        }.getOrDefault("unavailable")

        val isWav = body.size >= 44 &&
            body[0] == 'R'.code.toByte() && body[1] == 'I'.code.toByte() &&
            body[2] == 'F'.code.toByte() && body[3] == 'F'.code.toByte() &&
            body[8] == 'W'.code.toByte() && body[9] == 'A'.code.toByte() &&
            body[10] == 'V'.code.toByte() && body[11] == 'E'.code.toByte()

        if (isWav) {
            val bb = java.nio.ByteBuffer.wrap(body).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            val riffSize = bb.getInt(4)
            val fmtSize = bb.getInt(16)
            val audioFmt = bb.getShort(20).toInt() and 0xFFFF
            val channels = bb.getShort(22).toInt() and 0xFFFF
            val sampleRate = bb.getInt(24)
            val byteRate = bb.getInt(28)
            val blockAlign = bb.getShort(32).toInt() and 0xFFFF
            val bitsPerSample = bb.getShort(34).toInt() and 0xFFFF
            val dataTag = String(body, 36, 4, Charsets.US_ASCII)
            val dataSize = bb.getInt(40)
            return buildString {
                appendLine("  Type: Binary WAV/RIFF (${body.size} bytes, SHA-256=$sha256)")
                appendLine("  WAV Header: RIFF size=$riffSize, fmtSize=$fmtSize, audioFormat=$audioFmt, channels=$channels, sampleRate=${sampleRate}Hz, byteRate=$byteRate, blockAlign=$blockAlign, bitsPerSample=$bitsPerSample, chunk4='$dataTag', dataBytes=$dataSize")
                val headBytes = body.copyOfRange(0, minOf(body.size, 128))
                appendLine("  First ${headBytes.size} bytes (hex): ${headBytes.joinToString(" ") { "%02X".format(it) }}")
                if (body.size <= 4096) {
                    appendLine("  Full payload (base64): ${java.util.Base64.getEncoder().encodeToString(body)}")
                } else {
                    val tailStart = (body.size - 64).coerceAtLeast(0)
                    val tailBytes = body.copyOfRange(tailStart, body.size)
                    appendLine("  Last ${tailBytes.size} bytes (hex): ${tailBytes.joinToString(" ") { "%02X".format(it) }}")
                }
            }.trimEnd()
        }

        val isMp3 = body.size >= 3 && (
            (body[0] == 'I'.code.toByte() && body[1] == 'D'.code.toByte() && body[2] == '3'.code.toByte()) ||
                ((body[0].toInt() and 0xFF) == 0xFF && (body[1].toInt() and 0xE0) == 0xE0)
            )
        if (isMp3) {
            val headBytes = body.copyOfRange(0, minOf(body.size, 128))
            return buildString {
                appendLine("  Type: Binary MP3 audio/mpeg (${body.size} bytes, SHA-256=$sha256)")
                appendLine("  First ${headBytes.size} bytes (hex): ${headBytes.joinToString(" ") { "%02X".format(it) }}")
                if (body.size <= 4096) {
                    appendLine("  Full payload (base64): ${java.util.Base64.getEncoder().encodeToString(body)}")
                }
            }.trimEnd()
        }

        val previewHead = String(body.copyOfRange(0, minOf(body.size, 4096)), Charsets.UTF_8)
        if (previewHead.startsWith("--") && previewHead.contains("Content-Disposition: form-data")) {
            return buildString {
                appendLine("  Type: multipart/form-data (${body.size} bytes, SHA-256=$sha256)")
                appendLine("  Multipart header preview (first ${minOf(body.size, 1024)} bytes):")
                appendLine(String(body.copyOfRange(0, minOf(body.size, 1024)), Charsets.UTF_8))
                val tailLen = minOf(body.size, 160)
                appendLine("  Tail ($tailLen bytes): ${String(body.copyOfRange(body.size - tailLen, body.size), Charsets.UTF_8)}")
            }.trimEnd()
        }

        val textCandidate = String(body, Charsets.UTF_8)
        val controlChars = textCandidate.count { it < ' ' && it != '\n' && it != '\r' && it != '\t' }
        return if (controlChars == 0) {
            "  Type: Text (${body.size} bytes, SHA-256=$sha256)\n$textCandidate"
        } else {
            val headBytes = body.copyOfRange(0, minOf(body.size, 256))
            buildString {
                appendLine("  Type: Binary (${body.size} bytes, SHA-256=$sha256)")
                appendLine("  First ${headBytes.size} bytes (hex): ${headBytes.joinToString(" ") { "%02X".format(it) }}")
                if (body.size <= 4096) {
                    appendLine("  Full payload (base64): ${java.util.Base64.getEncoder().encodeToString(body)}")
                }
            }.trimEnd()
        }
    }

    fun formatDebugStamp(): String =
        SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())

    fun redactHeadersForLog(headers: Map<String, String>): String =
        headers.entries.joinToString(", ") { (k, v) ->
            val safeV = if (k.equals("Authorization", ignoreCase = true) && v.length > 16) {
                "${v.take(12)}…${v.takeLast(4)}"
            } else {
                v
            }
            "$k=$safeV"
        }
}

class DesktopDisbandClient(
    private val transport: DesktopDisbandHttpTransport = DesktopHttpUrlTransport()
) {
    companion object {
        internal const val MP3_SWITCH_WAV_BYTES = 2_500_000
        internal const val DIRECT_POST_LIMIT_BYTES = 4_200_000
        internal const val MAX_UPLOAD_COMPACT_BYTES = 4_200_000
    }

    fun prepareUploadPayload(
        sourceBuffer: DesktopAudioBuffer,
        preferCompressedMp3: Boolean = false,
        mp3BitrateKbps: Int = 192,
        uploadEncoding: DesktopStemUploadEncoding = DesktopStemUploadEncoding.AUTO_COMPACT,
        maxBytes: Int = MAX_UPLOAD_COMPACT_BYTES
    ): DesktopDisbandPreparedUpload {
        val baseName = sourceBuffer.name.ifBlank { "samplfie2_mix" }
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")

        val effectiveMode = when {
            preferCompressedMp3 && uploadEncoding == DesktopStemUploadEncoding.AUTO_COMPACT -> DesktopStemUploadEncoding.MP3_STEREO
            else -> uploadEncoding
        }

        val stereoWavBytes = DesktopWavCodec.encodeToBytes(sourceBuffer, DesktopSampleFormat.PCM_16, dither = false)
        val monoBuf by lazy { foldToMonoBuffer(sourceBuffer) }
        val monoWavBytes by lazy {
            if (sourceBuffer.channels == 1) stereoWavBytes
            else DesktopWavCodec.encodeToBytes(monoBuf, DesktopSampleFormat.PCM_16, dither = false)
        }

        if (effectiveMode == DesktopStemUploadEncoding.WAV_MONO && monoWavBytes.size <= maxBytes) {
            return DesktopDisbandPreparedUpload(
                bytes = monoWavBytes,
                fileName = "${baseName}_mono.wav",
                contentType = "application/octet-stream",
                summaryLabel = "WAV MONO (${monoBuf.sampleRate}Hz, ${monoWavBytes.size / 1024}KB)"
            )
        }

        if (effectiveMode == DesktopStemUploadEncoding.AUTO_COMPACT && stereoWavBytes.size <= MP3_SWITCH_WAV_BYTES) {
            return DesktopDisbandPreparedUpload(
                bytes = stereoWavBytes,
                fileName = "$baseName.wav",
                contentType = "application/octet-stream",
                summaryLabel = "WAV ${sourceBuffer.channels}ch (${stereoWavBytes.size / 1024}KB)"
            )
        }

        val candidates = when (effectiveMode) {
            DesktopStemUploadEncoding.MP3_MONO, DesktopStemUploadEncoding.WAV_MONO -> listOf(
                true to mp3BitrateKbps.coerceIn(96, 192),
                true to 128,
                true to 96,
                true to 64
            ).distinct()
            DesktopStemUploadEncoding.MP3_STEREO -> listOf(
                false to mp3BitrateKbps.coerceIn(128, 256),
                false to 128,
                true to 128,
                true to 96,
                true to 64
            ).distinct()
            DesktopStemUploadEncoding.AUTO_COMPACT -> listOf(
                false to 192,
                false to 128,
                true to 128,
                true to 96,
                true to 64
            ).distinct()
        }

        var smallest: DesktopDisbandPreparedUpload? = null
        for ((useMono, kbps) in candidates) {
            val buf = if (useMono) monoBuf else sourceBuffer
            val tmpMp3 = File.createTempFile("samplfie2_dbnd_", ".mp3")
            try {
                val enc = DesktopMp3Exporter.encodeToFile(buf, tmpMp3, kbps)
                val mp3Bytes = if (enc.isSuccess && tmpMp3.exists()) tmpMp3.readBytes() else null
                if (mp3Bytes != null && mp3Bytes.isNotEmpty()) {
                    val suffix = if (useMono) "_mono" else ""
                    val cand = DesktopDisbandPreparedUpload(
                        bytes = mp3Bytes,
                        fileName = "${baseName}${suffix}.mp3",
                        contentType = "audio/mpeg",
                        summaryLabel = "MP3 ${if (useMono) "MONO" else "${buf.channels}ch"} ${kbps}kbps (${mp3Bytes.size / 1024}KB)"
                    )
                    if (smallest == null || cand.bytes.size < smallest.bytes.size) smallest = cand
                    if (cand.bytes.size <= maxBytes) return cand
                }
            } finally {
                tmpMp3.delete()
            }
        }

        if (smallest != null) return smallest
        val fallbackWav = if (effectiveMode == DesktopStemUploadEncoding.MP3_MONO || stereoWavBytes.size > maxBytes) monoWavBytes else stereoWavBytes
        val fallbackName = if (fallbackWav === monoWavBytes) "${baseName}_mono.wav" else "$baseName.wav"
        return DesktopDisbandPreparedUpload(
            bytes = fallbackWav,
            fileName = fallbackName,
            contentType = "application/octet-stream",
            summaryLabel = "WAV FALLBACK (${fallbackWav.size / 1024}KB)"
        )
    }

    internal fun foldToMonoBuffer(src: DesktopAudioBuffer): DesktopAudioBuffer {
        if (src.channels <= 1) return src
        val ch = src.channels
        val frames = src.frameCount
        val out = FloatArray(frames)
        val inv = 1f / ch.toFloat()
        for (f in 0 until frames) {
            var sum = 0f
            val base = f * ch
            for (c in 0 until ch) sum += src.samples[base + c]
            out[f] = (sum * inv).coerceIn(-1f, 1f)
        }
        return src.copy(samples = out, channels = 1)
    }

    fun submitSeparation(
        baseUrl: String,
        apiKey: String,
        stems: List<String>,
        audioBytes: ByteArray,
        fileName: String,
        format: String = "wav",
        contentType: String = "application/octet-stream",
        onDebugLog: (String) -> Unit = {}
    ): DesktopDisbandJobResponse {
        require(stems.isNotEmpty()) { "At least one stem ID must be specified" }
        val cleanBase = baseUrl.trim().trimEnd('/')
        val query = (stems.map { "stems=${urlEncode(it)}" } +
            listOf("formats=${urlEncode(format)}", "name=${urlEncode(fileName)}"))
            .joinToString("&")
        val url = "$cleanBase/separations?$query"
        val reqHeaders = linkedMapOf(
            "Authorization" to "Bearer $apiKey",
            "Content-Type" to contentType,
            "Accept" to "application/json"
        )
        emitLog(onDebugLog, "HTTP -> POST $url (body=${audioBytes.size}B, headers=[${DesktopDisbandDiagnosticsFormatter.redactHeadersForLog(reqHeaders)}])")
        val t0 = System.currentTimeMillis()
        val resp = executeWithDiagnostics("SUBMIT_SEPARATION", "POST", url, reqHeaders, audioBytes, 90_000)
        emitLog(onDebugLog, "HTTP <- ${resp.statusCode} ${resp.statusMessage} (${System.currentTimeMillis() - t0}ms): ${String(resp.body, Charsets.UTF_8).take(400)}")
        return parseJobOrThrow("SUBMIT_SEPARATION", "POST", url, reqHeaders, audioBytes, resp, stems, format, cleanBase)
    }

    fun submitRemoteUrlSeparation(
        baseUrl: String,
        apiKey: String,
        stems: List<String>,
        remoteAudioUrl: String,
        fileName: String,
        format: String = "wav",
        onDebugLog: (String) -> Unit = {}
    ): DesktopDisbandJobResponse {
        require(stems.isNotEmpty()) { "At least one stem ID must be specified" }
        val cleanBase = baseUrl.trim().trimEnd('/')
        val query = (stems.map { "stems=${urlEncode(it)}" } +
            listOf("formats=${urlEncode(format)}", "name=${urlEncode(fileName)}", "url=${urlEncode(remoteAudioUrl.trim())}"))
            .joinToString("&")
        val url = "$cleanBase/separations?$query"
        val reqHeaders = linkedMapOf(
            "Authorization" to "Bearer $apiKey",
            "Accept" to "application/json"
        )
        emitLog(onDebugLog, "HTTP -> POST $url (REMOTE URL ONLY)")
        val t0 = System.currentTimeMillis()
        val resp = executeWithDiagnostics("SUBMIT_REMOTE_URL", "POST", url, reqHeaders, null, 60_000)
        emitLog(onDebugLog, "HTTP <- ${resp.statusCode} ${resp.statusMessage} (${System.currentTimeMillis() - t0}ms): ${String(resp.body, Charsets.UTF_8).take(400)}")
        return parseJobOrThrow("SUBMIT_REMOTE_URL", "POST", url, reqHeaders, null, resp, stems, format, cleanBase)
    }

    fun reserveSeparationUpload(
        baseUrl: String,
        apiKey: String,
        stems: List<String>,
        byteSize: Int,
        fileName: String,
        format: String = "wav",
        onDebugLog: (String) -> Unit = {}
    ): DesktopDisbandJobResponse {
        require(stems.isNotEmpty()) { "At least one stem ID must be specified" }
        val cleanBase = baseUrl.trim().trimEnd('/')
        val query = (stems.map { "stems=${urlEncode(it)}" } +
            listOf("formats=${urlEncode(format)}", "name=${urlEncode(fileName)}", "bytes=$byteSize"))
            .joinToString("&")
        val url = "$cleanBase/separations?$query"
        val reqHeaders = linkedMapOf(
            "Authorization" to "Bearer $apiKey",
            "Accept" to "application/json"
        )
        emitLog(onDebugLog, "HTTP -> POST $url (RESERVE UPLOAD URL ONLY, bytes=$byteSize, body=0)")
        val t0 = System.currentTimeMillis()
        val resp = executeWithDiagnostics("RESERVE_UPLOAD", "POST", url, reqHeaders, null, 45_000)
        emitLog(onDebugLog, "HTTP <- ${resp.statusCode} ${resp.statusMessage} (${System.currentTimeMillis() - t0}ms): ${String(resp.body, Charsets.UTF_8).take(500)}")
        return parseJobOrThrow("RESERVE_UPLOAD", "POST", url, reqHeaders, null, resp, stems, format, cleanBase)
    }

    fun uploadToReservedUrl(
        uploadUrl: String,
        audioBytes: ByteArray,
        contentType: String = "application/octet-stream",
        onDebugLog: (String) -> Unit = {}
    ) {
        val reqHeaders = linkedMapOf("Content-Type" to contentType)
        emitLog(onDebugLog, "HTTP -> PUT $uploadUrl (${audioBytes.size}B, Content-Type=$contentType)")
        val t0 = System.currentTimeMillis()
        val resp = executeWithDiagnostics("PUT_RESERVED_UPLOAD", "PUT", uploadUrl, reqHeaders, audioBytes, 120_000)
        emitLog(onDebugLog, "HTTP <- ${resp.statusCode} ${resp.statusMessage} PUT in ${System.currentTimeMillis() - t0}ms")
        if (resp.statusCode !in 200..299) {
            val fullBody = String(resp.body, Charsets.UTF_8)
            val summary = "Reserved upload PUT failed (HTTP ${resp.statusCode}): ${fullBody.ifBlank { resp.statusMessage }}"
            val diag = DesktopDisbandDiagnosticsFormatter.formatHttpExchange(
                stage = "PUT_RESERVED_UPLOAD",
                method = "PUT",
                url = uploadUrl,
                requestHeaders = reqHeaders,
                requestBody = audioBytes,
                response = resp,
                errorSummary = summary
            )
            throw DesktopDisbandApiException(resp.statusCode, summary, diag)
        }
    }

    fun pollSeparationStatus(
        baseUrl: String,
        apiKey: String,
        jobId: String,
        waitSeconds: Int = 20,
        expectedStems: List<String> = emptyList(),
        format: String = "wav",
        onDebugLog: (String) -> Unit = {}
    ): DesktopDisbandJobResponse {
        val cleanBase = baseUrl.trim().trimEnd('/')
        val url = "$cleanBase/separations/${urlEncode(jobId)}"
        val reqHeaders = linkedMapOf(
            "Authorization" to "Bearer $apiKey",
            "Accept" to "application/json"
        )
        if (waitSeconds > 0) reqHeaders["Prefer"] = "wait=$waitSeconds"
        val timeoutMs = ((waitSeconds + 15) * 1000).coerceAtLeast(25_000)

        var lastResp: DesktopHttpResponse? = null
        var lastErr: Throwable? = null
        for (retry in 0 until 3) {
            val t0 = System.currentTimeMillis()
            try {
                val resp = transport.request("GET", url, reqHeaders, null, timeoutMs)
                if (resp.statusCode in setOf(429, 502, 503, 504) && retry < 2) {
                    emitLog(onDebugLog, "POLL transient HTTP ${resp.statusCode} -> retry ${retry + 1}/2")
                    Thread.sleep(900L * (retry + 1))
                    lastResp = resp
                    continue
                }
                emitLog(onDebugLog, "POLL <- HTTP ${resp.statusCode} (${System.currentTimeMillis() - t0}ms): ${String(resp.body, Charsets.UTF_8).take(320)}")
                return parseJobOrThrow("POLL_STATUS", "GET", url, reqHeaders, null, resp, expectedStems, format, cleanBase)
            } catch (ie: InterruptedException) {
                throw ie
            } catch (ex: DesktopDisbandApiException) {
                throw ex
            } catch (t: Throwable) {
                lastErr = t
                if ((t is SocketTimeoutException || t is IOException) && retry < 2) {
                    emitLog(onDebugLog, "POLL transient transport (${t.message}) -> retry ${retry + 1}/2")
                    Thread.sleep(900L * (retry + 1))
                    continue
                }
                val summary = "Transport error at POLL_STATUS: ${t.message ?: t::class.java.simpleName}"
                val diag = DesktopDisbandDiagnosticsFormatter.formatHttpExchange(
                    stage = "POLL_STATUS",
                    method = "GET",
                    url = url,
                    requestHeaders = reqHeaders,
                    requestBody = null,
                    response = lastResp,
                    errorSummary = summary,
                    cause = t
                )
                throw DesktopDisbandApiException(-1, summary, diag)
            }
        }
        val resp = lastResp
        if (resp != null) {
            return parseJobOrThrow("POLL_STATUS", "GET", url, reqHeaders, null, resp, expectedStems, format, cleanBase)
        }
        throw DesktopDisbandApiException(-1, "Polling failed: ${lastErr?.message}", lastErr?.stackTraceToString().orEmpty())
    }

    fun downloadStemAudio(
        baseUrl: String,
        apiKey: String,
        jobId: String,
        stemId: String,
        format: String = "wav",
        explicitUrl: String? = null,
        onDebugLog: (String) -> Unit = {}
    ): ByteArray {
        val cleanBase = baseUrl.trim().trimEnd('/')
        val target = explicitUrl?.takeIf { it.startsWith("http") }
            ?: "$cleanBase/separations/${urlEncode(jobId)}/stems/${urlEncode(stemId)}/${urlEncode(format)}"
        val reqHeaders = if (explicitUrl != null && !target.startsWith(cleanBase)) {
            linkedMapOf("Accept" to "*/*")
        } else {
            linkedMapOf("Authorization" to "Bearer $apiKey")
        }
        emitLog(onDebugLog, "HTTP -> GET $target (stem=$stemId)")
        val t0 = System.currentTimeMillis()
        val resp = executeWithDiagnostics("DOWNLOAD_STEM ($stemId)", "GET", target, reqHeaders, null, 90_000)
        emitLog(onDebugLog, "HTTP <- ${resp.statusCode} stem '$stemId' (${resp.body.size}B in ${System.currentTimeMillis() - t0}ms)")
        if (resp.statusCode !in 200..299) {
            val fullBody = String(resp.body, Charsets.UTF_8)
            val summary = "Stem download ($stemId) failed (HTTP ${resp.statusCode}): ${fullBody.ifBlank { resp.statusMessage }}"
            val diag = DesktopDisbandDiagnosticsFormatter.formatHttpExchange(
                stage = "DOWNLOAD_STEM ($stemId)",
                method = "GET",
                url = target,
                requestHeaders = reqHeaders,
                requestBody = null,
                response = resp,
                errorSummary = summary
            )
            throw DesktopDisbandApiException(resp.statusCode, summary, diag)
        }
        return resp.body
    }

    fun separateAndDownloadStems(
        baseUrl: String,
        apiKey: String,
        stems: List<DesktopDisbandStem>,
        sourceBuffer: DesktopAudioBuffer,
        maxPollAttempts: Int = 45,
        waitPerPollSec: Int = 20,
        uploadUrlOnly: Boolean = false,
        uploadEncoding: DesktopStemUploadEncoding = DesktopStemUploadEncoding.AUTO_COMPACT,
        remoteAudioUrl: String = "",
        isCancelled: () -> Boolean = { false },
        onDebugLog: (String) -> Unit = {},
        onStatus: (jobId: String?, status: String, charge: Int?) -> Unit = { _, _, _ -> }
    ): Pair<DesktopDisbandJobResponse, List<DesktopSeparatedStem>> {
        if (isCancelled()) throw InterruptedException("Stem separation cancelled")
        val stemIds = stems.map { it.apiId }
        val cleanRemoteUrl = remoteAudioUrl.trim()

        var job = if (cleanRemoteUrl.startsWith("http://") || cleanRemoteUrl.startsWith("https://")) {
            emitLog(onDebugLog, "MODE=REMOTE_URL ($cleanRemoteUrl) stems=$stemIds")
            onStatus(null, "SUBMITTING REMOTE AUDIO URL", null)
            submitRemoteUrlSeparation(baseUrl, apiKey, stemIds, cleanRemoteUrl, sourceBuffer.name.ifBlank { "remote_audio" }, "wav", onDebugLog)
        } else {
            val prepared = prepareUploadPayload(
                sourceBuffer = sourceBuffer,
                preferCompressedMp3 = uploadEncoding == DesktopStemUploadEncoding.MP3_STEREO || uploadEncoding == DesktopStemUploadEncoding.MP3_MONO,
                uploadEncoding = uploadEncoding
            )
            emitLog(
                onDebugLog,
                "PREPARED PAYLOAD: ${prepared.summaryLabel}, file=${prepared.fileName}, bytes=${prepared.bytes.size}, mode=${if (uploadUrlOnly) "UPLOAD_URL_ONLY" else "DIRECT_OR_FALLBACK"}"
            )
            if (uploadUrlOnly || prepared.bytes.size > DIRECT_POST_LIMIT_BYTES) {
                submitViaReservedUpload(baseUrl, apiKey, stemIds, prepared, onStatus, onDebugLog = onDebugLog)
            } else {
                onStatus(null, "UPLOADING ${prepared.bytes.size / 1024}KB (${prepared.fileName.substringAfterLast('.').uppercase()})", null)
                try {
                    submitSeparation(baseUrl, apiKey, stemIds, prepared.bytes, prepared.fileName, "wav", prepared.contentType, onDebugLog)
                } catch (ex: DesktopDisbandApiException) {
                    if (ex.httpCode != 413) throw ex
                    emitLog(onDebugLog, "HTTP 413 on direct POST -> compacting to MONO/MP3 <=4.2MB and switching to Reserved Upload URL")
                    val compact = if (prepared.bytes.size > 3_500_000 || !prepared.fileName.endsWith(".mp3", ignoreCase = true)) {
                        prepareUploadPayload(sourceBuffer, preferCompressedMp3 = true, mp3BitrateKbps = 128, uploadEncoding = DesktopStemUploadEncoding.MP3_MONO)
                    } else {
                        prepared
                    }
                    submitViaReservedUpload(baseUrl, apiKey, stemIds, compact, onStatus, prior413Exception = ex, onDebugLog = onDebugLog)
                }
            }
        }
        onStatus(job.id, job.status.uppercase(), job.charge)
        emitLog(onDebugLog, "JOB ACCEPTED id=${job.id}, initialStatus=${job.status}, charge=${job.charge}")

        var polls = 0
        while (!isTerminal(job.status) && polls < maxPollAttempts) {
            if (isCancelled()) throw InterruptedException("Stem separation cancelled")
            polls++
            emitLog(onDebugLog, "Polling Disband job=${job.id} (attempt $polls/$maxPollAttempts, status=${job.status})")
            val t0 = System.currentTimeMillis()
            job = pollSeparationStatus(baseUrl, apiKey, job.id, waitPerPollSec, stemIds, "wav", onDebugLog)
            onStatus(job.id, job.status.uppercase(), job.charge)
            val elapsed = System.currentTimeMillis() - t0
            if (!isTerminal(job.status) && elapsed < 500L) {
                var slept = 0L
                while (slept < 600L) {
                    if (isCancelled()) throw InterruptedException("Stem separation cancelled")
                    Thread.sleep(100L)
                    slept += 100L
                }
            }
        }
        if (isCancelled()) throw InterruptedException("Stem separation cancelled")
        if (isFailureStatus(job.status)) {
            val summary = job.error ?: "Disband job ${job.id} failed (${job.status})"
            emitLog(onDebugLog, "ERROR terminal status=${job.status}: $summary")
            throw DesktopDisbandApiException(500, summary, job.rawDiagnostics ?: summary)
        }
        if (!isSuccessStatus(job.status)) {
            val summary = "Disband job ${job.id} timed out (${job.status})"
            emitLog(onDebugLog, "TIMEOUT status=${job.status}")
            throw DesktopDisbandApiException(504, summary, job.rawDiagnostics ?: summary)
        }

        val charge = job.charge ?: 0
        val refs = if (job.stemRefs.isNotEmpty()) job.stemRefs else stemIds.map {
            DesktopDisbandStemRef(it, "wav", null, 0)
        }
        val out = mutableListOf<DesktopSeparatedStem>()
        for (ref in refs) {
            if (isCancelled()) throw InterruptedException("Stem separation cancelled")
            onStatus(job.id, "DOWNLOADING ${ref.stemId.uppercase()}", charge)
            val bytes = downloadStemAudio(baseUrl, apiKey, job.id, ref.stemId, ref.format, ref.url, onDebugLog)
            val buf = decodeDownloadedStemAudio(bytes, ref.stemId, ref.format, sourceBuffer.name, onDebugLog)
            val displayLabel = DesktopDisbandStem.entries.firstOrNull { it.apiId == ref.stemId }?.label
                ?: ref.stemId.replace('_', ' ').uppercase()
            out += DesktopSeparatedStem(ref.stemId, displayLabel, ref.format, buf, bytes.size, charge)
        }
        emitLog(onDebugLog, "COMPLETE: Decoded ${out.size} stem(s)")
        return job to out
    }

    internal fun decodeDownloadedStemAudio(
        bytes: ByteArray,
        stemId: String,
        formatHint: String,
        baseName: String,
        onDebugLog: (String) -> Unit = {}
    ): DesktopAudioBuffer {
        val trackName = "${baseName.ifBlank { "stem" }}_$stemId"
        val isWavHeader = bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte()
        if (isWavHeader) {
            val wavRes = runCatching { DesktopWavCodec.readWav(bytes, name = trackName) }
            if (wavRes.isSuccess) {
                val buf = wavRes.getOrThrow()
                emitLog(onDebugLog, "DECODED WAV stem '$stemId': ${buf.sampleRate}Hz ${buf.channels}ch ${"%.2f".format(buf.durationSeconds)}s")
                return buf
            }
        }
        if (DesktopMp3Decoder.isLikelyMp3(bytes, "$stemId.$formatHint") || formatHint.equals("mp3", ignoreCase = true)) {
            val mp3Res = DesktopMp3Decoder.decodeMp3Bytes(bytes, trackName)
            if (mp3Res.isSuccess) {
                val buf = mp3Res.getOrThrow()
                emitLog(onDebugLog, "DECODED MP3 stem '$stemId': ${buf.sampleRate}Hz ${buf.channels}ch ${"%.2f".format(buf.durationSeconds)}s")
                return buf
            }
        }
        return runCatching {
            DesktopWavCodec.readWav(bytes, name = trackName)
        }.getOrElse { wavErr ->
            val mp3Fallback = DesktopMp3Decoder.decodeMp3Bytes(bytes, trackName)
            if (mp3Fallback.isSuccess) return mp3Fallback.getOrThrow()
            val summary = "Decoded audio error for stem '$stemId': ${wavErr.message}"
            val textBody = String(bytes.copyOfRange(0, minOf(bytes.size, 8192)), Charsets.UTF_8)
            val diag = buildString {
                appendLine("=== STEM AUDIO DECODE ERROR ===")
                appendLine("STEM: $stemId (format=$formatHint, ${bytes.size} bytes)")
                appendLine("WAV ERROR: ${wavErr::class.java.name}: ${wavErr.message}")
                appendLine("MP3 ERROR: ${mp3Fallback.exceptionOrNull()?.message ?: "N/A"}")
                appendLine("RAW BYTES AS UTF-8 (first ${minOf(bytes.size, 8192)} bytes):")
                appendLine(textBody)
            }
            throw DesktopDisbandApiException(500, summary, diag)
        }
    }

    private fun submitViaReservedUpload(
        baseUrl: String,
        apiKey: String,
        stemIds: List<String>,
        payload: DesktopDisbandPreparedUpload,
        onStatus: (jobId: String?, status: String, charge: Int?) -> Unit,
        prior413Exception: DesktopDisbandApiException? = null,
        onDebugLog: (String) -> Unit = {}
    ): DesktopDisbandJobResponse {
        onStatus(null, "RESERVING UPLOAD URL (${payload.bytes.size / 1024}KB)", null)
        val reserved = try {
            reserveSeparationUpload(baseUrl, apiKey, stemIds, payload.bytes.size, payload.fileName, "wav", onDebugLog)
        } catch (reserveErr: DesktopDisbandApiException) {
            if (prior413Exception != null) {
                val combined = buildString {
                    appendLine(prior413Exception.fullDiagnostics)
                    appendLine()
                    appendLine("=== RESERVED UPLOAD FALLBACK ALSO FAILED ===")
                    appendLine(reserveErr.fullDiagnostics)
                }
                throw DesktopDisbandApiException(prior413Exception.httpCode, prior413Exception.message ?: "HTTP 413 Request Too Large", combined)
            }
            throw reserveErr
        }
        val uploadUrl = reserved.uploadUrl?.takeIf { it.startsWith("http") }
        if (uploadUrl == null) {
            if (reserved.id.isNotBlank() && reserved.status.isNotBlank() && !reserved.status.equals("uploading", ignoreCase = true)) {
                emitLog(onDebugLog, "Reserve returned immediate job id=${reserved.id} status=${reserved.status}")
                return reserved
            }
            if (prior413Exception != null) throw prior413Exception
            val msg = "Disband reserve response missing upload_url for ${payload.bytes.size} bytes"
            throw DesktopDisbandApiException(500, msg, reserved.rawDiagnostics ?: msg)
        }
        onStatus(reserved.id, "PUT ${payload.bytes.size / 1024}KB -> UPLOAD URL", reserved.charge)
        uploadToReservedUrl(uploadUrl, payload.bytes, payload.contentType, onDebugLog)
        return reserved
    }

    private fun executeWithDiagnostics(
        stage: String,
        method: String,
        url: String,
        headers: Map<String, String>,
        body: ByteArray?,
        readTimeoutMs: Int
    ): DesktopHttpResponse {
        return try {
            transport.request(method, url, headers, body, readTimeoutMs)
        } catch (ie: InterruptedException) {
            throw ie
        } catch (t: Throwable) {
            if (t is DesktopDisbandApiException) throw t
            val summary = "Transport error at $stage: ${t.message ?: t::class.java.simpleName}"
            val diag = DesktopDisbandDiagnosticsFormatter.formatHttpExchange(
                stage = stage,
                method = method,
                url = url,
                requestHeaders = headers,
                requestBody = body,
                response = null,
                errorSummary = summary,
                cause = t
            )
            throw DesktopDisbandApiException(-1, summary, diag)
        }
    }

    private fun isSuccessStatus(s: String): Boolean = when (s.lowercase()) {
        "ready", "completed", "done", "finished", "succeeded" -> true
        else -> false
    }

    private fun isFailureStatus(s: String): Boolean = when (s.lowercase()) {
        "failed", "error", "cancelled", "rejected" -> true
        else -> false
    }

    private fun isTerminal(s: String): Boolean = isSuccessStatus(s) || isFailureStatus(s)

    private fun parseJobOrThrow(
        stage: String,
        method: String,
        url: String,
        reqHeaders: Map<String, String>,
        reqBody: ByteArray?,
        resp: DesktopHttpResponse,
        requestedStems: List<String>,
        format: String,
        baseUrl: String
    ): DesktopDisbandJobResponse {
        val text = String(resp.body, Charsets.UTF_8)
        if (resp.statusCode !in 200..299) {
            val map = runCatching { DesktopMiniJson.parseObject(text) }.getOrNull()
            val msg = (map?.get("error") as? String)
                ?: (map?.get("message") as? String)
                ?: text.ifBlank { "HTTP ${resp.statusCode}" }
            val hint = when (resp.statusCode) {
                401, 403 -> "Unauthorized — check DISBAND_API_KEY in Keys & Secrets"
                402 -> "Insufficient Disband credits"
                413 -> "Request Too Large (${reqBody?.size?.div(1024) ?: 0}KB) — enable Upload URL Only, Mono/MP3, or Selection Only"
                else -> "Disband API error (${resp.statusCode})"
            }
            val summary = "$hint: $msg"
            val diag = DesktopDisbandDiagnosticsFormatter.formatHttpExchange(
                stage = stage,
                method = method,
                url = url,
                requestHeaders = reqHeaders,
                requestBody = reqBody,
                response = resp,
                errorSummary = summary
            )
            throw DesktopDisbandApiException(resp.statusCode, summary, diag)
        }
        val rawJson = runCatching { DesktopMiniJson.parseObject(text) }.getOrElse { parseErr ->
            val summary = "Invalid JSON from Disband (${resp.statusCode}): ${parseErr.message}"
            val diag = DesktopDisbandDiagnosticsFormatter.formatHttpExchange(
                stage = "$stage (JSON_PARSE)",
                method = method,
                url = url,
                requestHeaders = reqHeaders,
                requestBody = reqBody,
                response = resp,
                errorSummary = summary,
                cause = parseErr
            )
            throw DesktopDisbandApiException(resp.statusCode, summary, diag)
        }
        @Suppress("UNCHECKED_CAST")
        val json = ((rawJson["data"] as? Map<String, Any?>)
            ?: (rawJson["job"] as? Map<String, Any?>)
            ?: rawJson)

        val id = (json["id"] as? String) ?: (rawJson["id"] as? String) ?: ""
        val status = (json["status"] as? String).orEmpty().ifBlank { "queued" }
        val charge = (json["charge"] as? Number)?.toInt()
        val duration = (json["duration"] as? Number)?.toFloat()
        val error = (json["error"] as? String) ?: (rawJson["error"] as? String)
        val uploadUrl = (json["upload_url"] as? String) ?: (json["uploadUrl"] as? String)

        val rawDiag = DesktopDisbandDiagnosticsFormatter.formatHttpExchange(
            stage = "$stage (STATUS=$status)",
            method = method,
            url = url,
            requestHeaders = reqHeaders,
            requestBody = reqBody,
            response = resp,
            errorSummary = error ?: "Job $id status=$status"
        )

        val refs = mutableListOf<DesktopDisbandStemRef>()
        val stemsObj = json["stems"] as? Map<*, *>
        if (stemsObj != null) {
            stemsObj.forEach { (stemKey, fmtAny) ->
                val stemId = stemKey?.toString() ?: return@forEach
                val fmtMap = fmtAny as? Map<*, *> ?: return@forEach
                val fmtObj = (fmtMap[format] as? Map<*, *>) ?: fmtMap.values.firstOrNull() as? Map<*, *>
                val fmtKey = if (fmtMap[format] != null) format else fmtMap.keys.firstOrNull()?.toString() ?: format
                val urlRef = fmtObj?.get("url")?.toString()
                    ?: "$baseUrl/separations/${urlEncode(id)}/stems/${urlEncode(stemId)}/${urlEncode(fmtKey)}"
                val bytes = (fmtObj?.get("bytes") as? Number)?.toInt() ?: 0
                refs += DesktopDisbandStemRef(stemId, fmtKey, urlRef, bytes)
            }
        } else if (isSuccessStatus(status)) {
            requestedStems.forEach { stemId ->
                refs += DesktopDisbandStemRef(stemId, format, "$baseUrl/separations/${urlEncode(id)}/stems/${urlEncode(stemId)}/${urlEncode(format)}", 0)
            }
        }
        return DesktopDisbandJobResponse(id, status, charge, duration, error, refs, uploadUrl, rawDiag)
    }

    private fun emitLog(onDebugLog: (String) -> Unit, msg: String) {
        onDebugLog("[${DesktopDisbandDiagnosticsFormatter.formatDebugStamp()}] [DISBAND] $msg")
    }

    private fun urlEncode(v: String): String = URLEncoder.encode(v, "UTF-8").replace("+", "%20")
}

internal object DesktopMiniJson {
    fun parseObject(src: String): Map<String, Any?> {
        val p = Parser(src)
        p.skipWs()
        return p.readObject()
    }

    private class Parser(private val s: String) {
        private var idx = 0
        fun skipWs() { while (idx < s.length && s[idx].isWhitespace()) idx++ }

        private fun readValue(): Any? {
            skipWs()
            if (idx >= s.length) return null
            return when (val c = s[idx]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't', 'f' -> if (s.startsWith("true", idx)) { idx += 4; true } else { idx += 5; false }
                'n' -> { idx += 4; null }
                '-', in '0'..'9' -> {
                    val st = idx
                    while (idx < s.length && (s[idx].isDigit() || s[idx] in "-+.eE")) idx++
                    val raw = s.substring(st, idx)
                    if (raw.contains('.') || raw.contains('e') || raw.contains('E')) raw.toDouble() else raw.toLong()
                }
                else -> throw IllegalArgumentException("Unexpected char '$c' at $idx")
            }
        }

        fun readObject(): Map<String, Any?> {
            val map = LinkedHashMap<String, Any?>()
            expect('{'); skipWs()
            if (peek('}')) { idx++; return map }
            while (idx < s.length) {
                skipWs(); val k = readString(); skipWs(); expect(':'); map[k] = readValue(); skipWs()
                if (peek(',')) idx++ else if (peek('}')) { idx++; break } else break
            }
            return map
        }

        private fun readArray(): List<Any?> {
            val list = mutableListOf<Any?>()
            expect('['); skipWs()
            if (peek(']')) { idx++; return list }
            while (idx < s.length) {
                list += readValue(); skipWs()
                if (peek(',')) idx++ else if (peek(']')) { idx++; break } else break
            }
            return list
        }

        private fun readString(): String {
            expect('"'); val out = StringBuilder()
            while (idx < s.length) {
                val c = s[idx++]
                if (c == '"') return out.toString()
                if (c == '\\' && idx < s.length) {
                    when (val esc = s[idx++]) {
                        '"', '\\', '/' -> out.append(esc)
                        'b' -> out.append('\b'); 'f' -> out.append('\u000C')
                        'n' -> out.append('\n'); 'r' -> out.append('\r'); 't' -> out.append('\t')
                        'u' -> if (idx + 4 <= s.length) { out.append(s.substring(idx, idx + 4).toInt(16).toChar()); idx += 4 }
                        else -> out.append(esc)
                    }
                } else out.append(c)
            }
            return out.toString()
        }

        private fun peek(c: Char): Boolean = idx < s.length && s[idx] == c
        private fun expect(c: Char) { if (idx >= s.length || s[idx] != c) throw IllegalArgumentException("Expected '$c' at $idx"); idx++ }
    }
}
