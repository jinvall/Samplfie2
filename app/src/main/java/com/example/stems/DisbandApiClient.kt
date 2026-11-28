package com.example.stems

import com.example.audio.AudioBuffer
import com.example.audio.AudioSampleFormat
import com.example.audio.Mp3Jump3rDecoder
import com.example.audio.WavCodec
import de.sciss.jump3r.Main as LameMain
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URLEncoder
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DisbandHttpResponse(
    val statusCode: Int,
    val body: ByteArray,
    val headers: Map<String, List<String>> = emptyMap(),
    val statusMessage: String = ""
)

/**
 * Abstracted HTTP transport so production code uses HttpURLConnection and JVM tests can run
 * against either a loopback HttpServer or an in-memory fake transport.
 */
interface DisbandHttpTransport {
    fun request(
        method: String,
        url: String,
        headers: Map<String, String>,
        body: ByteArray? = null,
        readTimeoutMs: Int = 65_000
    ): DisbandHttpResponse
}

class HttpUrlConnectionDisbandTransport : DisbandHttpTransport {
    override fun request(
        method: String,
        url: String,
        headers: Map<String, String>,
        body: ByteArray?,
        readTimeoutMs: Int
    ): DisbandHttpResponse {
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
            if (body != null) {
                conn.outputStream.use { it.write(body) }
            }
            val code = conn.responseCode
            val statusMsg = runCatching { conn.responseMessage.orEmpty() }.getOrDefault("")
            val respHeaders = linkedMapOf<String, List<String>>()
            runCatching { conn.headerFields }.getOrNull()?.forEach { (k, v) ->
                val key = k ?: "Status-Line"
                respHeaders[key] = v ?: emptyList()
            }
            val stream: InputStream? = if (code in 200..399) conn.inputStream else conn.errorStream
            val bytes = stream?.use { it.readBytes() } ?: ByteArray(0)
            return DisbandHttpResponse(code, bytes, respHeaders, statusMsg)
        } finally {
            conn.disconnect()
        }
    }
}

data class DisbandStemFileRef(
    val stemId: String,
    val format: String,
    val url: String?,
    val bytes: Int
)

data class DisbandJobResponse(
    val id: String,
    val status: String,
    val charge: Int?,
    val durationSec: Float?,
    val error: String?,
    val stemRefs: List<DisbandStemFileRef>,
    val uploadUrl: String? = null,
    val rawDiagnostics: String? = null
)

data class DisbandPreparedUpload(
    val bytes: ByteArray,
    val fileName: String,
    val contentType: String,
    val summaryLabel: String = "${bytes.size / 1024}KB"
)

class DisbandApiException(
    val httpCode: Int,
    message: String,
    val fullDiagnostics: String = message
) : RuntimeException(message)

internal object DisbandDiagnosticsFormatter {
    fun formatHttpExchange(
        stage: String,
        method: String,
        url: String,
        requestHeaders: Map<String, String>,
        requestBody: ByteArray?,
        response: DisbandHttpResponse?,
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
            val bb = ByteBuffer.wrap(body).order(ByteOrder.LITTLE_ENDIAN)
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
                    appendLine("  Full payload (base64): ${encodeBase64(body)}")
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
                    appendLine("  Full payload (base64): ${encodeBase64(body)}")
                }
            }.trimEnd()
        }

        // Multipart inspection (preserve readable field headers without flooding multi-MB binary part)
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
                    appendLine("  Full payload (base64): ${encodeBase64(body)}")
                }
            }.trimEnd()
        }
    }

    private fun encodeBase64(data: ByteArray): String {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        val out = StringBuilder(((data.size + 2) / 3) * 4)
        var i = 0
        while (i < data.size) {
            val b0 = data[i].toInt() and 0xFF
            val hasB1 = i + 1 < data.size
            val hasB2 = i + 2 < data.size
            val b1 = if (hasB1) data[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) data[i + 2].toInt() and 0xFF else 0
            val triple = (b0 shl 16) or (b1 shl 8) or b2
            out.append(alphabet[(triple ushr 18) and 0x3F])
            out.append(alphabet[(triple ushr 12) and 0x3F])
            out.append(if (hasB1) alphabet[(triple ushr 6) and 0x3F] else '=')
            out.append(if (hasB2) alphabet[triple and 0x3F] else '=')
            i += 3
        }
        return out.toString()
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

/**
 * Pure Kotlin client for Disband Audio Stem Separation API (`https://api.disband.io/v1`).
 *
 * Key guarantees:
 * 1) Strict Vercel ("cecrl") 4.5 MB safety ceiling (`<= 4_200_000` bytes) via adaptive stereo -> mono fold-down
 *    + MP3 bitrate ladder (`192k -> 128k -> mono 128k -> mono 96k -> mono 64k`).
 * 2) `uploadUrlOnly = true` (default in booth UI) skips raw binary `POST /separations` altogether,
 *    calling `POST /separations?...&bytes=<len>` (`body = null`) -> `PUT <upload_url>` -> poll `GET /separations/{id}`.
 * 3) Transient poll retry (429/502/503/504/SocketTimeoutException) + WAV/MP3 auto-decode via WavCodec & Mp3Jump3rDecoder.
 */
class DisbandApiClient(
    private val transport: DisbandHttpTransport = HttpUrlConnectionDisbandTransport()
) {
    companion object {
        internal const val MP3_SWITCH_WAV_BYTES = 2_500_000
        internal const val DIRECT_POST_LIMIT_BYTES = 4_200_000
        internal const val MAX_UPLOAD_COMPACT_BYTES = 4_200_000
    }

    fun prepareUploadPayload(
        sourceBuffer: AudioBuffer,
        preferCompressedMp3: Boolean = false,
        mp3BitrateKbps: Int = 192,
        uploadEncoding: StemUploadEncoding = StemUploadEncoding.AUTO_COMPACT,
        maxBytes: Int = MAX_UPLOAD_COMPACT_BYTES
    ): DisbandPreparedUpload {
        val baseName = sourceBuffer.name.ifBlank { "samplfie2_mix" }
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")

        val effectiveMode = when {
            preferCompressedMp3 && uploadEncoding == StemUploadEncoding.AUTO_COMPACT -> StemUploadEncoding.MP3_STEREO
            else -> uploadEncoding
        }

        val stereoWavBytes = WavCodec.encodeToBytes(sourceBuffer, AudioSampleFormat.PCM_16, dither = false)
        val monoBuf by lazy { foldToMonoBuffer(sourceBuffer) }
        val monoWavBytes by lazy {
            if (sourceBuffer.channels == 1) stereoWavBytes
            else WavCodec.encodeToBytes(monoBuf, AudioSampleFormat.PCM_16, dither = false)
        }

        if (effectiveMode == StemUploadEncoding.WAV_MONO) {
            if (monoWavBytes.size <= maxBytes) {
                return DisbandPreparedUpload(
                    bytes = monoWavBytes,
                    fileName = "${baseName}_mono.wav",
                    contentType = "application/octet-stream",
                    summaryLabel = "WAV MONO (${monoBuf.sampleRate}Hz, ${monoWavBytes.size / 1024}KB)"
                )
            }
            // Fall through to mono MP3 if Mono WAV exceeds maxBytes
        }

        if (effectiveMode == StemUploadEncoding.AUTO_COMPACT && stereoWavBytes.size <= MP3_SWITCH_WAV_BYTES) {
            return DisbandPreparedUpload(
                bytes = stereoWavBytes,
                fileName = "$baseName.wav",
                contentType = "application/octet-stream",
                summaryLabel = "WAV ${sourceBuffer.channels}ch (${stereoWavBytes.size / 1024}KB)"
            )
        }

        val candidates = linkedListCandidates(effectiveMode, mp3BitrateKbps)
        var smallestAttempt: DisbandPreparedUpload? = null

        for ((useMono, kbps) in candidates) {
            val wavIn = if (useMono) monoWavBytes else stereoWavBytes
            val bufMeta = if (useMono) monoBuf else sourceBuffer
            val mp3 = encodeMp3BytesOrNull(wavIn, kbps)
            if (mp3 != null && mp3.isNotEmpty()) {
                val suffix = if (useMono) "_mono" else ""
                val cand = DisbandPreparedUpload(
                    bytes = mp3,
                    fileName = "${baseName}${suffix}.mp3",
                    contentType = "audio/mpeg",
                    summaryLabel = "MP3 ${if (useMono) "MONO" else "${bufMeta.channels}ch"} ${kbps}kbps (${mp3.size / 1024}KB)"
                )
                if (smallestAttempt == null || cand.bytes.size < smallestAttempt.bytes.size) {
                    smallestAttempt = cand
                }
                if (cand.bytes.size <= maxBytes) {
                    return cand
                }
            }
        }

        if (smallestAttempt != null) {
            return smallestAttempt
        }
        val fallbackWav = if (effectiveMode == StemUploadEncoding.MP3_MONO || stereoWavBytes.size > maxBytes) monoWavBytes else stereoWavBytes
        val fallbackName = if (fallbackWav === monoWavBytes) "${baseName}_mono.wav" else "$baseName.wav"
        return DisbandPreparedUpload(
            bytes = fallbackWav,
            fileName = fallbackName,
            contentType = "application/octet-stream",
            summaryLabel = "WAV FALLBACK (${fallbackWav.size / 1024}KB)"
        )
    }

    private fun linkedListCandidates(mode: StemUploadEncoding, requestedKbps: Int): List<Pair<Boolean, Int>> = when (mode) {
        StemUploadEncoding.MP3_MONO, StemUploadEncoding.WAV_MONO -> listOf(
            true to requestedKbps.coerceIn(96, 192),
            true to 128,
            true to 96,
            true to 64
        ).distinct()
        StemUploadEncoding.MP3_STEREO -> listOf(
            false to requestedKbps.coerceIn(128, 256),
            false to 128,
            true to 128,
            true to 96,
            true to 64
        ).distinct()
        StemUploadEncoding.AUTO_COMPACT -> listOf(
            false to 192,
            false to 128,
            true to 128,
            true to 96,
            true to 64
        ).distinct()
    }

    internal fun foldToMonoBuffer(src: AudioBuffer): AudioBuffer {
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

    private fun encodeMp3BytesOrNull(wavBytes: ByteArray, bitrateKbps: Int): ByteArray? = runCatching {
        val tmpDir = File(System.getProperty("java.io.tmpdir") ?: "/tmp")
        val inWav = File(tmpDir, "dbnd_in_${System.nanoTime()}.wav")
        val outMp3 = File(tmpDir, "dbnd_out_${System.nanoTime()}.mp3")
        try {
            inWav.writeBytes(wavBytes)
            val code = LameMain().run(
                arrayOf(
                    "--silent",
                    "-b", bitrateKbps.coerceIn(64, 320).toString(),
                    "--cbr",
                    "-q", "2",
                    inWav.absolutePath,
                    outMp3.absolutePath
                )
            )
            if (code == 0 && outMp3.exists() && outMp3.length() > 0L) outMp3.readBytes() else null
        } finally {
            inWav.delete()
            outMp3.delete()
        }
    }.getOrNull()

    fun submitSeparation(
        baseUrl: String,
        apiKey: String,
        stems: List<String>,
        audioBytes: ByteArray,
        fileName: String,
        format: String = "wav",
        contentType: String = "application/octet-stream",
        onDebugLog: (String) -> Unit = {}
    ): DisbandJobResponse {
        require(stems.isNotEmpty()) { "At least one stem ID must be specified" }
        val cleanBase = baseUrl.trim().trimEnd('/')
        val queryParts = mutableListOf<String>()
        stems.forEach { stem -> queryParts += "stems=${urlEncode(stem)}" }
        queryParts += "formats=${urlEncode(format)}"
        queryParts += "name=${urlEncode(fileName)}"
        val url = "$cleanBase/separations?${queryParts.joinToString("&")}"
        val reqHeaders = linkedMapOf(
            "Authorization" to "Bearer $apiKey",
            "Content-Type" to contentType,
            "Accept" to "application/json"
        )

        emitLog(onDebugLog, "HTTP -> POST $url (body=${audioBytes.size} bytes, headers=[${DisbandDiagnosticsFormatter.redactHeadersForLog(reqHeaders)}])")
        val t0 = System.currentTimeMillis()
        val resp = executeWithDiagnostics(
            stage = "SUBMIT_SEPARATION",
            method = "POST",
            url = url,
            headers = reqHeaders,
            body = audioBytes,
            readTimeoutMs = 90_000
        )
        emitLog(onDebugLog, "HTTP <- ${resp.statusCode} ${resp.statusMessage} (${System.currentTimeMillis() - t0}ms, ${resp.body.size}B): ${String(resp.body, Charsets.UTF_8).take(400)}")
        return parseJobOrThrow(
            stage = "SUBMIT_SEPARATION",
            method = "POST",
            url = url,
            reqHeaders = reqHeaders,
            reqBody = audioBytes,
            resp = resp,
            requestedStems = stems,
            format = format,
            baseUrl = cleanBase
        )
    }

    fun submitRemoteUrlSeparation(
        baseUrl: String,
        apiKey: String,
        stems: List<String>,
        remoteAudioUrl: String,
        fileName: String,
        format: String = "wav",
        onDebugLog: (String) -> Unit = {}
    ): DisbandJobResponse {
        require(stems.isNotEmpty()) { "At least one stem ID must be specified" }
        val cleanBase = baseUrl.trim().trimEnd('/')
        val queryParts = mutableListOf<String>()
        stems.forEach { stem -> queryParts += "stems=${urlEncode(stem)}" }
        queryParts += "formats=${urlEncode(format)}"
        queryParts += "name=${urlEncode(fileName)}"
        queryParts += "url=${urlEncode(remoteAudioUrl.trim())}"
        val url = "$cleanBase/separations?${queryParts.joinToString("&")}"
        val reqHeaders = linkedMapOf(
            "Authorization" to "Bearer $apiKey",
            "Accept" to "application/json"
        )
        emitLog(onDebugLog, "HTTP -> POST $url (REMOTE URL ONLY, body=0 bytes)")
        val t0 = System.currentTimeMillis()
        val resp = executeWithDiagnostics(
            stage = "SUBMIT_REMOTE_URL",
            method = "POST",
            url = url,
            headers = reqHeaders,
            body = null,
            readTimeoutMs = 60_000
        )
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
    ): DisbandJobResponse {
        require(stems.isNotEmpty()) { "At least one stem ID must be specified" }
        val cleanBase = baseUrl.trim().trimEnd('/')
        val queryParts = mutableListOf<String>()
        stems.forEach { stem -> queryParts += "stems=${urlEncode(stem)}" }
        queryParts += "formats=${urlEncode(format)}"
        queryParts += "name=${urlEncode(fileName)}"
        queryParts += "bytes=$byteSize"
        val url = "$cleanBase/separations?${queryParts.joinToString("&")}"
        val reqHeaders = linkedMapOf(
            "Authorization" to "Bearer $apiKey",
            "Accept" to "application/json"
        )
        emitLog(onDebugLog, "HTTP -> POST $url (RESERVE UPLOAD URL ONLY, bytes=$byteSize, body=0)")
        val t0 = System.currentTimeMillis()
        val resp = executeWithDiagnostics(
            stage = "RESERVE_UPLOAD",
            method = "POST",
            url = url,
            headers = reqHeaders,
            body = null,
            readTimeoutMs = 45_000
        )
        emitLog(onDebugLog, "HTTP <- ${resp.statusCode} ${resp.statusMessage} (${System.currentTimeMillis() - t0}ms): ${String(resp.body, Charsets.UTF_8).take(500)}")
        return parseJobOrThrow(
            stage = "RESERVE_UPLOAD",
            method = "POST",
            url = url,
            reqHeaders = reqHeaders,
            reqBody = null,
            resp = resp,
            requestedStems = stems,
            format = format,
            baseUrl = cleanBase
        )
    }

    fun uploadToReservedUrl(
        uploadUrl: String,
        audioBytes: ByteArray,
        contentType: String = "application/octet-stream",
        onDebugLog: (String) -> Unit = {}
    ) {
        val reqHeaders = linkedMapOf("Content-Type" to contentType)
        emitLog(onDebugLog, "HTTP -> PUT $uploadUrl (${audioBytes.size} bytes, Content-Type=$contentType)")
        val t0 = System.currentTimeMillis()
        val resp = executeWithDiagnostics(
            stage = "PUT_RESERVED_UPLOAD",
            method = "PUT",
            url = uploadUrl,
            headers = reqHeaders,
            body = audioBytes,
            readTimeoutMs = 120_000
        )
        emitLog(onDebugLog, "HTTP <- ${resp.statusCode} ${resp.statusMessage} PUT completed in ${System.currentTimeMillis() - t0}ms")
        if (resp.statusCode !in 200..299) {
            val bodyText = String(resp.body, Charsets.UTF_8)
            val summary = "Reserved upload PUT failed (HTTP ${resp.statusCode}): ${bodyText.ifBlank { resp.statusMessage }}"
            val diag = DisbandDiagnosticsFormatter.formatHttpExchange(
                stage = "PUT_RESERVED_UPLOAD",
                method = "PUT",
                url = uploadUrl,
                requestHeaders = reqHeaders,
                requestBody = audioBytes,
                response = resp,
                errorSummary = summary
            )
            throw DisbandApiException(resp.statusCode, summary, diag)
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
    ): DisbandJobResponse {
        val cleanBase = baseUrl.trim().trimEnd('/')
        val url = "$cleanBase/separations/${urlEncode(jobId)}"
        val reqHeaders = linkedMapOf(
            "Authorization" to "Bearer $apiKey",
            "Accept" to "application/json"
        )
        if (waitSeconds > 0) {
            reqHeaders["Prefer"] = "wait=$waitSeconds"
        }
        val timeoutMs = ((waitSeconds + 15) * 1000).coerceAtLeast(25_000)

        var lastResp: DisbandHttpResponse? = null
        var lastErr: Throwable? = null
        for (retry in 0 until 3) {
            val t0 = System.currentTimeMillis()
            try {
                val resp = transport.request("GET", url, reqHeaders, null, timeoutMs)
                if (resp.statusCode in setOf(429, 502, 503, 504) && retry < 2) {
                    emitLog(onDebugLog, "POLL transient HTTP ${resp.statusCode} (${System.currentTimeMillis() - t0}ms) -> retry ${retry + 1}/2")
                    Thread.sleep(900L * (retry + 1))
                    lastResp = resp
                    continue
                }
                emitLog(onDebugLog, "POLL <- HTTP ${resp.statusCode} (${System.currentTimeMillis() - t0}ms): ${String(resp.body, Charsets.UTF_8).take(320)}")
                return parseJobOrThrow("POLL_STATUS", "GET", url, reqHeaders, null, resp, expectedStems, format, cleanBase)
            } catch (ie: InterruptedException) {
                throw ie
            } catch (ex: DisbandApiException) {
                throw ex
            } catch (t: Throwable) {
                lastErr = t
                val isTransient = t is SocketTimeoutException || t is IOException
                if (isTransient && retry < 2) {
                    emitLog(onDebugLog, "POLL transient transport (${t.message}) -> retry ${retry + 1}/2")
                    Thread.sleep(900L * (retry + 1))
                    continue
                }
                val summary = "Transport error at POLL_STATUS: ${t.message ?: t::class.java.simpleName}"
                val diag = DisbandDiagnosticsFormatter.formatHttpExchange(
                    stage = "POLL_STATUS",
                    method = "GET",
                    url = url,
                    requestHeaders = reqHeaders,
                    requestBody = null,
                    response = lastResp,
                    errorSummary = summary,
                    cause = t
                )
                throw DisbandApiException(-1, summary, diag)
            }
        }
        val resp = lastResp
        if (resp != null) {
            return parseJobOrThrow("POLL_STATUS", "GET", url, reqHeaders, null, resp, expectedStems, format, cleanBase)
        }
        throw DisbandApiException(-1, "Polling failed: ${lastErr?.message}", lastErr?.stackTraceToString().orEmpty())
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
        val targetUrl = explicitUrl?.takeIf { it.startsWith("http") }
            ?: "$cleanBase/separations/${urlEncode(jobId)}/stems/${urlEncode(stemId)}/${urlEncode(format)}"
        val reqHeaders = if (explicitUrl != null && !targetUrl.startsWith(cleanBase)) {
            linkedMapOf("Accept" to "*/*")
        } else {
            linkedMapOf("Authorization" to "Bearer $apiKey")
        }
        emitLog(onDebugLog, "HTTP -> GET $targetUrl (stem=$stemId)")
        val t0 = System.currentTimeMillis()
        val resp = executeWithDiagnostics(
            stage = "DOWNLOAD_STEM ($stemId)",
            method = "GET",
            url = targetUrl,
            headers = reqHeaders,
            body = null,
            readTimeoutMs = 90_000
        )
        emitLog(onDebugLog, "HTTP <- ${resp.statusCode} stem '$stemId' downloaded ${resp.body.size} bytes in ${System.currentTimeMillis() - t0}ms")
        if (resp.statusCode !in 200..299) {
            val fullBody = String(resp.body, Charsets.UTF_8)
            val summary = "Stem download ($stemId) failed (HTTP ${resp.statusCode}): ${fullBody.ifBlank { resp.statusMessage }}"
            val diag = DisbandDiagnosticsFormatter.formatHttpExchange(
                stage = "DOWNLOAD_STEM ($stemId)",
                method = "GET",
                url = targetUrl,
                requestHeaders = reqHeaders,
                requestBody = null,
                response = resp,
                errorSummary = summary
            )
            throw DisbandApiException(resp.statusCode, summary, diag)
        }
        return resp.body
    }

    fun separateAndDownloadStems(
        baseUrl: String,
        apiKey: String,
        stems: List<DisbandStem>,
        sourceBuffer: AudioBuffer,
        maxPollAttempts: Int = 45,
        waitPerPollSec: Int = 20,
        uploadUrlOnly: Boolean = false,
        uploadEncoding: StemUploadEncoding = StemUploadEncoding.AUTO_COMPACT,
        remoteAudioUrl: String = "",
        isCancelled: () -> Boolean = { false },
        onDebugLog: (String) -> Unit = {},
        onStatusUpdate: (jobId: String?, status: String, charge: Int?) -> Unit = { _, _, _ -> }
    ): Pair<DisbandJobResponse, List<SeparatedStemTrack>> {
        if (isCancelled()) throw InterruptedException("Stem separation cancelled")
        val stemIds = stems.map { it.apiId }
        val cleanRemoteUrl = remoteAudioUrl.trim()

        var job = if (cleanRemoteUrl.startsWith("http://") || cleanRemoteUrl.startsWith("https://")) {
            emitLog(onDebugLog, "MODE=REMOTE_URL ($cleanRemoteUrl) stems=$stemIds")
            onStatusUpdate(null, "SUBMITTING REMOTE AUDIO URL", null)
            submitRemoteUrlSeparation(
                baseUrl = baseUrl,
                apiKey = apiKey,
                stems = stemIds,
                remoteAudioUrl = cleanRemoteUrl,
                fileName = sourceBuffer.name.ifBlank { "remote_audio" },
                format = "wav",
                onDebugLog = onDebugLog
            )
        } else {
            val prepared = prepareUploadPayload(
                sourceBuffer = sourceBuffer,
                preferCompressedMp3 = uploadEncoding == StemUploadEncoding.MP3_STEREO || uploadEncoding == StemUploadEncoding.MP3_MONO,
                uploadEncoding = uploadEncoding
            )
            emitLog(
                onDebugLog,
                "PREPARED PAYLOAD: ${prepared.summaryLabel}, file=${prepared.fileName}, bytes=${prepared.bytes.size}, mode=${if (uploadUrlOnly) "UPLOAD_URL_ONLY" else "DIRECT_OR_FALLBACK"}"
            )
            if (uploadUrlOnly || prepared.bytes.size > DIRECT_POST_LIMIT_BYTES) {
                submitViaReservedUpload(baseUrl, apiKey, stemIds, prepared, onStatusUpdate, onDebugLog = onDebugLog)
            } else {
                onStatusUpdate(null, "UPLOADING ${prepared.bytes.size / 1024}KB (${prepared.fileName.substringAfterLast('.').uppercase()})", null)
                try {
                    submitSeparation(
                        baseUrl = baseUrl,
                        apiKey = apiKey,
                        stems = stemIds,
                        audioBytes = prepared.bytes,
                        fileName = prepared.fileName,
                        format = "wav",
                        contentType = prepared.contentType,
                        onDebugLog = onDebugLog
                    )
                } catch (ex: DisbandApiException) {
                    if (ex.httpCode != 413) throw ex
                    emitLog(onDebugLog, "HTTP 413 on direct POST -> compacting to MONO/MP3 <=4.2MB and switching to Reserved Upload URL")
                    val compact = if (prepared.bytes.size > 3_500_000 || !prepared.fileName.endsWith(".mp3", ignoreCase = true)) {
                        prepareUploadPayload(sourceBuffer, preferCompressedMp3 = true, mp3BitrateKbps = 128, uploadEncoding = StemUploadEncoding.MP3_MONO)
                    } else {
                        prepared
                    }
                    submitViaReservedUpload(baseUrl, apiKey, stemIds, compact, onStatusUpdate, prior413Exception = ex, onDebugLog = onDebugLog)
                }
            }
        }
        onStatusUpdate(job.id, job.status.uppercase(), job.charge)
        emitLog(onDebugLog, "JOB ACCEPTED id=${job.id}, initialStatus=${job.status}, charge=${job.charge}")

        var polls = 0
        while (!isTerminalStatus(job.status) && polls < maxPollAttempts) {
            if (isCancelled()) throw InterruptedException("Stem separation cancelled")
            polls++
            emitLog(onDebugLog, "Polling Disband job=${job.id} (attempt $polls/$maxPollAttempts, status=${job.status})")
            val t0 = System.currentTimeMillis()
            job = pollSeparationStatus(
                baseUrl = baseUrl,
                apiKey = apiKey,
                jobId = job.id,
                waitSeconds = waitPerPollSec,
                expectedStems = stemIds,
                format = "wav",
                onDebugLog = onDebugLog
            )
            onStatusUpdate(job.id, job.status.uppercase(), job.charge)
            val elapsed = System.currentTimeMillis() - t0
            if (!isTerminalStatus(job.status) && elapsed < 500L) {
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
            throw DisbandApiException(500, summary, job.rawDiagnostics ?: summary)
        }
        if (!isSuccessStatus(job.status)) {
            val summary = "Disband job ${job.id} timed out (${job.status})"
            emitLog(onDebugLog, "TIMEOUT status=${job.status}")
            throw DisbandApiException(504, summary, job.rawDiagnostics ?: summary)
        }

        val charge = job.charge ?: 0
        val out = mutableListOf<SeparatedStemTrack>()
        val refs = if (job.stemRefs.isNotEmpty()) {
            job.stemRefs
        } else {
            stemIds.map { id -> DisbandStemFileRef(id, "wav", null, 0) }
        }

        for (ref in refs) {
            if (isCancelled()) throw InterruptedException("Stem separation cancelled")
            onStatusUpdate(job.id, "DOWNLOADING ${ref.stemId.uppercase()}", charge)
            val rawStemBytes = downloadStemAudio(
                baseUrl = baseUrl,
                apiKey = apiKey,
                jobId = job.id,
                stemId = ref.stemId,
                format = ref.format,
                explicitUrl = ref.url,
                onDebugLog = onDebugLog
            )
            val decoded = decodeDownloadedStemAudio(
                rawStemBytes = rawStemBytes,
                stemId = ref.stemId,
                formatHint = ref.format,
                baseName = sourceBuffer.name,
                onDebugLog = onDebugLog
            )
            val displayLabel = DisbandStem.entries.firstOrNull { it.apiId == ref.stemId }?.label
                ?: ref.stemId.replace('_', ' ').uppercase()
            out += SeparatedStemTrack(
                stemId = ref.stemId,
                label = displayLabel,
                format = ref.format,
                buffer = decoded,
                sizeBytes = rawStemBytes.size,
                creditCharge = charge
            )
        }
        emitLog(onDebugLog, "COMPLETE: Decoded ${out.size} stem(s) successfully")
        return job to out
    }

    internal fun decodeDownloadedStemAudio(
        rawStemBytes: ByteArray,
        stemId: String,
        formatHint: String,
        baseName: String,
        onDebugLog: (String) -> Unit = {}
    ): AudioBuffer {
        val trackName = "${baseName.ifBlank { "stem" }}_$stemId"
        val isWavHeader = rawStemBytes.size >= 12 &&
            rawStemBytes[0] == 'R'.code.toByte() && rawStemBytes[1] == 'I'.code.toByte() &&
            rawStemBytes[2] == 'F'.code.toByte() && rawStemBytes[3] == 'F'.code.toByte()
        if (isWavHeader) {
            val wavRes = runCatching { WavCodec.readWav(rawStemBytes, name = trackName) }
            if (wavRes.isSuccess) {
                val buf = wavRes.getOrThrow()
                emitLog(onDebugLog, "DECODED WAV stem '$stemId': ${buf.sampleRate}Hz ${buf.channels}ch ${"%.2f".format(buf.durationSeconds)}s")
                return buf
            }
        }
        if (Mp3Jump3rDecoder.isLikelyMp3(rawStemBytes, "$stemId.$formatHint") || formatHint.equals("mp3", ignoreCase = true)) {
            val mp3Res = Mp3Jump3rDecoder.decodeMp3Bytes(rawStemBytes, trackName)
            if (mp3Res.isSuccess) {
                val buf = mp3Res.getOrThrow().buffer
                emitLog(onDebugLog, "DECODED MP3 stem '$stemId': ${buf.sampleRate}Hz ${buf.channels}ch ${"%.2f".format(buf.durationSeconds)}s")
                return buf
            }
        }
        return runCatching {
            WavCodec.readWav(rawStemBytes, name = trackName)
        }.getOrElse { wavErr ->
            val mp3Fallback = Mp3Jump3rDecoder.decodeMp3Bytes(rawStemBytes, trackName)
            if (mp3Fallback.isSuccess) {
                return mp3Fallback.getOrThrow().buffer
            }
            val mp3Err = mp3Fallback.exceptionOrNull()?.message
            val summary = "Decoded audio error for stem '$stemId': WAV(${wavErr.message}) / MP3(${mp3Err ?: "N/A"})"
            val textBody = String(rawStemBytes.copyOfRange(0, minOf(rawStemBytes.size, 8192)), Charsets.UTF_8)
            val diag = buildString {
                appendLine("=== STEM AUDIO DECODE ERROR ===")
                appendLine("STEM: $stemId (format=$formatHint, ${rawStemBytes.size} bytes)")
                appendLine("WAV ERROR: ${wavErr::class.java.name}: ${wavErr.message}")
                appendLine("MP3 ERROR: ${mp3Err ?: "N/A"}")
                appendLine("RAW BYTES AS UTF-8 (first ${minOf(rawStemBytes.size, 8192)} bytes):")
                appendLine(textBody)
            }
            throw DisbandApiException(500, summary, diag)
        }
    }

    private fun submitViaReservedUpload(
        baseUrl: String,
        apiKey: String,
        stemIds: List<String>,
        payload: DisbandPreparedUpload,
        onStatusUpdate: (jobId: String?, status: String, charge: Int?) -> Unit,
        prior413Exception: DisbandApiException? = null,
        onDebugLog: (String) -> Unit = {}
    ): DisbandJobResponse {
        onStatusUpdate(null, "RESERVING UPLOAD URL (${payload.bytes.size / 1024}KB)", null)
        val reserved = try {
            reserveSeparationUpload(
                baseUrl = baseUrl,
                apiKey = apiKey,
                stems = stemIds,
                byteSize = payload.bytes.size,
                fileName = payload.fileName,
                format = "wav",
                onDebugLog = onDebugLog
            )
        } catch (reserveErr: DisbandApiException) {
            if (prior413Exception != null) {
                val combined = buildString {
                    appendLine(prior413Exception.fullDiagnostics)
                    appendLine()
                    appendLine("=== RESERVED UPLOAD FALLBACK ALSO FAILED ===")
                    appendLine(reserveErr.fullDiagnostics)
                }
                throw DisbandApiException(prior413Exception.httpCode, prior413Exception.message ?: "HTTP 413 Request Too Large", combined)
            }
            throw reserveErr
        }
        val uploadUrl = reserved.uploadUrl?.takeIf { it.startsWith("http") }
        if (uploadUrl == null) {
            if (reserved.id.isNotBlank() && reserved.status.isNotBlank() && !reserved.status.equals("uploading", ignoreCase = true)) {
                emitLog(onDebugLog, "Reserve returned immediate job id=${reserved.id} status=${reserved.status} (no upload_url PUT required)")
                return reserved
            }
            if (prior413Exception != null) throw prior413Exception
            val msg = "Disband reserve response missing upload_url for ${payload.bytes.size} bytes"
            throw DisbandApiException(500, msg, reserved.rawDiagnostics ?: msg)
        }
        onStatusUpdate(reserved.id, "PUT ${payload.bytes.size / 1024}KB -> UPLOAD URL", reserved.charge)
        uploadToReservedUrl(uploadUrl, payload.bytes, payload.contentType, onDebugLog = onDebugLog)
        return reserved
    }

    private fun executeWithDiagnostics(
        stage: String,
        method: String,
        url: String,
        headers: Map<String, String>,
        body: ByteArray?,
        readTimeoutMs: Int
    ): DisbandHttpResponse {
        return try {
            transport.request(
                method = method,
                url = url,
                headers = headers,
                body = body,
                readTimeoutMs = readTimeoutMs
            )
        } catch (ie: InterruptedException) {
            throw ie
        } catch (t: Throwable) {
            if (t is DisbandApiException) throw t
            val summary = "Transport error at $stage: ${t.message ?: t::class.java.simpleName}"
            val diag = DisbandDiagnosticsFormatter.formatHttpExchange(
                stage = stage,
                method = method,
                url = url,
                requestHeaders = headers,
                requestBody = body,
                response = null,
                errorSummary = summary,
                cause = t
            )
            throw DisbandApiException(-1, summary, diag)
        }
    }

    private fun isSuccessStatus(status: String): Boolean = when (status.lowercase()) {
        "ready", "completed", "done", "finished", "succeeded" -> true
        else -> false
    }

    private fun isFailureStatus(status: String): Boolean = when (status.lowercase()) {
        "failed", "error", "cancelled", "rejected" -> true
        else -> false
    }

    private fun isTerminalStatus(status: String): Boolean = isSuccessStatus(status) || isFailureStatus(status)

    private fun parseJobOrThrow(
        stage: String,
        method: String,
        url: String,
        reqHeaders: Map<String, String>,
        reqBody: ByteArray?,
        resp: DisbandHttpResponse,
        requestedStems: List<String>,
        format: String,
        baseUrl: String
    ): DisbandJobResponse {
        val text = String(resp.body, Charsets.UTF_8)
        if (resp.statusCode !in 200..299) {
            val root = runCatching { MiniJson.parseObject(text) }.getOrNull()
            val msg = (root?.get("error") as? String)
                ?: (root?.get("message") as? String)
                ?: text.ifBlank { "HTTP ${resp.statusCode}" }
            val hint = when (resp.statusCode) {
                401, 403 -> "Unauthorized — check DISBAND_API_KEY in Keys & Secrets"
                402 -> "Insufficient Disband credits"
                413 -> "Request Too Large (${reqBody?.size?.div(1024) ?: 0}KB) — enable Upload URL Only, Mono/MP3, or Selection Only"
                else -> "Disband API error (${resp.statusCode})"
            }
            val summary = "$hint: $msg"
            val diag = DisbandDiagnosticsFormatter.formatHttpExchange(
                stage = stage,
                method = method,
                url = url,
                requestHeaders = reqHeaders,
                requestBody = reqBody,
                response = resp,
                errorSummary = summary
            )
            throw DisbandApiException(resp.statusCode, summary, diag)
        }

        val rawJson = runCatching { MiniJson.parseObject(text) }.getOrElse { parseErr ->
            val summary = "Invalid JSON from Disband (${resp.statusCode}): ${parseErr.message}"
            val diag = DisbandDiagnosticsFormatter.formatHttpExchange(
                stage = "$stage (JSON_PARSE)",
                method = method,
                url = url,
                requestHeaders = reqHeaders,
                requestBody = reqBody,
                response = resp,
                errorSummary = summary,
                cause = parseErr
            )
            throw DisbandApiException(resp.statusCode, summary, diag)
        }
        @Suppress("UNCHECKED_CAST")
        val json = ((rawJson["data"] as? Map<String, Any?>)
            ?: (rawJson["job"] as? Map<String, Any?>)
            ?: rawJson)

        val id = (json["id"] as? String)
            ?: (rawJson["id"] as? String)
            ?: ""
        val status = (json["status"] as? String).orEmpty().ifBlank { "queued" }
        val charge = (json["charge"] as? Number)?.toInt()
        val duration = (json["duration"] as? Number)?.toFloat()
        val error = (json["error"] as? String) ?: (rawJson["error"] as? String)
        val uploadUrl = (json["upload_url"] as? String) ?: (json["uploadUrl"] as? String)

        val rawDiag = DisbandDiagnosticsFormatter.formatHttpExchange(
            stage = "$stage (STATUS=$status)",
            method = method,
            url = url,
            requestHeaders = reqHeaders,
            requestBody = reqBody,
            response = resp,
            errorSummary = error ?: "Job $id status=$status"
        )

        val stemRefs = mutableListOf<DisbandStemFileRef>()
        val stemsObj = json["stems"] as? Map<*, *>
        if (stemsObj != null) {
            stemsObj.forEach { (stemKey, formatMapAny) ->
                val stemId = stemKey?.toString() ?: return@forEach
                val formatMap = formatMapAny as? Map<*, *> ?: return@forEach
                val fmtObj = (formatMap[format] as? Map<*, *>)
                    ?: formatMap.values.firstOrNull() as? Map<*, *>
                val fmtKey = if (formatMap[format] != null) format else formatMap.keys.firstOrNull()?.toString() ?: format
                val urlRef = fmtObj?.get("url")?.toString()
                    ?: "$baseUrl/separations/${urlEncode(id)}/stems/${urlEncode(stemId)}/${urlEncode(fmtKey)}"
                val bytes = (fmtObj?.get("bytes") as? Number)?.toInt() ?: 0
                stemRefs += DisbandStemFileRef(stemId, fmtKey, urlRef, bytes)
            }
        } else if (isSuccessStatus(status)) {
            requestedStems.forEach { stemId ->
                stemRefs += DisbandStemFileRef(
                    stemId = stemId,
                    format = format,
                    url = "$baseUrl/separations/${urlEncode(id)}/stems/${urlEncode(stemId)}/${urlEncode(format)}",
                    bytes = 0
                )
            }
        }

        return DisbandJobResponse(
            id = id,
            status = status,
            charge = charge,
            durationSec = duration,
            error = error,
            stemRefs = stemRefs,
            uploadUrl = uploadUrl,
            rawDiagnostics = rawDiag
        )
    }

    private fun emitLog(onDebugLog: (String) -> Unit, msg: String) {
        onDebugLog("[${DisbandDiagnosticsFormatter.formatDebugStamp()}] [DISBAND] $msg")
    }

    private fun urlEncode(v: String): String = URLEncoder.encode(v, "UTF-8").replace("+", "%20")
}

/**
 * Lightweight zero-dependency RFC-8259 JSON parser used identically on Android and Linux Desktop.
 */
object MiniJson {
    fun parseObject(src: String): Map<String, Any?> {
        val p = Parser(src)
        p.skipWs()
        return p.readObject()
    }

    private class Parser(private val s: String) {
        private var idx = 0

        fun skipWs() {
            while (idx < s.length && s[idx].isWhitespace()) idx++
        }

        private fun readValue(): Any? {
            skipWs()
            if (idx >= s.length) return null
            return when (val c = s[idx]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't', 'f' -> readBoolean()
                'n' -> readNull()
                '-', in '0'..'9' -> readNumber()
                else -> throw IllegalArgumentException("Unexpected JSON char '$c' at $idx")
            }
        }

        fun readObject(): Map<String, Any?> {
            val map = LinkedHashMap<String, Any?>()
            expect('{')
            skipWs()
            if (peek('}')) {
                idx++
                return map
            }
            while (idx < s.length) {
                skipWs()
                val key = readString()
                skipWs()
                expect(':')
                val v = readValue()
                map[key] = v
                skipWs()
                if (peek(',')) {
                    idx++
                } else if (peek('}')) {
                    idx++
                    break
                } else {
                    break
                }
            }
            return map
        }

        private fun readArray(): List<Any?> {
            val list = mutableListOf<Any?>()
            expect('[')
            skipWs()
            if (peek(']')) {
                idx++
                return list
            }
            while (idx < s.length) {
                list += readValue()
                skipWs()
                if (peek(',')) {
                    idx++
                } else if (peek(']')) {
                    idx++
                    break
                } else {
                    break
                }
            }
            return list
        }

        private fun readString(): String {
            expect('"')
            val out = StringBuilder()
            while (idx < s.length) {
                val c = s[idx++]
                if (c == '"') return out.toString()
                if (c == '\\' && idx < s.length) {
                    when (val esc = s[idx++]) {
                        '"', '\\', '/' -> out.append(esc)
                        'b' -> out.append('\b')
                        'f' -> out.append('\u000C')
                        'n' -> out.append('\n')
                        'r' -> out.append('\r')
                        't' -> out.append('\t')
                        'u' -> {
                            if (idx + 4 <= s.length) {
                                val code = s.substring(idx, idx + 4).toInt(16)
                                out.append(code.toChar())
                                idx += 4
                            }
                        }
                        else -> out.append(esc)
                    }
                } else {
                    out.append(c)
                }
            }
            return out.toString()
        }

        private fun readNumber(): Number {
            val start = idx
            while (idx < s.length && (s[idx].isDigit() || s[idx] in "-+.eE")) idx++
            val raw = s.substring(start, idx)
            return if (raw.contains('.') || raw.contains('e') || raw.contains('E')) {
                raw.toDouble()
            } else {
                raw.toLong()
            }
        }

        private fun readBoolean(): Boolean {
            return if (s.startsWith("true", idx)) {
                idx += 4; true
            } else {
                idx += 5; false
            }
        }

        private fun readNull(): Any? {
            idx += 4
            return null
        }

        private fun peek(c: Char): Boolean = idx < s.length && s[idx] == c

        private fun expect(c: Char) {
            if (idx >= s.length || s[idx] != c) {
                throw IllegalArgumentException("Expected '$c' at $idx")
            }
            idx++
        }
    }
}
