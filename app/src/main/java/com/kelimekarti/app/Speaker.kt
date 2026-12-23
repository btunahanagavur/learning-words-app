package com.kelimekarti.app

import android.content.Context
import android.speech.tts.TextToSpeech
import android.widget.Toast
import java.util.Locale

/**
 * Android'in yerleşik TTS motoruyla İngilizce telaffuz. Ücretsiz ve internetsiz çalışır.
 * Her Activity kendi örneğini oluşturup onDestroy'da [shutdown] çağırmalı.
 */
class Speaker(context: Context) {

    private val appContext = context.applicationContext
    private var ready = false
    private var unavailable = false
    private var pending: String? = null
    private lateinit var tts: TextToSpeech

    init {
        tts = TextToSpeech(appContext) { status -> onInit(status) }
    }

    private fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts.setLanguage(Locale.US)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                val uk = tts.setLanguage(Locale.UK)
                unavailable = uk == TextToSpeech.LANG_MISSING_DATA || uk == TextToSpeech.LANG_NOT_SUPPORTED
            }
            ready = !unavailable
            tts.setSpeechRate(Prefs.getSpeechRate(appContext))
            pending?.let { speak(it) }
            pending = null
        } else {
            unavailable = true
        }
    }

    fun speak(text: String) {
        if (text.isBlank()) return
        if (unavailable) {
            Toast.makeText(
                appContext,
                "İngilizce seslendirme bulunamadı. Ayarlar > Metin okuma çıkışı'ndan İngilizce ses paketini indir.",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        if (!ready) {
            pending = text
            return
        }
        tts.setSpeechRate(Prefs.getSpeechRate(appContext))
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "kk-${text.hashCode()}")
    }

    fun stop() {
        if (::tts.isInitialized) {
            runCatching { tts.stop() }
        }
    }

    fun isSpeaking(): Boolean =
        ready && ::tts.isInitialized && runCatching { tts.isSpeaking }.getOrDefault(false)

    fun shutdown() {
        if (::tts.isInitialized) {
            runCatching {
                tts.stop()
                tts.shutdown()
            }
        }
    }
}
