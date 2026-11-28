package com.example.stems

import com.example.audio.AudioBuffer
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URLEncoder

/**
 * Pure Kotlin client for the MVSEP REST API (`https://mvsep.com/api`).
 *
 * Workflow:
 * 1) Prepares compact audio (`<= 4.2 MB` mono/stereo MP3 or compact WAV) or uses a supplied remote audio `url`.
 * 2) `POST $baseUrl/separation/create` with `multipart/form-data` (`api_token`, `sep_type`, `output_format`,
 *    optional `add_opt1`, and either `audiofile` or `url`). Returns `data.hash`.
 * 3) Polls `GET $baseUrl/separation/get?hash=...&api_token=...` with transient retry (`429/502/503/504`)
 *    until `data.status == "done"` (or `failed`/`error`).
 * 4) Downloads each file in `data.files` and auto-decodes WAV or MP3 stems into [SeparatedStemTrack].
 */
class MvsepApiClient(
    private val transport: DisbandHttpTransport = HttpUrlConnectionDisbandTransport(),
    private val mediaPrepClient: DisbandApiClient = DisbandApiClient(transport)
) {

    fun separateAndDownloadStems(
        baseUrl: String,
        apiToken: String,
        sourceBuffer: AudioBuffer,
        sepType: Int,
        outputFormat: MvsepOutputFormat = MvsepOutputFormat.WAV_16,
        uploadEncoding: StemUploadEncoding = StemUploadEncoding.AUTO_COMPACT,
        addOpt1: Int? = null,
        remoteAudioUrl: String = "",
        maxPollAttempts: Int = 60,
        pollIntervalMs: Long = 2_000L,
        isCancelled: () -> Boolean = { false },
        onDebugLog: (String) -> Unit = {},
        onStatusUpdate: (jobId: String?, status: String, charge: Int?) -> Unit = { _, _, _ -> }
    ): Pair<DisbandJobResponse, List<SeparatedStemTrack>> {
        if (isCancelled()) throw InterruptedException("MVSEP stem separation cancelled")
        val cleanBase = baseUrl.trim().trimEnd('/')
        val cleanRemoteUrl = remoteAudioUrl.trim()

        val boundary = "----Samplfie2MvsepBoundary${System.nanoTime().toString(16)}"
        val fields = linkedMapOf(
            "api_token" to apiToken,
            "sep_type" to sepType.toString(),
            "output_format" to outputFormat.apiCode
        )
        if (addOpt1 != null) {
            fields["add_opt1"] = addOpt1.toString()
        }

        val multipartBytes: ByteArray
        val payloadSummary: String
        if (cleanRemoteUrl.startsWith("http://") || cleanRemoteUrl.startsWith("https://")) {
            fields["url"] = cleanRemoteUrl
            multipartBytes = buildMultipartBody(boundary, fields, null)
            payloadSummary = "REMOTE URL ($cleanRemoteUrl)"
        } else {
            val prepared = mediaPrepClient.prepareUploadPayload(
                sourceBuffer = sourceBuffer,
                preferCompressedMp3 = uploadEncoding == StemUploadEncoding.MP3_STEREO || uploadEncoding == StemUploadEncoding.MP3_MONO,
                uploadEncoding = uploadEncoding
            )
            multipartBytes = buildMultipartBody(boundary, fields, prepared)
            payloadSummary = "${prepared.summaryLabel} (${prepared.fileName}, ${multipartBytes.size}B multipart)"
        }

        emitLog(onDebugLog, "PREPARED sep_type=$sepType fmt=${outputFormat.label}: $payloadSummary")
        onStatusUpdate(null, "MVSEP UPLOADING (${multipartBytes.size / 1024}KB)", null)

        val createUrl = "$cleanBase/separation/create"
        val createHeaders = linkedMapOf(
            "Content-Type" to "multipart/form-data; boundary=$boundary",
            "Accept" to "application/json"
        )
        emitLog(onDebugLog, "HTTP -> POST $createUrl (${multipartBytes.size} bytes)")
        val tCreate = System.currentTimeMillis()
        val createResp = executeWithDiagnostics(
            stage = "MVSEP_CREATE",
            method = "POST",
            url = createUrl,
            headers = createHeaders,
            body = multipartBytes,
            readTimeoutMs = 120_000
        )
        val createText = String(createResp.body, Charsets.UTF_8)
        emitLog(onDebugLog, "HTTP <- ${createResp.statusCode} (${System.currentTimeMillis() - tCreate}ms): ${createText.take(400)}")

        if (createResp.statusCode !in 200..299) {
            val summary = "MVSEP create failed (HTTP ${createResp.statusCode}): ${createText.take(240).ifBlank { createResp.statusMessage }}"
            val diag = DisbandDiagnosticsFormatter.formatHttpExchange(
                stage = "MVSEP_CREATE",
                method = "POST",
                url = createUrl,
                requestHeaders = createHeaders,
                requestBody = multipartBytes,
                response = createResp,
                errorSummary = summary,
                title = "MVSEP ERROR DIAGNOSTICS"
            )
            throw DisbandApiException(createResp.statusCode, summary, diag)
        }

        val createJson = runCatching { MiniJson.parseObject(createText) }.getOrElse { parseErr ->
            val summary = "Invalid JSON from MVSEP create: ${parseErr.message}"
            val diag = DisbandDiagnosticsFormatter.formatHttpExchange(
                stage = "MVSEP_CREATE (JSON_PARSE)",
                method = "POST",
                url = createUrl,
                requestHeaders = createHeaders,
                requestBody = multipartBytes,
                response = createResp,
                errorSummary = summary,
                cause = parseErr,
                title = "MVSEP ERROR DIAGNOSTICS"
            )
            throw DisbandApiException(createResp.statusCode, summary, diag)
        }

        val createSuccess = createJson["success"] as? Boolean
        @Suppress("UNCHECKED_CAST")
        val createData = (createJson["data"] as? Map<String, Any?>) ?: createJson
        val hash = (createData["hash"] as? String)
            ?: (createJson["hash"] as? String)
            ?: ""
        if (createSuccess == false || hash.isBlank()) {
            val errMsg = (createData["message"] as? String)
                ?: (createJson["message"] as? String)
                ?: (createJson["error"] as? String)
                ?: "MVSEP did not return a job hash"
            val diag = DisbandDiagnosticsFormatter.formatHttpExchange(
                stage = "MVSEP_CREATE (REJECTED)",
                method = "POST",
                url = createUrl,
                requestHeaders = createHeaders,
                requestBody = multipartBytes,
                response = createResp,
                errorSummary = errMsg,
                title = "MVSEP ERROR DIAGNOSTICS"
            )
            throw DisbandApiException(createResp.statusCode, errMsg, diag)
        }

        emitLog(onDebugLog, "JOB CREATED hash=$hash")
        onStatusUpdate(hash, "QUEUED", null)

        var currentStatus = "waiting"
        var jobResp = DisbandJobResponse(
            id = hash,
            status = currentStatus,
            charge = null,
            durationSec = sourceBuffer.durationSeconds,
            error = null,
            stemRefs = emptyList()
        )

        var polls = 0
        while (!isTerminalStatus(currentStatus) && polls < maxPollAttempts) {
            if (isCancelled()) throw InterruptedException("MVSEP stem separation cancelled")
            if (polls > 0 && pollIntervalMs > 0L) {
                var slept = 0L
                while (slept < pollIntervalMs) {
                    if (isCancelled()) throw InterruptedException("MVSEP stem separation cancelled")
                    val step = minOf(100L, pollIntervalMs - slept)
                    Thread.sleep(step)
                    slept += step
                }
            }
            polls++
            jobResp = pollJobOnce(
                baseUrl = cleanBase,
                apiToken = apiToken,
                hash = hash,
                defaultFormat = outputFormat.ext,
                onDebugLog = onDebugLog
            )
            currentStatus = jobResp.status
            onStatusUpdate(hash, currentStatus.uppercase(), jobResp.charge)
        }

        if (isCancelled()) throw InterruptedException("MVSEP stem separation cancelled")
        if (isFailureStatus(currentStatus)) {
            val summary = jobResp.error ?: "MVSEP job $hash failed ($currentStatus)"
            emitLog(onDebugLog, "ERROR terminal status=$currentStatus: $summary")
            throw DisbandApiException(500, summary, jobResp.rawDiagnostics ?: summary)
        }
        if (!isSuccessStatus(currentStatus)) {
            val summary = "MVSEP job $hash timed out ($currentStatus)"
            emitLog(onDebugLog, "TIMEOUT status=$currentStatus")
            throw DisbandApiException(504, summary, jobResp.rawDiagnostics ?: summary)
        }

        val refs = jobResp.stemRefs
        if (refs.isEmpty()) {
            val msg = "MVSEP job $hash finished ($currentStatus) with zero stem file URLs"
            throw DisbandApiException(500, msg, jobResp.rawDiagnostics ?: msg)
        }

        val tracks = mutableListOf<SeparatedStemTrack>()
        for (ref in refs) {
            if (isCancelled()) throw InterruptedException("MVSEP stem separation cancelled")
            val dlUrl = ref.url?.takeIf { it.startsWith("http") } ?: continue
            onStatusUpdate(hash, "DOWNLOADING ${ref.stemId.uppercase()}", 0)
            val dlHeaders = linkedMapOf("Accept" to "*/*")
            emitLog(onDebugLog, "HTTP -> GET $dlUrl (stem=${ref.stemId})")
            val tDl = System.currentTimeMillis()
            val dlResp = executeWithDiagnostics(
                stage = "MVSEP_DOWNLOAD (${ref.stemId})",
                method = "GET",
                url = dlUrl,
                headers = dlHeaders,
                body = null,
                readTimeoutMs = 120_000
            )
            emitLog(onDebugLog, "HTTP <- ${dlResp.statusCode} stem '${ref.stemId}' (${dlResp.body.size} bytes in ${System.currentTimeMillis() - tDl}ms)")
            if (dlResp.statusCode !in 200..299) {
                val errBody = String(dlResp.body, Charsets.UTF_8)
                val summary = "MVSEP download failed for '${ref.stemId}' (HTTP ${dlResp.statusCode}): ${errBody.take(200)}"
                val diag = DisbandDiagnosticsFormatter.formatHttpExchange(
                    stage = "MVSEP_DOWNLOAD (${ref.stemId})",
                    method = "GET",
                    url = dlUrl,
                    requestHeaders = dlHeaders,
                    requestBody = null,
                    response = dlResp,
                    errorSummary = summary,
                    title = "MVSEP ERROR DIAGNOSTICS"
                )
                throw DisbandApiException(dlResp.statusCode, summary, diag)
            }
            val decoded = mediaPrepClient.decodeDownloadedStemAudio(
                rawStemBytes = dlResp.body,
                stemId = ref.stemId,
                formatHint = ref.format,
                baseName = sourceBuffer.name,
                onDebugLog = onDebugLog
            )
            tracks += SeparatedStemTrack(
                stemId = ref.stemId,
                label = ref.stemId.replace('_', ' ').replaceFirstChar { it.uppercaseChar() },
                format = ref.format,
                buffer = decoded,
                sizeBytes = dlResp.body.size,
                creditCharge = 0
            )
        }

        emitLog(onDebugLog, "COMPLETE: Decoded ${tracks.size} MVSEP stem(s)")
        return jobResp to tracks
    }

    private fun pollJobOnce(
        baseUrl: String,
        apiToken: String,
        hash: String,
        defaultFormat: String,
        onDebugLog: (String) -> Unit
    ): DisbandJobResponse {
        val getUrl = "$baseUrl/separation/get?hash=${urlEncode(hash)}&api_token=${urlEncode(apiToken)}"
        val maskedUrl = "$baseUrl/separation/get?hash=${urlEncode(hash)}&api_token=***"
        val headers = linkedMapOf("Accept" to "application/json")
        var lastResp: DisbandHttpResponse? = null
        var lastErr: Throwable? = null

        for (retry in 0 until 3) {
            val t0 = System.currentTimeMillis()
            try {
                val resp = transport.request("GET", getUrl, headers, null, 45_000)
                if (resp.statusCode in setOf(429, 502, 503, 504) && retry < 2) {
                    emitLog(onDebugLog, "POLL transient HTTP ${resp.statusCode} -> retry ${retry + 1}/2")
                    Thread.sleep(900L * (retry + 1))
                    lastResp = resp
                    continue
                }
                val text = String(resp.body, Charsets.UTF_8)
                emitLog(onDebugLog, "POLL <- HTTP ${resp.statusCode} (${System.currentTimeMillis() - t0}ms): ${text.take(360)}")
                if (resp.statusCode !in 200..299) {
                    val summary = "MVSEP poll failed (HTTP ${resp.statusCode}): ${text.take(240)}"
                    val diag = DisbandDiagnosticsFormatter.formatHttpExchange(
                        stage = "MVSEP_POLL",
                        method = "GET",
                        url = maskedUrl,
                        requestHeaders = headers,
                        requestBody = null,
                        response = resp,
                        errorSummary = summary,
                        title = "MVSEP ERROR DIAGNOSTICS"
                    )
                    throw DisbandApiException(resp.statusCode, summary, diag)
                }
                val root = runCatching { MiniJson.parseObject(text) }.getOrElse { err ->
                    val summary = "Invalid JSON from MVSEP get: ${err.message}"
                    val diag = DisbandDiagnosticsFormatter.formatHttpExchange(
                        stage = "MVSEP_POLL (JSON_PARSE)",
                        method = "GET",
                        url = maskedUrl,
                        requestHeaders = headers,
                        requestBody = null,
                        response = resp,
                        errorSummary = summary,
                        cause = err,
                        title = "MVSEP ERROR DIAGNOSTICS"
                    )
                    throw DisbandApiException(resp.statusCode, summary, diag)
                }
                @Suppress("UNCHECKED_CAST")
                val data = (root["data"] as? Map<String, Any?>) ?: root
                val rawStatus = (data["status"] as? String) ?: (root["status"] as? String) ?: "waiting"
                val queuePos = (data["queue_position"] as? Number)?.toInt()
                val displayStatus = if (queuePos != null && !isTerminalStatus(rawStatus)) {
                    "$rawStatus (queue #$queuePos)"
                } else {
                    rawStatus
                }
                val errStr = (data["message"] as? String)
                    ?: (data["error"] as? String)
                    ?: (root["error"] as? String)

                val refs = mutableListOf<DisbandStemFileRef>()
                val filesList = data["files"] as? List<*>
                filesList?.forEachIndexed { idx, item ->
                    val fMap = item as? Map<*, *> ?: return@forEachIndexed
                    val urlStr = fMap["url"]?.toString()?.trim().orEmpty()
                    if (urlStr.isBlank()) return@forEachIndexed
                    val rawStem = (fMap["stem"] as? String)
                        ?: (fMap["type"] as? String)
                        ?: (fMap["name"] as? String)?.substringBeforeLast('.')
                        ?: "stem_${idx + 1}"
                    val cleanStemId = rawStem.lowercase()
                        .replace(Regex("[^a-z0-9_]+"), "_")
                        .trim('_')
                        .ifBlank { "stem_${idx + 1}" }
                    val ext = urlStr.substringBefore('?').substringAfterLast('.', defaultFormat).lowercase()
                    val size = (fMap["size"] as? Number)?.toInt() ?: (fMap["bytes"] as? Number)?.toInt() ?: 0
                    refs += DisbandStemFileRef(cleanStemId, ext.ifBlank { defaultFormat }, urlStr, size)
                }

                val rawDiag = DisbandDiagnosticsFormatter.formatHttpExchange(
                    stage = "MVSEP_POLL ($displayStatus)",
                    method = "GET",
                    url = maskedUrl,
                    requestHeaders = headers,
                    requestBody = null,
                    response = resp,
                    errorSummary = errStr ?: "MVSEP $hash status=$displayStatus",
                    title = "MVSEP DIAGNOSTICS"
                )
                return DisbandJobResponse(
                    id = hash,
                    status = rawStatus,
                    charge = null,
                    durationSec = null,
                    error = errStr,
                    stemRefs = refs,
                    rawDiagnostics = rawDiag
                )
            } catch (ie: InterruptedException) {
                throw ie
            } catch (ex: DisbandApiException) {
                throw ex
            } catch (t: Throwable) {
                lastErr = t
                if ((t is SocketTimeoutException || t is IOException) && retry < 2) {
                    emitLog(onDebugLog, "POLL transient transport (${t.message}) -> retry ${retry + 1}/2")
                    Thread.sleep(900L * (retry + 1))
                    continue
                }
                val summary = "Transport error at MVSEP_POLL: ${t.message ?: t::class.java.simpleName}"
                val diag = DisbandDiagnosticsFormatter.formatHttpExchange(
                    stage = "MVSEP_POLL",
                    method = "GET",
                    url = maskedUrl,
                    requestHeaders = headers,
                    requestBody = null,
                    response = lastResp,
                    errorSummary = summary,
                    cause = t,
                    title = "MVSEP ERROR DIAGNOSTICS"
                )
                throw DisbandApiException(-1, summary, diag)
            }
        }
        throw DisbandApiException(-1, "MVSEP poll failed: ${lastErr?.message}", lastErr?.stackTraceToString().orEmpty())
    }

    private fun buildMultipartBody(
        boundary: String,
        fields: Map<String, String>,
        fileUpload: DisbandPreparedUpload?
    ): ByteArray {
        val baos = ByteArrayOutputStream()
        fields.forEach { (k, v) ->
            baos.write("--$boundary\r\n".toByteArray(Charsets.UTF_8))
            baos.write("Content-Disposition: form-data; name=\"$k\"\r\n\r\n".toByteArray(Charsets.UTF_8))
            baos.write(v.toByteArray(Charsets.UTF_8))
            baos.write("\r\n".toByteArray(Charsets.UTF_8))
        }
        if (fileUpload != null) {
            baos.write("--$boundary\r\n".toByteArray(Charsets.UTF_8))
            baos.write("Content-Disposition: form-data; name=\"audiofile\"; filename=\"${fileUpload.fileName}\"\r\n".toByteArray(Charsets.UTF_8))
            baos.write("Content-Type: ${fileUpload.contentType}\r\n\r\n".toByteArray(Charsets.UTF_8))
            baos.write(fileUpload.bytes)
            baos.write("\r\n".toByteArray(Charsets.UTF_8))
        }
        baos.write("--$boundary--\r\n".toByteArray(Charsets.UTF_8))
        return baos.toByteArray()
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
            transport.request(method, url, headers, body, readTimeoutMs)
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
                cause = t,
                title = "MVSEP ERROR DIAGNOSTICS"
            )
            throw DisbandApiException(-1, summary, diag)
        }
    }

    private fun isSuccessStatus(status: String): Boolean = when (status.lowercase()) {
        "done", "ready", "completed", "finished", "succeeded" -> true
        else -> false
    }

    private fun isFailureStatus(status: String): Boolean = when (status.lowercase()) {
        "failed", "error", "cancelled", "rejected" -> true
        else -> false
    }

    private fun isTerminalStatus(status: String): Boolean = isSuccessStatus(status) || isFailureStatus(status)

    private fun emitLog(onDebugLog: (String) -> Unit, msg: String) {
        onDebugLog("[${DisbandDiagnosticsFormatter.formatDebugStamp()}] [MVSEP] $msg")
    }

    private fun urlEncode(v: String): String = URLEncoder.encode(v, "UTF-8").replace("+", "%20")
}
