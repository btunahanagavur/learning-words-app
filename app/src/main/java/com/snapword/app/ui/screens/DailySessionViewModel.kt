package com.snapword.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.repository.WordRepository
import kotlinx.coroutines.flow.StateFlow
import kotlin.random.Random

/**
 * "Bugünkü 5 dakikan". Android ViewModel ince sarmalayıcısı; asıl mantık `:core` içindeki [DailySessionController]'da.
 */
class DailySessionViewModel(
    repository: WordRepository,
    config: () -> SessionConfig,
    clock: () -> Long = System::currentTimeMillis,
    random: Random = Random.Default
) : ViewModel() {

    private val controller = DailySessionController(
        scope = viewModelScope,
        repository = repository,
        config = config,
        clock = clock,
        random = random
    )

    val state: StateFlow<DailySessionUiState> = controller.state

    fun start() = controller.start()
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
        fun factory(repository: WordRepository, prefs: PrefsStore): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    DailySessionViewModel(
                        repository = repository,
                        config = {
                            val s = prefs.settings.value
                            SessionConfig(s.sessionSize, s.newPerDay, s.typingQuestions)
                        }
                    ) as T
            }
    }
}
