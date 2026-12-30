package com.vocabolt.desktop.platform

import com.vocabolt.desktop.data.DesktopPaths
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * Windows yerleşik ses sentezini (System.Speech) tek kalıcı PowerShell sürecinde çalıştırır.
 * Güvenlik: Metin ASLA komut satırına eklenmez; yalnızca UTF-8 stdin üzerinden veri satırı olarak iletilir.
 * İngilizce (`en-*`) ses yüklü değilse exit 3 ile çıkar ve Türkçe sesle yanlış telaffuz yapmaz.
 */
class DesktopSpeaker(
    private val speechRateProvider: () -> Float,
    private val onError: (String) -> Unit = {},
    private val isWindows: () -> Boolean = DesktopPaths::isWindows,
    private val powershellPath: String = defaultPowerShellPath(),
    private val readyTimeoutMs: Long = DEFAULT_READY_TIMEOUT_MS
) {
    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "vocabolt-tts").apply { isDaemon = true }
    }

    private val writerLock = Any()

    @Volatile
    private var closed = false
    private var process: Process? = null
    private var writer: BufferedWriter? = null

    fun speak(text: String) {
        val clean = text.replace(Regex("[\\r\\n]+"), " ").trim()
        if (clean.isEmpty() || closed || !isWindows()) return
        val rate = ((speechRateProvider().coerceIn(0.6f, 1.4f) - 1.0f) * 8f).roundToInt().coerceIn(-5, 5)
        runCatching {
            executor.submit {
                if (closed) return@submit
                try {
                    val w = ensureWorkerStarted() ?: return@submit
                    synchronized(writerLock) {
                        w.write("$rate|$clean\n")
                        w.flush()
                    }
                    _isSpeaking.value = true
                } catch (_: Exception) {
                    resetWorker()
                    _isSpeaking.value = false
                }
            }
        }
    }

    fun speakTurkish(text: String) {
        val clean = text.replace(Regex("[\\r\\n]+"), " ").trim()
        if (clean.isEmpty() || closed || !isWindows()) return
        val rate = ((speechRateProvider().coerceIn(0.6f, 1.4f) - 1.0f) * 8f).roundToInt().coerceIn(-5, 5)
        runCatching {
            executor.submit {
                if (closed) return@submit
                try {
                    val w = ensureWorkerStarted() ?: return@submit
                    synchronized(writerLock) {
                        w.write("TR|$rate|$clean\n")
                        w.flush()
                    }
                    _isSpeaking.value = true
                } catch (_: Exception) {
                    resetWorker()
                    _isSpeaking.value = false
                }
            }
        }
    }

    suspend fun speakAndWait(text: String, turkish: Boolean = false) {
        val clean = text.replace(Regex("[\\r\\n]+"), " ").trim()
        if (clean.isEmpty() || closed) return
        if (!isWindows()) {
            kotlinx.coroutines.delay((600L + clean.length * 45L).coerceIn(900L, 3_500L))
            return
        }
        if (turkish) speakTurkish(clean) else speak(clean)
        val rateFactor = speechRateProvider().coerceIn(0.6f, 1.4f)
        val waitMs = ((700L + clean.length * 70L) / rateFactor).toLong().coerceIn(1_100L, 6_500L)
        try {
            kotlinx.coroutines.delay(waitMs)
        } catch (e: kotlinx.coroutines.CancellationException) {
            stop()
            throw e
        }
    }

    fun stop() {
        _isSpeaking.value = false
        if (closed || !isWindows()) return
        runCatching {
            executor.submit {
                val w = writer ?: return@submit
                runCatching {
                    synchronized(writerLock) {
                        w.write("STOP\n")
                        w.flush()
                    }
                }.onFailure { resetWorker() }
            }
        }
    }

    fun shutdown() {
        if (closed) return
        closed = true
        _isSpeaking.value = false
        val p: Process?
        val w: BufferedWriter?
        synchronized(writerLock) {
            p = process
            w = writer
            process = null
            writer = null
            if (w != null) {
                runCatching {
                    w.write("EXIT\n")
                    w.flush()
                    w.close()
                }
            }
        }
        if (p != null) {
            runCatching {
                if (!p.waitFor(500, TimeUnit.MILLISECONDS)) {
                    p.destroyForcibly()
                }
            }
        }
        executor.shutdownNow()
    }

    internal fun startProcessWithTimeout(command: List<String>): BufferedWriter? {
        resetWorker()
        val pb = ProcessBuilder(command)
        pb.redirectError(ProcessBuilder.Redirect.DISCARD)
        val proc = pb.start()
        val outWriter = BufferedWriter(OutputStreamWriter(proc.outputStream, Charsets.UTF_8))
        val inReader = BufferedReader(InputStreamReader(proc.inputStream, Charsets.UTF_8))

        val readerExec = Executors.newSingleThreadExecutor { r ->
            Thread(r, "vocabolt-tts-ready").apply { isDaemon = true }
        }
        val ready = try {
            val fut = readerExec.submit<String?> { runCatching { inReader.readLine() }.getOrNull() }
            runCatching { fut.get(readyTimeoutMs, TimeUnit.MILLISECONDS) }.getOrNull()
        } finally {
            readerExec.shutdownNow()
        }

        if (ready == "READY") {
            process = proc
            writer = outWriter
            return outWriter
        }
        runCatching { proc.descendants().forEach { it.destroyForcibly() } }
        runCatching { proc.destroyForcibly() }
        val exitCode = runCatching {
            if (proc.waitFor(500, TimeUnit.MILLISECONDS)) proc.exitValue() else -1
        }.getOrDefault(-1)
        runCatching { outWriter.close() }
        runCatching { proc.inputStream.close() }
        if (exitCode == EXIT_NO_ENGLISH_VOICE) {
            onError(NO_ENGLISH_VOICE_MESSAGE)
        }
        return null
    }

    private fun ensureWorkerStarted(): BufferedWriter? {
        val existing = process
        val existingWriter = writer
        if (existing != null && existing.isAlive && existingWriter != null) {
            return existingWriter
        }
        return startProcessWithTimeout(
            listOf(
                powershellPath,
                "-NoProfile",
                "-NonInteractive",
                "-WindowStyle", "Hidden",
                "-Command", CONSTANT_PS_SCRIPT
            )
        )
    }

    private fun resetWorker() {
        val prevProc = process
        val prevWriter = writer
        process = null
        writer = null
        runCatching { prevWriter?.close() }
        runCatching { prevProc?.destroyForcibly() }
    }

    companion object {
        const val EXIT_NO_ENGLISH_VOICE = 3
        const val DEFAULT_READY_TIMEOUT_MS = 5_000L
        const val NO_ENGLISH_VOICE_MESSAGE =
            "İngilizce ses yüklü değil. Windows Ayarları → Zaman ve Dil → Konuşma bölümünden ekle."

        internal fun defaultPowerShellPath(systemRoot: String? = System.getenv("SystemRoot")): String =
            java.nio.file.Path.of(
                systemRoot?.takeIf { it.isNotBlank() } ?: "C:\\Windows",
                "System32",
                "WindowsPowerShell",
                "v1.0",
                "powershell.exe"
            ).toString()

        // Kullanıcı metni yalnızca stdin'den okunur; komut enjeksiyonu riski yoktur.
        internal val CONSTANT_PS_SCRIPT = """
            [Console]::InputEncoding = [System.Text.Encoding]::UTF8
            [Console]::OutputEncoding = [System.Text.Encoding]::UTF8
            Add-Type -AssemblyName System.Speech
            ${'$'}s = New-Object System.Speech.Synthesis.SpeechSynthesizer
            ${'$'}v = ${'$'}s.GetInstalledVoices() | Where-Object { ${'$'}_.Enabled -and ${'$'}_.VoiceInfo.Culture.Name -like 'en-*' } | Select-Object -First 1
            if (-not ${'$'}v) { ${'$'}s.Dispose(); exit 3 }
            ${'$'}vTr = ${'$'}s.GetInstalledVoices() | Where-Object { ${'$'}_.Enabled -and ${'$'}_.VoiceInfo.Culture.Name -like 'tr-*' } | Select-Object -First 1
            ${'$'}s.SelectVoice(${'$'}v.VoiceInfo.Name)
            [Console]::Out.WriteLine('READY')
            [Console]::Out.Flush()
            while (${'$'}null -ne (${'$'}line = [Console]::In.ReadLine())) {
                if (${'$'}line -eq 'EXIT') { break }
                if (${'$'}line -eq 'STOP') { ${'$'}s.SpeakAsyncCancelAll(); continue }
                ${'$'}useTr = ${'$'}false
                ${'$'}payload = ${'$'}line
                if (${'$'}line.StartsWith('TR|')) {
                    if (-not ${'$'}vTr) { continue }
                    ${'$'}useTr = ${'$'}true
                    ${'$'}payload = ${'$'}line.Substring(3)
                }
                ${'$'}idx = ${'$'}payload.IndexOf('|')
                if (${'$'}idx -lt 1) { continue }
                ${'$'}r = 0
                if (-not [int]::TryParse(${'$'}payload.Substring(0, ${'$'}idx), [ref]${'$'}r)) { continue }
                ${'$'}t = ${'$'}payload.Substring(${'$'}idx + 1)
                if ([string]::IsNullOrWhiteSpace(${'$'}t)) { continue }
                ${'$'}s.SpeakAsyncCancelAll()
                if (${'$'}useTr) { ${'$'}s.SelectVoice(${'$'}vTr.VoiceInfo.Name) } else { ${'$'}s.SelectVoice(${'$'}v.VoiceInfo.Name) }
                ${'$'}s.Rate = ${'$'}r
                [void]${'$'}s.SpeakAsync(${'$'}t)
            }
            ${'$'}s.Dispose()
        """.trimIndent()
    }
}
