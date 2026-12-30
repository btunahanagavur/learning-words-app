package com.vocabolt.ui.platform

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import platform.AVFAudio.AVSpeechBoundary
import platform.AVFAudio.AVSpeechSynthesisVoice
import platform.AVFAudio.AVSpeechSynthesizer
import platform.AVFAudio.AVSpeechUtterance

class IosSpeaker(
    private val rateProvider: () -> Float
) {
    private val synthesizer = AVSpeechSynthesizer()
    private val enVoice = AVSpeechSynthesisVoice.voiceWithLanguage("en-US")
    private val trVoice = AVSpeechSynthesisVoice.voiceWithLanguage("tr-TR")

    fun speak(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        if (synthesizer.isSpeaking()) {
            synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
        }
        val utterance = AVSpeechUtterance.speechUtteranceWithString(clean)
        utterance.voice = enVoice
        utterance.rate = rateProvider().coerceIn(0.35f, 0.7f)
        synthesizer.speakUtterance(utterance)
    }

    fun speakTurkish(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || trVoice == null) return
        if (synthesizer.isSpeaking()) {
            synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
        }
        val utterance = AVSpeechUtterance.speechUtteranceWithString(clean)
        utterance.voice = trVoice
        utterance.rate = rateProvider().coerceIn(0.35f, 0.7f)
        synthesizer.speakUtterance(utterance)
    }

    suspend fun speakAndWait(text: String, turkish: Boolean = false) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        if (turkish && trVoice == null) {
            delay((600L + clean.length * 45L).coerceIn(900L, 3_200L))
            return
        }
        if (turkish) speakTurkish(clean) else speak(clean)
        try {
            val maxWaitMs = maxOf(4_500L, clean.length * 140L).coerceAtMost(15_000L)
            var waited = 0L
            delay(180L)
            while (synthesizer.isSpeaking() && waited < maxWaitMs) {
                delay(120L)
                waited += 120L
            }
        } catch (e: CancellationException) {
            stop()
            throw e
        }
    }

    fun stop() {
        if (synthesizer.isSpeaking()) {
            synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
        }
    }
}
