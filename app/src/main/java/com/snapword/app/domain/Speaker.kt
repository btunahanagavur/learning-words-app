package com.snapword.app.domain

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Android'in yerleşik TTS motoruyla ücretsiz, çevrimdışı İngilizce telaffuz.
 * lateinit kullanmadan nullable referans ile yönetilir.
 */
class Speaker(
    context: Context,
    private val speechRateProvider: () -> Float
) {
    private val appContext = context.applicationContext
    private var ready = false
    private var unavailable = false
    private var pending: String? = null
    private var tts: TextToSpeech? = null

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
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _isSpeaking.value = false
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                _isSpeaking.value = false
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
            }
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
        engine.setSpeechRate(speechRateProvider().coerceIn(0.5f, 1.5f))
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "sw-${text.hashCode()}")
    }

    fun stop() {
        runCatching { tts?.stop() }
        _isSpeaking.value = false
    }

    fun shutdown() {
        val engine = tts
        tts = null
        ready = false
        _isSpeaking.value = false
        if (engine != null) {
            runCatching {
                engine.stop()
                engine.shutdown()
            }
        }
    }
}
