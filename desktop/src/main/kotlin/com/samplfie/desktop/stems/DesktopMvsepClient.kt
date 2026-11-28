package com.samplfie.desktop.stems

import com.samplfie.desktop.model.DesktopAudioBuffer
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URLEncoder

/**
 * Pure Kotlin client for MVSEP REST API (`https://mvsep.com/api`) on Linux Desktop.
 */
class DesktopMvsepClient(
    private val transport: DesktopDisbandHttpTransport = DesktopHttpUrlTransport(),
    private val mediaPrepClient: DesktopDisbandClient = DesktopDisbandClient(transport)
) {

    fun separateAndDownloadStems(
        baseUrl: String,
        apiToken: String,
        sourceBuffer: DesktopAudioBuffer,
        sepType: Int,
        outputFormat: DesktopMvsepOutputFormat = DesktopMvsepOutputFormat.WAV_16,
        uploadEncoding: DesktopStemUploadEncoding = DesktopStemUploadEncoding.AUTO_COMPACT,
        addOpt1: Int? = null,
        remoteAudioUrl: String = "",
        maxPollAttempts: Int = 60,
        pollIntervalMs: Long = 2_000L,
        isCancelled: () -> Boolean = { false },
        onDebugLog: (String) -> Unit = {},
        onStatus: (jobId: String?, status: String, charge: Int?) -> Unit = { _, _, _ -> }
    ): Pair<DesktopDisbandJobResponse, List<DesktopSeparatedStem>> {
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
                preferCompressedMp3 = uploadEncoding == DesktopStemUploadEncoding.MP3_STEREO || uploadEncoding == DesktopStemUploadEncoding.MP3_MONO,
                uploadEncoding = uploadEncoding
            )
            multipartBytes = buildMultipartBody(boundary, fields, prepared)
            payloadSummary = "${prepared.summaryLabel} (${prepared.fileName}, ${multipartBytes.size}B multipart)"
        }

        emitLog(onDebugLog, "PREPARED sep_type=$sepType fmt=${outputFormat.label}: $payloadSummary")
        onStatus(null, "MVSEP UPLOADING (${multipartBytes.size / 1024}KB)", null)

        val createUrl = "$cleanBase/separation/create"
        val createHeaders = linkedMapOf(
            "Content-Type" to "multipart/form-data; boundary=$boundary",
            "Accept" to "application/json"
        )
        emitLog(onDebugLog, "HTTP -> POST $createUrl (${multipartBytes.size}B)")
        val tCreate = System.currentTimeMillis()
        val createResp = executeWithDiagnostics("MVSEP_CREATE", "POST", createUrl, createHeaders, multipartBytes, 120_000)
        val createText = String(createResp.body, Charsets.UTF_8)
        emitLog(onDebugLog, "HTTP <- ${createResp.statusCode} (${System.currentTimeMillis() - tCreate}ms): ${createText.take(400)}")

        if (createResp.statusCode !in 200..299) {
            val summary = "MVSEP create failed (HTTP ${createResp.statusCode}): ${createText.take(240).ifBlank { createResp.statusMessage }}"
            val diag = DesktopDisbandDiagnosticsFormatter.formatHttpExchange(
                stage = "MVSEP_CREATE",
                method = "POST",
                url = createUrl,
                requestHeaders = createHeaders,
                requestBody = multipartBytes,
                response = createResp,
                errorSummary = summary,
                title = "MVSEP ERROR DIAGNOSTICS"
            )
            throw DesktopDisbandApiException(createResp.statusCode, summary, diag)
        }

        val createJson = runCatching { DesktopMiniJson.parseObject(createText) }.getOrElse { parseErr ->
            val summary = "Invalid JSON from MVSEP create: ${parseErr.message}"
            val diag = DesktopDisbandDiagnosticsFormatter.formatHttpExchange(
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
            throw DesktopDisbandApiException(createResp.statusCode, summary, diag)
        }

        val createSuccess = createJson["success"] as? Boolean
        @Suppress("UNCHECKED_CAST")
        val createData = (createJson["data"] as? Map<String, Any?>) ?: createJson
        val hash = (createData["hash"] as? String) ?: (createJson["hash"] as? String) ?: ""
        if (createSuccess == false || hash.isBlank()) {
            val errMsg = (createData["message"] as? String)
                ?: (createJson["message"] as? String)
                ?: (createJson["error"] as? String)
                ?: "MVSEP did not return a job hash"
            val diag = DesktopDisbandDiagnosticsFormatter.formatHttpExchange(
                stage = "MVSEP_CREATE (REJECTED)",
                method = "POST",
                url = createUrl,
                requestHeaders = createHeaders,
                requestBody = multipartBytes,
                response = createResp,
                errorSummary = errMsg,
                title = "MVSEP ERROR DIAGNOSTICS"
            )
            throw DesktopDisbandApiException(createResp.statusCode, errMsg, diag)
        }

        emitLog(onDebugLog, "JOB CREATED hash=$hash")
        onStatus(hash, "QUEUED", null)

        var currentStatus = "waiting"
        var jobResp = DesktopDisbandJobResponse(
            id = hash,
            status = currentStatus,
            charge = null,
            durationSec = sourceBuffer.durationSeconds,
            error = null,
            stemRefs = emptyList()
        )

        var polls = 0
        while (!isTerminal(currentStatus) && polls < maxPollAttempts) {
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
            jobResp = pollJobOnce(cleanBase, apiToken, hash, outputFormat.ext, onDebugLog)
            currentStatus = jobResp.status
            onStatus(hash, currentStatus.uppercase(), jobResp.charge)
        }

        if (isCancelled()) throw InterruptedException("MVSEP stem separation cancelled")
        if (isFailureStatus(currentStatus)) {
            val summary = jobResp.error ?: "MVSEP job $hash failed ($currentStatus)"
            emitLog(onDebugLog, "ERROR terminal status=$currentStatus: $summary")
            throw DesktopDisbandApiException(500, summary, jobResp.rawDiagnostics ?: summary)
        }
        if (!isSuccessStatus(currentStatus)) {
            val summary = "MVSEP job $hash timed out ($currentStatus)"
            emitLog(onDebugLog, "TIMEOUT status=$currentStatus")
            throw DesktopDisbandApiException(504, summary, jobResp.rawDiagnostics ?: summary)
        }

        val refs = jobResp.stemRefs
        if (refs.isEmpty()) {
            val msg = "MVSEP job $hash finished ($currentStatus) with zero stem file URLs"
            throw DesktopDisbandApiException(500, msg, jobResp.rawDiagnostics ?: msg)
        }

        val tracks = mutableListOf<DesktopSeparatedStem>()
        for (ref in refs) {
            if (isCancelled()) throw InterruptedException("MVSEP stem separation cancelled")
            val dlUrl = ref.url?.takeIf { it.startsWith("http") } ?: continue
            onStatus(hash, "DOWNLOADING ${ref.stemId.uppercase()}", 0)
            val dlHeaders = linkedMapOf("Accept" to "*/*")
            emitLog(onDebugLog, "HTTP -> GET $dlUrl (stem=${ref.stemId})")
            val tDl = System.currentTimeMillis()
            val dlResp = executeWithDiagnostics("MVSEP_DOWNLOAD (${ref.stemId})", "GET", dlUrl, dlHeaders, null, 120_000)
            emitLog(onDebugLog, "HTTP <- ${dlResp.statusCode} stem '${ref.stemId}' (${dlResp.body.size}B in ${System.currentTimeMillis() - tDl}ms)")
            if (dlResp.statusCode !in 200..299) {
                val errBody = String(dlResp.body, Charsets.UTF_8)
                val summary = "MVSEP download failed for '${ref.stemId}' (HTTP ${dlResp.statusCode}): ${errBody.take(200)}"
                val diag = DesktopDisbandDiagnosticsFormatter.formatHttpExchange(
                    stage = "MVSEP_DOWNLOAD (${ref.stemId})",
                    method = "GET",
                    url = dlUrl,
                    requestHeaders = dlHeaders,
                    requestBody = null,
                    response = dlResp,
                    errorSummary = summary,
                    title = "MVSEP ERROR DIAGNOSTICS"
                )
                throw DesktopDisbandApiException(dlResp.statusCode, summary, diag)
            }
            val decoded = mediaPrepClient.decodeDownloadedStemAudio(dlResp.body, ref.stemId, ref.format, sourceBuffer.name, onDebugLog)
            tracks += DesktopSeparatedStem(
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
    ): DesktopDisbandJobResponse {
        val getUrl = "$baseUrl/separation/get?hash=${urlEncode(hash)}&api_token=${urlEncode(apiToken)}"
        val maskedUrl = "$baseUrl/separation/get?hash=${urlEncode(hash)}&api_token=***"
        val headers = linkedMapOf("Accept" to "application/json")
        var lastResp: DesktopHttpResponse? = null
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
                    val diag = DesktopDisbandDiagnosticsFormatter.formatHttpExchange(
                        stage = "MVSEP_POLL",
                        method = "GET",
                        url = maskedUrl,
                        requestHeaders = headers,
                        requestBody = null,
                        response = resp,
                        errorSummary = summary,
                        title = "MVSEP ERROR DIAGNOSTICS"
                    )
                    throw DesktopDisbandApiException(resp.statusCode, summary, diag)
                }
                val root = runCatching { DesktopMiniJson.parseObject(text) }.getOrElse { err ->
                    val summary = "Invalid JSON from MVSEP get: ${err.message}"
                    val diag = DesktopDisbandDiagnosticsFormatter.formatHttpExchange(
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
                    throw DesktopDisbandApiException(resp.statusCode, summary, diag)
                }
                @Suppress("UNCHECKED_CAST")
                val data = (root["data"] as? Map<String, Any?>) ?: root
                val rawStatus = (data["status"] as? String) ?: (root["status"] as? String) ?: "waiting"
                val queuePos = (data["queue_position"] as? Number)?.toInt()
                val displayStatus = if (queuePos != null && !isTerminal(rawStatus)) {
                    "$rawStatus (queue #$queuePos)"
                } else {
                    rawStatus
                }
                val errStr = (data["message"] as? String)
                    ?: (data["error"] as? String)
                    ?: (root["error"] as? String)

                val refs = mutableListOf<DesktopDisbandStemRef>()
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
                    refs += DesktopDisbandStemRef(cleanStemId, ext.ifBlank { defaultFormat }, urlStr, size)
                }

                val rawDiag = DesktopDisbandDiagnosticsFormatter.formatHttpExchange(
                    stage = "MVSEP_POLL ($displayStatus)",
                    method = "GET",
                    url = maskedUrl,
                    requestHeaders = headers,
                    requestBody = null,
                    response = resp,
                    errorSummary = errStr ?: "MVSEP $hash status=$displayStatus",
                    title = "MVSEP DIAGNOSTICS"
                )
                return DesktopDisbandJobResponse(hash, rawStatus, null, null, errStr, refs, null, rawDiag)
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
                val summary = "Transport error at MVSEP_POLL: ${t.message ?: t::class.java.simpleName}"
                val diag = DesktopDisbandDiagnosticsFormatter.formatHttpExchange(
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
                throw DesktopDisbandApiException(-1, summary, diag)
            }
        }
        throw DesktopDisbandApiException(-1, "MVSEP poll failed: ${lastErr?.message}", lastErr?.stackTraceToString().orEmpty())
    }

    private fun buildMultipartBody(
        boundary: String,
        fields: Map<String, String>,
        fileUpload: DesktopDisbandPreparedUpload?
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
                cause = t,
                title = "MVSEP ERROR DIAGNOSTICS"
            )
            throw DesktopDisbandApiException(-1, summary, diag)
        }
    }

    private fun isSuccessStatus(s: String): Boolean = when (s.lowercase()) {
        "done", "ready", "completed", "finished", "succeeded" -> true
        else -> false
    }

    private fun isFailureStatus(s: String): Boolean = when (s.lowercase()) {
        "failed", "error", "cancelled", "rejected" -> true
        else -> false
    }

    private fun isTerminal(s: String): Boolean = isSuccessStatus(s) || isFailureStatus(s)

    private fun emitLog(onDebugLog: (String) -> Unit, msg: String) {
        onDebugLog("[${DesktopDisbandDiagnosticsFormatter.formatDebugStamp()}] [MVSEP] $msg")
    }

    private fun urlEncode(v: String): String = URLEncoder.encode(v, "UTF-8").replace("+", "%20")
}
