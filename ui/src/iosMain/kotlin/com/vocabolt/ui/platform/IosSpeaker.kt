package com.vocabolt.ui.platform

import platform.AVFAudio.AVSpeechBoundary
import platform.AVFAudio.AVSpeechSynthesisVoice
import platform.AVFAudio.AVSpeechSynthesizer
import platform.AVFAudio.AVSpeechUtterance

class IosSpeaker(
    private val rateProvider: () -> Float
) {
    private val synthesizer = AVSpeechSynthesizer()
    private val enVoice = AVSpeechSynthesisVoice.voiceWithLanguage("en-US")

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

    fun stop() {
        if (synthesizer.isSpeaking()) {
            synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
        }
    }
}
