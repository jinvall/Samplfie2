package com.samplfie.desktop.stems

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Persistent Desktop file logger for stem separation & workstation debugging.
 * Writes timestamped live traces both to a rolling `samplfie2-desktop.log` and a per-job
 * `stems-<provider>-<yyyyMMdd-HHmmss>.log` inside `~/.config/samplfie2/logs`.
 */
class DesktopStemLogger(
    val logDirectory: File = File(
        File(System.getProperty("user.home"), ".config/samplfie2"),
        "logs"
    )
) {
    private val lock = Any()
    private val lineFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    private val fileStampFormat = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US)
    private val fullDateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)

    private var activeSessionFile: File? = null
    private val sessionBuffer = StringBuilder()

    val rollingLogFile: File
        get() = File(logDirectory, "samplfie2-desktop.log")

    val currentSessionFile: File?
        get() = synchronized(lock) { activeSessionFile }

    fun startSession(providerLabel: String): File {
        synchronized(lock) {
            runCatching { logDirectory.mkdirs() }
            val safeProv = providerLabel.lowercase(Locale.US).replace(Regex("[^a-z0-9_-]"), "_")
            val file = File(logDirectory, "stems-${safeProv}-${fileStampFormat.format(Date())}.log")
            activeSessionFile = file
            sessionBuffer.clear()
            val banner = "=== SAMPLFIE2 DESKTOP STEM TRACE ($providerLabel) @ ${fullDateFormat.format(Date())} ==="
            appendLineLocked(banner)
            return file
        }
    }

    fun appendLine(level: String, stage: String, message: String): String {
        synchronized(lock) {
            val stamp = lineFormat.format(Date())
            val line = "[$stamp] [$level] [$stage] $message"
            appendLineLocked(line)
            return sessionBuffer.toString()
        }
    }

    fun appendRawBlock(title: String, block: String): String {
        synchronized(lock) {
            val stamp = lineFormat.format(Date())
            appendLineLocked("[$stamp] [TRACE] --- $title ---")
            block.lineSequence().forEach { appendLineLocked(it) }
            appendLineLocked("[$stamp] [TRACE] --- END $title ---")
            return sessionBuffer.toString()
        }
    }

    fun getSessionText(): String = synchronized(lock) { sessionBuffer.toString() }

    fun exportToFile(targetFile: File, fallbackText: String = ""): File {
        synchronized(lock) {
            targetFile.parentFile?.mkdirs()
            val content = buildString {
                if (sessionBuffer.isNotEmpty()) {
                    append(sessionBuffer)
                } else if (fallbackText.isNotBlank()) {
                    appendLine(fallbackText)
                } else if (rollingLogFile.exists()) {
                    append(rollingLogFile.readText(Charsets.UTF_8))
                } else {
                    appendLine("=== SAMPLFIE2 DESKTOP LOG EMPTY ===")
                }
            }
            targetFile.writeText(content, Charsets.UTF_8)
            return targetFile
        }
    }

    private fun appendLineLocked(line: String) {
        if (sessionBuffer.length > MAX_IN_MEMORY_CHARS) {
            sessionBuffer.delete(0, sessionBuffer.length - (MAX_IN_MEMORY_CHARS / 2))
        }
        sessionBuffer.append(line).append('\n')
        val sessionFile = activeSessionFile
        runCatching {
            logDirectory.mkdirs()
            rollingLogFile.appendText(line + "\n", Charsets.UTF_8)
            if (sessionFile != null) {
                sessionFile.appendText(line + "\n", Charsets.UTF_8)
            }
        }
    }

    companion object {
        private const val MAX_IN_MEMORY_CHARS = 200_000
    }
}
