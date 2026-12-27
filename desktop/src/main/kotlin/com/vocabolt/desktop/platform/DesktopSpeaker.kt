package com.vocabolt.desktop.platform

import com.vocabolt.desktop.data.DesktopPaths
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.OutputStreamWriter
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.roundToInt

/**
 * Windows yerleşik ses sentezini (System.Speech) çalıştırır.
 * Güvenlik: Metin ASLA komut satırına eklenmez; yalnızca UTF-8 stdin üzerinden veri olarak iletilir.
 */
class DesktopSpeaker(
    private val speechRateProvider: () -> Float
) {
    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()
    private val activeProcess = AtomicReference<Process?>(null)

    fun speak(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || !DesktopPaths.isWindows()) return
        stop()

        val rate = ((speechRateProvider().coerceIn(0.6f, 1.4f) - 1.0f) * 8f).roundToInt().coerceIn(-5, 5)
        val script = CONSTANT_PS_SCRIPT.replace("__RATE__", rate.toString())

        Thread({
            var proc: Process? = null
            try {
                val pb = ProcessBuilder(
                    "powershell.exe",
                    "-NoProfile",
                    "-NonInteractive",
                    "-WindowStyle", "Hidden",
                    "-Command", script
                )
                pb.redirectErrorStream(true)
                proc = pb.start()
                activeProcess.set(proc)
                _isSpeaking.value = true
                OutputStreamWriter(proc.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(clean)
                    writer.flush()
                }
                proc.waitFor()
            } catch (_: Exception) {
                // Ses paketi yoksa veya süreç iptal edildiyse sessizce çık.
            } finally {
                if (activeProcess.compareAndSet(proc, null)) {
                    _isSpeaking.value = false
                }
            }
        }, "vocabolt-tts").apply { isDaemon = true }.start()
    }

    fun stop() {
        val prev = activeProcess.getAndSet(null)
        if (prev != null) {
            runCatching { prev.destroyForcibly() }
        }
        _isSpeaking.value = false
    }

    fun shutdown() = stop()

    companion object {
        // Kullanıcı metni yalnızca stdin'den okunur; komut enjeksiyonu riski yoktur.
        private val CONSTANT_PS_SCRIPT = """
            [Console]::InputEncoding = [System.Text.Encoding]::UTF8
            ${'$'}t = [Console]::In.ReadToEnd()
            if ([string]::IsNullOrWhiteSpace(${'$'}t)) { exit 0 }
            Add-Type -AssemblyName System.Speech
            ${'$'}s = New-Object System.Speech.Synthesis.SpeechSynthesizer
            ${'$'}v = ${'$'}s.GetInstalledVoices() | Where-Object { ${'$'}_.Enabled -and ${'$'}_.VoiceInfo.Culture.Name -like 'en-*' } | Select-Object -First 1
            if (${'$'}v) { ${'$'}s.SelectVoice(${'$'}v.VoiceInfo.Name) }
            ${'$'}s.Rate = __RATE__
            ${'$'}s.Speak(${'$'}t)
        """.trimIndent()
    }
}
