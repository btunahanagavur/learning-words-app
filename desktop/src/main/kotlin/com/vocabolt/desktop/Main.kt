package com.vocabolt.desktop

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.window.application
import com.snapword.app.domain.WordEntry
import com.sun.jna.Native
import com.vocabolt.desktop.data.DesktopOfflineDictionary
import com.vocabolt.desktop.data.DesktopPaths
import com.vocabolt.desktop.data.SqliteWordStore
import com.vocabolt.desktop.platform.SingleInstanceGuard
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.VocaBoltMainWindowAndTray
import com.vocabolt.desktop.ui.popup.LookupPopupWindow
import com.vocabolt.desktop.ui.theme.VocaBoltTheme
import com.vocabolt.desktop.util.DesktopCrashLog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.file.Files
import kotlin.system.exitProcess

fun main(args: Array<String>) {
    if ("--smoke-test" in args) {
        val outIdx = args.indexOf("--smoke-test-out")
        val outFile = if (outIdx >= 0 && outIdx + 1 < args.size) File(args[outIdx + 1]) else null
        runSmokeTest(outFile)
        return
    }

    val paths = DesktopPaths()
    paths.ensureDirectories()
    val crashLog = DesktopCrashLog(paths.crashLogFile)
    crashLog.install()

    val guard = SingleInstanceGuard(paths.lockFile, paths.portFile)
    var appStateRef: DesktopAppState? = null
    val acquired = guard.acquireOrSignalExisting {
        appStateRef?.showMainWindow()
    }
    if (!acquired) {
        exitProcess(0)
    }

    val appState = DesktopAppState(paths, crashLog, guard)
    appStateRef = appState
    appState.startServices()

    application(exitProcessOnExit = true) {
        val settings by appState.prefs.settings.collectAsState()
        VocaBoltTheme(themeMode = settings.themeMode) {
            VocaBoltMainWindowAndTray(
                appState = appState,
                onExitCompletely = { appState.close() }
            )
            LookupPopupWindow(appState = appState)
        }
    }
}

/**
 * Kurulmuş jlink/jpackage paketi içinde `java.sql`, `sqlite-jdbc`, FTS4, gömülü sözlük
 * ve JNA çalışma zamanı bağımlılıklarının eksik olmadığını GUI açmadan doğrular.
 */
private fun runSmokeTest(outFile: File?) {
    val tmpDir: File = Files.createTempDirectory("vocabolt-smoke-").toFile()
    try {
        // 1) SQLite + FTS4 + tetikleyiciler
        SqliteWordStore(File(tmpDir, "smoke.db")).use { store ->
            runBlocking {
                val id = store.insertWord(WordEntry(word = "resilient", turkish = "dayanıklı"))
                check(id > 0L) { "Insert failed" }
                val fts = store.observeFtsSearch("resil*").first()
                check(fts.size == 1 && fts.first().word == "resilient") { "FTS4 failed" }
            }
        }
        // 2) Gömülü sözlük (.db.bin -> açma + İngilizce + Türkçe sorgu)
        DesktopOfflineDictionary(File(tmpDir, "dict")).use { dict ->
            runBlocking {
                dict.warmUp()
                val pen = dict.lookup("pen")
                check(pen != null && pen.word == "pen") { "Dictionary lookup 'pen' failed" }
                val kalem = dict.turkishCandidates("kalem")
                check(kalem.size >= 2) { "Dictionary turkishCandidates 'kalem' failed" }
            }
        }
        // 3) JNA native erişilebilirlik kontrolü
        check(Native.VERSION.isNotBlank()) { "JNA unavailable" }
        outFile?.apply {
            parentFile?.mkdirs()
            writeText("SMOKE_TEST_OK\n", Charsets.UTF_8)
        }
        println("SMOKE_TEST_OK")
    } catch (t: Throwable) {
        val msg = "SMOKE_TEST_FAILED\n${t.stackTraceToString()}\n"
        runCatching {
            outFile?.apply {
                parentFile?.mkdirs()
                writeText(msg, Charsets.UTF_8)
            }
        }
        System.err.println(msg)
        exitProcess(1)
    } finally {
        runCatching { tmpDir.deleteRecursively() }
    }
}
