package com.snapword.app.util

import android.content.Context
import android.os.Build
import com.snapword.app.BuildConfig
import java.io.File
import java.util.Date

/** Son çökmeyi cihazda saklar. Hiçbir yere kendiliğinden göndermez ve yedeğe girmez. */
object CrashLog {
    private const val FILE_NAME = "last_crash.txt"
    private const val MAX_CHARS = 20_000

    fun install(context: Context) {
        val file = file(context)
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val header = "VocaBolt ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\n" +
                    "Android ${Build.VERSION.RELEASE}, ${Build.MANUFACTURER} ${Build.MODEL}\n${Date()}\n\n"
                val redacted = com.snapword.app.domain.SensitiveText.redactForLogs(header + error.stackTraceToString())
                file.writeText(redacted.take(MAX_CHARS))
            }
            previous?.uncaughtException(thread, error)
        }
    }

    fun read(context: Context): String? =
        runCatching { file(context).takeIf { it.exists() }?.readText() }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?.let { com.snapword.app.domain.SensitiveText.redactForLogs(it) }

    fun clear(context: Context) {
        runCatching { file(context).delete() }
    }

    private fun file(context: Context) = File(context.applicationContext.noBackupFilesDir, FILE_NAME)
}
