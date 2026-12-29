package com.snapword.app.ui.popup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.snapword.app.data.repository.TranslationPipeline
import com.snapword.app.data.repository.WordRepository
import kotlinx.coroutines.flow.StateFlow

class LookupViewModel(
    repository: WordRepository,
    pipeline: TranslationPipeline,
    autoSaveProvider: () -> Boolean,
    onScheduleDeferredEnrich: (Long) -> Unit = {},
    onScheduleDelayedSweep: () -> Unit = {}
) : ViewModel() {

    private val controller = LookupController(
        scope = viewModelScope,
        repository = repository,
        pipeline = pipeline,
        autoSaveProvider = autoSaveProvider,
        onScheduleDeferredEnrich = onScheduleDeferredEnrich,
        onScheduleDelayedSweep = onScheduleDelayedSweep
    )

    val state: StateFlow<LookupUiState> = controller.state
    val hasRequest: Boolean get() = controller.hasRequest

    fun startWithText(rawText: String, allowAutoSave: Boolean = true) = controller.startWithText(rawText, allowAutoSave = allowAutoSave)
    fun startWaitingForClipboard() = controller.startWaitingForClipboard()
    fun onClipboardResolved(text: String) = controller.onClipboardResolved(text)
    fun selectWordFromMessage(token: String) = controller.selectWordFromMessage(token)
    fun selectCandidate(word: String) = controller.selectCandidate(word)
    fun submitManualQuery(text: String) = controller.submitManualQuery(text)
    fun translateWholeMessage() = controller.translateWholeMessage()
    fun confirmSensitiveLookup() = controller.confirmSensitiveLookup()
    fun declineSensitiveLookup() = controller.declineSensitiveLookup()
    fun refreshCurrent() = controller.refreshCurrent()
    fun retryCurrent() = controller.retryCurrent()
    fun saveManual() = controller.saveManual()
    fun undo() = controller.undo()
    fun revealRecall() = controller.revealRecall()
    fun answerRecall(remembered: Boolean) = controller.answerRecall(remembered)
    fun disableRecallGateAndReveal() = controller.disableRecallGateAndReveal()
    fun saveCustomMeaning(word: String, turkish: String) = controller.saveCustomMeaning(word, turkish)
    fun onDismissed() = controller.onDismissed()

    override fun onCleared() {
        controller.dispose()
        super.onCleared()
    }

    companion object {
        fun factory(
            repository: WordRepository,
            pipeline: TranslationPipeline,
            autoSaveProvider: () -> Boolean,
            onScheduleDeferredEnrich: (Long) -> Unit,
            onScheduleDelayedSweep: () -> Unit = {}
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                LookupViewModel(
                    repository,
                    pipeline,
                    autoSaveProvider,
                    onScheduleDeferredEnrich,
                    onScheduleDelayedSweep
                ) as T
        }
    }
}
