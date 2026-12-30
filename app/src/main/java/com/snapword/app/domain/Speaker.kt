package com.snapword.app.domain

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Android'in yerleşik TTS motoruyla ücretsiz, çevrimdışı İngilizce (ve varsa Türkçe) telaffuz.
 * lateinit kullanmadan nullable referans ile yönetilir.
 */
class Speaker(
    context: Context,
    private val speechRateProvider: () -> Float
) {
    private val appContext = context.applicationContext
    private var ready = false
    private var unavailable = false
    private var turkishAvailable = false
    private var englishLocale: Locale = Locale.US
    private var pending: String? = null
    private var tts: TextToSpeech? = null
    private val utteranceSeq = AtomicInteger(0)
    private val waiters = ConcurrentHashMap<String, CompletableDeferred<Unit>>()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    init {
        val engine = TextToSpeech(appContext) { status -> onInit(status) }
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
            }

            override fun onDone(utteranceId: String?) {
                _isSpeaking.value = false
                utteranceId?.let { waiters.remove(it)?.complete(Unit) }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _isSpeaking.value = false
                utteranceId?.let { waiters.remove(it)?.complete(Unit) }
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                _isSpeaking.value = false
                utteranceId?.let { waiters.remove(it)?.complete(Unit) }
            }

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                _isSpeaking.value = false
                utteranceId?.let { waiters.remove(it)?.complete(Unit) }
            }
        })
        tts = engine
    }

    private fun onInit(status: Int) {
        val engine = tts ?: return
        if (status == TextToSpeech.SUCCESS) {
            val us = engine.setLanguage(Locale.US)
            if (us == TextToSpeech.LANG_MISSING_DATA || us == TextToSpeech.LANG_NOT_SUPPORTED) {
                val uk = engine.setLanguage(Locale.UK)
                unavailable = uk == TextToSpeech.LANG_MISSING_DATA || uk == TextToSpeech.LANG_NOT_SUPPORTED
                if (!unavailable) englishLocale = Locale.UK
            } else {
                englishLocale = Locale.US
            }
            val trAvail = engine.isLanguageAvailable(Locale("tr", "TR"))
            turkishAvailable = trAvail >= TextToSpeech.LANG_AVAILABLE
            ready = !unavailable
            engine.setSpeechRate(speechRateProvider().coerceIn(0.5f, 1.5f))
            val queued = pending
            pending = null
            if (!queued.isNullOrBlank()) speak(queued)
        } else {
            unavailable = true
        }
    }

    fun speak(text: String) {
        if (text.isBlank()) return
        if (unavailable) {
            Toast.makeText(
                appContext,
                "İngilizce seslendirme bulunamadı. Sistem Ayarları > Metin okuma çıkışı'ndan İngilizce ses paketini indir.",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        val engine = tts ?: return
        if (!ready) {
            pending = text
            return
        }
        runCatching { engine.language = englishLocale }
        engine.setSpeechRate(speechRateProvider().coerceIn(0.5f, 1.5f))
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "sw-${text.hashCode()}")
    }

    suspend fun speakAndWait(text: String, turkish: Boolean = false) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val engine = tts
        if (engine == null || !ready || (turkish && !turkishAvailable)) {
            delay((600L + clean.length * 45L).coerceIn(900L, 3_200L))
            return
        }
        val id = "vb-${utteranceSeq.incrementAndGet()}"
        val done = CompletableDeferred<Unit>()
        waiters[id] = done
        try {
            val targetLocale = if (turkish) Locale("tr", "TR") else englishLocale
            runCatching { engine.language = targetLocale }
            engine.setSpeechRate(speechRateProvider().coerceIn(0.5f, 1.5f))
            val res = engine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, id)
            if (res == TextToSpeech.SUCCESS) {
                val timeoutMs = maxOf(4_500L, clean.length * 140L).coerceAtMost(15_000L)
                withTimeoutOrNull(timeoutMs) { done.await() }
            } else {
                delay((600L + clean.length * 45L).coerceIn(900L, 3_200L))
            }
        } catch (e: CancellationException) {
            stop()
            throw e
        } finally {
            waiters.remove(id)
            if (turkish) {
                runCatching { engine.language = englishLocale }
            }
        }
    }

    fun stop() {
        runCatching { tts?.stop() }
        waiters.values.forEach { it.complete(Unit) }
        waiters.clear()
        _isSpeaking.value = false
    }

    fun shutdown() {
        val engine = tts
        tts = null
        ready = false
        waiters.values.forEach { it.complete(Unit) }
        waiters.clear()
        _isSpeaking.value = false
        if (engine != null) {
            runCatching {
                engine.stop()
                engine.shutdown()
            }
        }
    }
}
