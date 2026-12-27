package com.snapword.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.repository.WordRepository
import kotlinx.coroutines.flow.StateFlow
import kotlin.random.Random

/**
 * Günlük tekrar oturumu ve seçili kelimelerle oturum.
 * Asıl mantık `:core` içindeki [DailySessionController]'da.
 */
class DailySessionViewModel(
    repository: WordRepository,
    config: () -> SessionConfig,
    initialSelectedIds: Set<Long> = emptySet(),
    clock: () -> Long = System::currentTimeMillis,
    random: Random = Random.Default
) : ViewModel() {

    private val controller = DailySessionController(
        scope = viewModelScope,
        repository = repository,
        config = config,
        clock = clock,
        random = random,
        autoStart = initialSelectedIds.isEmpty()
    )

    init {
        if (initialSelectedIds.isNotEmpty()) {
            controller.startSelected(initialSelectedIds)
        }
    }

    val state: StateFlow<DailySessionUiState> = controller.state

    fun start() = controller.start()
    fun startSelected(ids: Set<Long>) = controller.startSelected(ids)
    fun choose(option: String) = controller.choose(option)
    fun submitTyped(text: String) = controller.submitTyped(text)
    fun showHint() = controller.showHint()
    fun reveal() = controller.reveal()
    fun selfGrade(knew: Boolean) = controller.selfGrade(knew)
    fun dontKnow() = controller.dontKnow()
    fun alreadyKnowIt() = controller.alreadyKnowIt()
    fun acceptAnyway() = controller.acceptAnyway()
    fun next() = controller.next()

    companion object {
        fun factory(
            repository: WordRepository,
            prefs: PrefsStore,
            initialSelectedIds: Set<Long> = emptySet()
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    DailySessionViewModel(
                        repository = repository,
                        config = {
                            val s = prefs.settings.value
                            SessionConfig(s.sessionSize, s.dailyNewLimit, s.typingQuestions)
                        },
                        initialSelectedIds = initialSelectedIds
                    ) as T
            }
    }
}
