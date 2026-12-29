package com.vocabolt.desktop.util

import java.io.File
import java.util.Date

/** Son çökmeyi yalnızca yerel diskte saklar; hiçbir yere göndermez. */
class DesktopCrashLog(private val file: File) {

    fun install() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            record(error)
            previous?.uncaughtException(thread, error)
        }
    }

    fun record(error: Throwable) {
        runCatching {
            file.parentFile?.mkdirs()
            val header = "VocaBolt PC 1.0\n" +
                "${System.getProperty("os.name")} ${System.getProperty("os.version")} / " +
                "Java ${System.getProperty("java.version")}\n${Date()}\n\n"
            val redacted = com.snapword.app.domain.SensitiveText.redactForLogs(header + error.stackTraceToString())
            file.writeText(redacted.take(MAX_CHARS), Charsets.UTF_8)
        }
    }

    fun read(): String? =
        runCatching { file.takeIf { it.exists() }?.readText(Charsets.UTF_8) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?.let { com.snapword.app.domain.SensitiveText.redactForLogs(it) }

    fun clear() {
        runCatching { file.delete() }
    }

    companion object {
        private const val MAX_CHARS = 20_000
    }
}
