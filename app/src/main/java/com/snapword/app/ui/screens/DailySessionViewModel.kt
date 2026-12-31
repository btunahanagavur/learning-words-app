package com.snapword.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.snapword.app.data.local.PrefsStore
import com.snapword.app.data.local.TrLink
import com.snapword.app.data.repository.PackRepository
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.BadgeState
import com.snapword.app.domain.ExamplePair
import com.snapword.app.domain.study.StudyMode
import kotlinx.coroutines.flow.StateFlow
import kotlin.random.Random

/**
 * Günlük tekrar oturumu, seçili kelimelerle oturum ve kelime paketi oturumu.
 * Asıl mantık `:core` içindeki [DailySessionController]'da.
 */
class DailySessionViewModel(
    repository: WordRepository,
    config: () -> SessionConfig,
    initialSelectedIds: Set<Long> = emptySet(),
    packRepository: PackRepository? = null,
    initialPackId: Long? = null,
    initialPackName: String? = null,
    initialPackRoundSize: Int = 10,
    initialPackPracticeMode: Boolean = false,
    clock: () -> Long = System::currentTimeMillis,
    random: Random = Random.Default,
    trLinkLookup: (suspend (String) -> TrLink?)? = null,
    extraExamplesProvider: (suspend (String) -> List<ExamplePair>)? = null,
    badgeSnapshotProvider: (suspend () -> List<BadgeState>)? = null
) : ViewModel() {

    private val controller = DailySessionController(
        scope = viewModelScope,
        repository = repository,
        config = config,
        clock = clock,
        random = random,
        autoStart = initialSelectedIds.isEmpty() && initialPackId == null,
        trLinkLookup = trLinkLookup,
        extraExamplesProvider = extraExamplesProvider,
        badgeSnapshotProvider = badgeSnapshotProvider
    )

    init {
        if (initialPackId != null && packRepository != null) {
            controller.startPack(
                packRepository = packRepository,
                packId = initialPackId,
                packName = initialPackName.orEmpty().ifBlank { "Paket" },
                roundSize = initialPackRoundSize,
                practiceMode = initialPackPracticeMode
            )
        } else if (initialSelectedIds.isNotEmpty()) {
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
            initialSelectedIds: Set<Long> = emptySet(),
            packRepository: PackRepository? = null,
            initialPackId: Long? = null,
            initialPackName: String? = null,
            initialPackRoundSize: Int = 10,
            initialPackPracticeMode: Boolean = false,
            initialStudyMode: StudyMode = StudyMode.MIXED,
            trLinkLookup: (suspend (String) -> TrLink?)? = null,
            extraExamplesProvider: (suspend (String) -> List<ExamplePair>)? = null,
            badgeSnapshotProvider: (suspend () -> List<BadgeState>)? = null
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    DailySessionViewModel(
                        repository = repository,
                        config = {
                            val s = prefs.settings.value
                            SessionConfig(s.sessionSize, s.dailyNewLimit, s.typingQuestions, initialStudyMode)
                        },
                        initialSelectedIds = initialSelectedIds,
                        packRepository = packRepository,
                        initialPackId = initialPackId,
                        initialPackName = initialPackName,
                        initialPackRoundSize = initialPackRoundSize,
                        initialPackPracticeMode = initialPackPracticeMode,
                        trLinkLookup = trLinkLookup,
                        extraExamplesProvider = extraExamplesProvider,
                        badgeSnapshotProvider = badgeSnapshotProvider
                    ) as T
            }
    }
}
