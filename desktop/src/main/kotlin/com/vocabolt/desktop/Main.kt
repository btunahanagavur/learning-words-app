package com.vocabolt.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.snapword.app.domain.ThemeMode
import com.snapword.app.domain.WordEntry
import com.sun.jna.Native
import com.vocabolt.desktop.data.DesktopOfflineDictionary
import com.vocabolt.desktop.data.DesktopPaths
import com.vocabolt.desktop.data.SqliteWordStore
import com.vocabolt.desktop.platform.SingleInstanceGuard
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.VocaBoltMainWindowAndTray
import com.vocabolt.desktop.ui.components.VbButton
import com.vocabolt.desktop.ui.popup.LookupPopupWindow
import com.vocabolt.desktop.ui.popup.MiniCardWindow
import com.vocabolt.desktop.ui.popup.MixedWritePopupWindow
import com.vocabolt.desktop.ui.popup.SelectionBoltWindow
import com.vocabolt.desktop.ui.theme.VocaBoltTheme
import com.vocabolt.desktop.util.DesktopCrashLog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.awt.Desktop
import java.io.File
import java.nio.file.Files
import javax.swing.JOptionPane
import kotlin.system.exitProcess

fun main(args: Array<String>) {
    configureBundledNativeLibraries()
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

    paths.applyPendingWipe()
    paths.migrateLegacyData()

    val appState = try {
        DesktopAppState(paths, crashLog, guard)
    } catch (t: Throwable) {
        crashLog.record(t)
        runCatching { guard.close() }
        showStartupErrorWindow(t, paths)
        exitProcess(1)
    }

    if ("--tray" in args) {
        appState.mainWindowVisible = false
    }
    appStateRef = appState
    appState.startServices()

    application(exitProcessOnExit = true) {
        val settings by appState.prefs.settings.collectAsState()
        VocaBoltTheme(themeMode = settings.themeMode, appLanguage = settings.appLanguage) {
            VocaBoltMainWindowAndTray(
                appState = appState,
                onExitCompletely = { appState.close() }
            )
            LookupPopupWindow(appState = appState)
            MixedWritePopupWindow(appState = appState)
            MiniCardWindow(appState = appState)
            SelectionBoltWindow(appState = appState)
        }
    }
}

private fun showStartupErrorWindow(error: Throwable, paths: DesktopPaths) {
    val message = error.message?.takeIf { it.isNotBlank() } ?: error::class.java.simpleName
    val backups = runCatching {
        paths.safetyBackupDir.listFiles { f -> f.isFile && f.name.endsWith(".json", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?.take(5)
            ?.map { it.name }
            .orEmpty()
    }.getOrDefault(emptyList())

    val shownCompose = runCatching {
        application(exitProcessOnExit = false) {
            VocaBoltTheme(themeMode = ThemeMode.SYSTEM) {
                Window(
                    onCloseRequest = ::exitApplication,
                    title = "Boltfolio — Açılış Hatası",
                    state = rememberWindowState(size = DpSize(560.dp, 380.dp))
                ) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Boltfolio veritabanını açamadı", style = MaterialTheme.typography.headlineSmall)
                            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                            Text(
                                "Veri klasörü: ${paths.rootDir.absolutePath}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                if (backups.isEmpty()) {
                                    "Güvenlik yedeği klasöründe henüz dosya yok: ${paths.safetyBackupDir.absolutePath}"
                                } else {
                                    "Güvenlik yedekleri (${paths.safetyBackupDir.absolutePath}):\n" +
                                        backups.joinToString("\n") { "• $it" }
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                VbButton("Veri klasörünü aç", primary = false, onClick = { openFolder(paths.rootDir) })
                                VbButton("Yedekleri aç", primary = false, onClick = { openFolder(paths.safetyBackupDir) })
                                Spacer(Modifier.weight(1f))
                                VbButton("Kapat", primary = true, onClick = ::exitApplication)
                            }
                        }
                    }
                }
            }
        }
    }.isSuccess

    if (!shownCompose) {
        val body = buildString {
            appendLine("Boltfolio veritabanını açamadı:")
            appendLine(message)
            appendLine()
            appendLine("Veri klasörü: ${paths.rootDir.absolutePath}")
            appendLine("Güvenlik yedekleri: ${paths.safetyBackupDir.absolutePath}")
            if (backups.isNotEmpty()) {
                appendLine()
                backups.forEach { appendLine("• $it") }
            }
        }
        runCatching {
            JOptionPane.showMessageDialog(null, body, "Boltfolio — Açılış Hatası", JOptionPane.ERROR_MESSAGE)
        }
    }
}

private fun openFolder(dir: File) {
    runCatching {
        dir.mkdirs()
        if (Desktop.isDesktopSupported()) {
            Desktop.getDesktop().open(dir)
        }
    }
}

/**
 * Kurulmuş jlink/jpackage paketi içinde `java.sql`, `sqlite-jdbc`, FTS4, gömülü sözlük,
 * yazım önerisi ve JNA çalışma zamanı bağımlılıklarının eksik olmadığını GUI açmadan doğrular.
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
        // 2) Gömülü sözlük (.db.bin -> açma + İngilizce + Türkçe + yazım önerisi sorgusu)
        DesktopOfflineDictionary(File(tmpDir, "dict")).use { dict ->
            runBlocking {
                dict.warmUp()
                val pen = dict.lookup("pen")
                check(pen != null && pen.word == "pen") { "Dictionary lookup 'pen' failed" }
                val kalem = dict.turkishCandidates("kalem")
                check(kalem.size >= 2) { "Dictionary turkishCandidates 'kalem' failed" }
                val suggestions = dict.spellSuggestions("quailty")
                check(suggestions.any { it.word == "quality" }) { "Dictionary spellSuggestions 'quailty' failed" }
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

internal fun configureBundledNativeLibraries() {
    val resourcesPath = System.getProperty("compose.application.resources.dir")?.takeIf { it.isNotBlank() } ?: return
    val nativeDir = File(resourcesPath, "native")
    if (!nativeDir.isDirectory) return
    val jnaDll = File(nativeDir, "jnidispatch.dll")
    if (jnaDll.isFile) {
        System.setProperty("jna.boot.library.path", nativeDir.absolutePath)
        System.setProperty("jna.nounpack", "true")
    }
    val sqliteDll = File(nativeDir, "sqlitejdbc.dll")
    if (sqliteDll.isFile) {
        System.setProperty("org.sqlite.lib.path", nativeDir.absolutePath)
        System.setProperty("org.sqlite.lib.name", "sqlitejdbc.dll")
    }
}
