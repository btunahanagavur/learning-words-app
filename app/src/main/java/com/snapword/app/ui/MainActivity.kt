package com.snapword.app.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.snapword.app.SnapWordApp
import com.snapword.app.domain.Speaker
import com.snapword.app.domain.readAtMost
import com.snapword.app.ui.components.AddEditWordSheet
import com.snapword.app.ui.popup.ClipboardReader
import com.snapword.app.ui.popup.ProcessTextActivity
import com.snapword.app.ui.screens.DailySessionScreen
import com.snapword.app.ui.screens.DailySessionViewModel
import com.snapword.app.ui.screens.FlashcardScreen
import com.snapword.app.ui.screens.FlashcardViewModel
import com.snapword.app.ui.screens.LibraryScreen
import com.snapword.app.ui.screens.LibraryViewModel
import com.snapword.app.ui.screens.QuizScreen
import com.snapword.app.ui.screens.QuizViewModel
import com.snapword.app.ui.screens.SettingsScreen
import com.snapword.app.ui.screens.StatsScreen
import com.snapword.app.ui.screens.StatsViewModel
import com.snapword.app.ui.screens.StoryScreen
import com.snapword.app.ui.screens.StoryViewModel
import com.snapword.app.ui.screens.StudyHomeScreen
import com.snapword.app.ui.theme.SnapTheme
import com.snapword.app.ui.theme.SnapWordTheme
import com.snapword.app.worker.EnrichWordWorker
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class BottomTab(val route: String, val label: String)

private val BOTTOM_TABS = listOf(
    BottomTab(MainActivity.ROUTE_STUDY, "Bugün"),
    BottomTab(MainActivity.ROUTE_LIBRARY, "Defter"),
    BottomTab(MainActivity.ROUTE_PACKS, "Paketler"),
    BottomTab(MainActivity.ROUTE_STATS, "İstatistik")
)

class MainActivity : ComponentActivity() {

    private lateinit var speaker: Speaker
    private var pendingStartRoute by mutableStateOf<String?>(null)
    private var pendingVocaboltUri by mutableStateOf<android.net.Uri?>(null)
    private var clipboardReady by mutableStateOf(false)
    private var lastClipTimestamp by mutableStateOf(0L)
    private var dismissedClipTimestamp by mutableStateOf(-1L)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val container = (application as SnapWordApp).container
        speaker = Speaker(this) { container.prefs.settings.value.speechRate }
        // P0-4 & P0-5: Only honor start_route on fresh launch and whitelist allowed routes
        if (savedInstanceState == null) {
            pendingStartRoute = sanitizeStartRoute(intent?.getStringExtra(EXTRA_START_ROUTE))
            if (intent?.action == Intent.ACTION_VIEW && intent.data != null) {
                pendingVocaboltUri = intent.data
            }
        }

        setContent {
            val settings by container.prefs.settings.collectAsStateWithLifecycle()
            SnapWordTheme(themeMode = settings.themeMode, appLanguage = settings.appLanguage) {
                SnapWordRoot(
                    app = application as SnapWordApp,
                    speaker = speaker,
                    hasClipboardReady = clipboardReady,
                    onUseClipboard = {
                        // P1-9: Read actual clipboard text ONLY on explicit user tap
                        dismissedClipTimestamp = lastClipTimestamp
                        clipboardReady = false
                        val text = ClipboardReader.readText(this)
                        startActivity(
                            Intent(this, ProcessTextActivity::class.java).apply {
                                if (text.isNotBlank()) {
                                    putExtra(ProcessTextActivity.EXTRA_INITIAL_TEXT, text)
                                } else {
                                    action = ProcessTextActivity.ACTION_CLIPBOARD_POPUP
                                }
                            }
                        )
                    },
                    onDismissClipboard = {
                        dismissedClipTimestamp = lastClipTimestamp
                        clipboardReady = false
                    },
                    startRouteExtra = pendingStartRoute,
                    onConsumeStartRoute = { pendingStartRoute = null },
                    incomingVocaboltUri = pendingVocaboltUri,
                    onConsumeVocaboltUri = { pendingVocaboltUri = null }
                )
                RestoredDataPrompt(container.repository)
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) return
        val meta = ClipboardReader.peekMeta(this)
        if (meta.hasSafeText && meta.timestamp != dismissedClipTimestamp) {
            lastClipTimestamp = meta.timestamp
            clipboardReady = true
        } else if (!meta.hasSafeText) {
            clipboardReady = false
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        sanitizeStartRoute(intent.getStringExtra(EXTRA_START_ROUTE))?.let { pendingStartRoute = it }
        if (intent.action == Intent.ACTION_VIEW && intent.data != null) {
            pendingVocaboltUri = intent.data
        }
    }

    override fun onDestroy() {
        speaker.shutdown()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_START_ROUTE = "start_route"
        const val ROUTE_STUDY = "study"
        const val ROUTE_LIBRARY = "library"
        const val ROUTE_PACKS = "packs"
        const val ROUTE_STATS = "stats"
        const val ROUTE_SETTINGS = "settings"
        const val ROUTE_FLASHCARDS = "flashcards"
        const val ROUTE_QUIZ = "quiz"
        const val ROUTE_STORY = "story"
        const val ROUTE_AUDIO_STUDY = "audio_study"
        const val ROUTE_DUEL = "duel"
        const val ROUTE_SESSION = "session"

        private val VALID_START_ROUTES = setOf(
            ROUTE_STUDY,
            ROUTE_LIBRARY,
            ROUTE_PACKS,
            ROUTE_STATS,
            ROUTE_SETTINGS,
            ROUTE_FLASHCARDS,
            ROUTE_QUIZ,
            ROUTE_STORY,
            ROUTE_AUDIO_STUDY,
            ROUTE_DUEL,
            ROUTE_SESSION
        )

        private fun sanitizeStartRoute(raw: String?): String? =
            raw?.takeIf { it in VALID_START_ROUTES }
    }
}

private data class PackSessionLaunch(
    val packId: Long,
    val packName: String,
    val roundSize: Int,
    val practiceMode: Boolean
)

@Composable
private fun SnapWordRoot(
    app: SnapWordApp,
    speaker: Speaker,
    hasClipboardReady: Boolean,
    onUseClipboard: () -> Unit,
    onDismissClipboard: () -> Unit,
    startRouteExtra: String?,
    onConsumeStartRoute: () -> Unit,
    incomingVocaboltUri: android.net.Uri?,
    onConsumeVocaboltUri: () -> Unit
) {
    val container = app.container
    val prefs = container.prefs
    val repo = container.repository
    val packRepo = container.packRepository
    val settings by prefs.settings.collectAsStateWithLifecycle()

    val statsVm: StatsViewModel = viewModel(factory = StatsViewModel.factory(repo, prefs, container.offlineDictionary))
    val libraryVm: LibraryViewModel = viewModel(factory = LibraryViewModel.factory(repo, prefs))
    val stats by statsVm.stats.collectAsStateWithLifecycle()
    val badges by statsVm.badges.collectAsStateWithLifecycle()
    val topField by statsVm.topField.collectAsStateWithLifecycle()
    val bestHour by statsVm.bestHour.collectAsStateWithLifecycle()
    val statusCounts by statsVm.statusCounts.collectAsStateWithLifecycle()
    val pausedUnseenCount by statsVm.pausedUnseenCount.collectAsStateWithLifecycle()
    val learningReport by statsVm.learningReport.collectAsStateWithLifecycle()
    val sessionCounts by statsVm.sessionCounts.collectAsStateWithLifecycle()
    val libraryWords by libraryVm.words.collectAsStateWithLifecycle()
    val allWordIds by libraryVm.allWordIds.collectAsStateWithLifecycle()
    val missingWords by libraryVm.missingWords.collectAsStateWithLifecycle()
    var fillingMissing by remember { mutableStateOf(false) }
    val searchQuery by libraryVm.query.collectAsStateWithLifecycle()
    val filterMode by libraryVm.filter.collectAsStateWithLifecycle()
    val selectedTag by libraryVm.selectedTag.collectAsStateWithLifecycle()
    val isSpeaking by speaker.isSpeaking.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route
    val showBottomBar = currentRoute in BOTTOM_TABS.map { it.route }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var undoTimerJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    var addInitialTab by rememberSaveable { mutableIntStateOf(0) }
    var editingWordId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editingWord by libraryVm.editingWord.collectAsStateWithLifecycle()
    var pendingSessionIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pendingPackSession by remember { mutableStateOf<PackSessionLaunch?>(null) }
    var pendingStudyMode by remember { mutableStateOf(com.snapword.app.domain.study.StudyMode.MIXED) }
    var showGuideDialog by remember { mutableStateOf(false) }
    var pendingPackEntries by remember { mutableStateOf<List<com.snapword.app.domain.WordEntry>?>(null) }
    var pendingPackFile by remember { mutableStateOf<com.snapword.app.domain.VocaboltFile.PackFile?>(null) }
    var librarySelectionPrompt by remember { mutableStateOf(false) }

    LaunchedEffect(showAddSheet, editingWordId) {
        val id = editingWordId
        if (showAddSheet && id != null && editingWord?.id != id) {
            libraryVm.setEditingWord(repo.getById(id))
        }
    }

    fun showToastMessage(msg: String) {
        scope.launch {
            snackbarHostState.showSnackbar(message = msg, duration = SnackbarDuration.Short)
        }
    }

    fun showUndoSnackbar(message: String, onUndo: suspend () -> Int) {
        undoTimerJob?.cancel()
        snackbarHostState.currentSnackbarData?.dismiss()
        undoTimerJob = scope.launch {
            val timer = launch {
                kotlinx.coroutines.delay(15_000L)
                snackbarHostState.currentSnackbarData?.dismiss()
            }
            val res = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "Geri al",
                duration = SnackbarDuration.Indefinite
            )
            timer.cancel()
            if (res == SnackbarResult.ActionPerformed) {
                val restored = onUndo()
                val info = if (restored > 0) "$restored kelime geri alındı." else "Geri alınacak değişiklik kalmadı."
                snackbarHostState.showSnackbar(message = info, duration = SnackbarDuration.Short)
            }
        }
    }

    fun navigateTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(incomingVocaboltUri) {
        val uri = incomingVocaboltUri ?: return@LaunchedEffect
        onConsumeVocaboltUri()
        runCatching {
            val bytes = withContext(kotlinx.coroutines.Dispatchers.IO) {
                app.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.readAtMost(com.snapword.app.domain.BackupManager.MAX_BACKUP_BYTES)
                } ?: throw IllegalStateException("Dosya okunamadı.")
            }
            val decoded = withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.snapword.app.domain.PackTextParser.decodePackBytes(bytes)
            }
            com.snapword.app.domain.BackupManager.parseVocaboltFile(decoded)
        }.onSuccess { parsed ->
            when (parsed) {
                is com.snapword.app.domain.VocaboltFile.PackFile -> {
                    pendingPackFile = parsed
                    if (parsed.truncatedFieldCount > 0) {
                        showToastMessage("${parsed.truncatedFieldCount} uzun alan kısaltıldı.")
                    }
                    navigateTab(MainActivity.ROUTE_PACKS)
                }
                is com.snapword.app.domain.VocaboltFile.NotebookFile -> {
                    com.snapword.app.data.local.AndroidSafetyBackup.createIfNonEmpty(app, repo, packRepo)
                    val statsRes = repo.importBackup(parsed.backup)
                    val pCount = packRepo.importPacksFromBackup(parsed.backup.packs)
                    val pSuffix = if (pCount > 0) ", $pCount paket" else ""
                    val truncSuffix = if (parsed.backup.truncatedFieldCount > 0) " (${parsed.backup.truncatedFieldCount} uzun alan kısaltıldı)" else ""
                    showToastMessage("İçe aktarıldı: ${statsRes.added} yeni, ${statsRes.updated} güncel$pSuffix$truncSuffix.")
                }
            }
        }.onFailure {
            showToastMessage(it.message ?: "Dosya açılamadı.")
        }
    }

    if (!settings.onlineConsentAsked) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { prefs.setOnlineConsent(false) },
            title = { Text(SnapTheme.strings.consentOnlineTitle) },
            text = { Text(SnapTheme.strings.consentOnlineBody) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { prefs.setOnlineConsent(true) }) {
                    Text(SnapTheme.strings.consentOnlineAllow)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { prefs.setOnlineConsent(false) }) {
                    Text(SnapTheme.strings.consentOnlineDeny)
                }
            }
        )
    } else if (showGuideDialog || !settings.onboardingSeen) {
        com.snapword.app.ui.components.OnboardingGuideDialog(
            onDismiss = {
                showGuideDialog = false
                if (!settings.onboardingSeen) prefs.setOnboardingSeen(true)
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                CleanTextBottomBar(
                    currentRoute = currentRoute,
                    onSelect = ::navigateTab
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            NavHost(
                navController = navController,
                startDestination = MainActivity.ROUTE_STUDY
            ) {
                composable(MainActivity.ROUTE_STUDY) {
                    StudyHomeScreen(
                        stats = stats,
                        statusCounts = statusCounts,
                        sessionCounts = sessionCounts,
                        settings = settings,
                        pausedUnseenCount = pausedUnseenCount,
                        hasClipboardReady = hasClipboardReady,
                        onUseClipboard = onUseClipboard,
                        onDismissClipboard = onDismissClipboard,
                        onStartSession = { mode ->
                            undoTimerJob?.cancel()
                            snackbarHostState.currentSnackbarData?.dismiss()
                            pendingSessionIds = emptySet()
                            pendingPackSession = null
                            pendingStudyMode = mode
                            navController.navigate(MainActivity.ROUTE_SESSION)
                        },
                        onPickWords = {
                            librarySelectionPrompt = true
                            navigateTab(MainActivity.ROUTE_LIBRARY)
                        },
                        onRequeuePausedUnseen = {
                            prefs.setPausedPromptHandled(true)
                            scope.launch {
                                val prev = repo.requeuePausedUnseen()
                                if (prev.isNotEmpty()) {
                                    showUndoSnackbar("${prev.size} kelime sıraya alındı") {
                                        repo.restoreReviewStates(prev)
                                    }
                                }
                            }
                        },
                        onDismissPausedPrompt = { prefs.setPausedPromptHandled(true) },
                        onOpenFlashcards = { navController.navigate(MainActivity.ROUTE_FLASHCARDS) },
                        onOpenQuiz = { navController.navigate(MainActivity.ROUTE_QUIZ) },
                        onOpenStory = { navController.navigate(MainActivity.ROUTE_STORY) },
                        onOpenAudio = { navController.navigate(MainActivity.ROUTE_AUDIO_STUDY) },
                        onOpenDuel = { navController.navigate(MainActivity.ROUTE_DUEL) },
                        onOpenAdd = { tab ->
                            libraryVm.setEditingWord(null)
                            editingWordId = null
                            addInitialTab = tab
                            showAddSheet = true
                        },
                        onOpenLibrary = { navigateTab(MainActivity.ROUTE_LIBRARY) },
                        onOpenSettings = { navController.navigate(MainActivity.ROUTE_SETTINGS) },
                        onOpenGuide = { showGuideDialog = true },
                        onDismissBanner = { prefs.setFreeBannerDismissed(true) }
                    )
                }

                composable(MainActivity.ROUTE_LIBRARY) {
                    val copiedText = SnapTheme.strings.missingCopied
                    LibraryScreen(
                        words = libraryWords,
                        allWordIds = allWordIds,
                        statusCounts = statusCounts,
                        allTags = stats.allTags,
                        query = searchQuery,
                        filter = filterMode,
                        selectedTag = selectedTag,
                        sortMode = settings.sortMode,
                        startSelectionMode = librarySelectionPrompt,
                        missingWords = missingWords,
                        fillingMissing = fillingMissing,
                        trLinkLookup = { container.offlineDictionary.lookupTrLink(it) },
                        onConsumeStartSelection = { librarySelectionPrompt = false },
                        onFillMissingWords = {
                            val apiKey = prefs.getApiKey()
                            if (!settings.effectiveOnlineEnrichment || apiKey.isBlank()) {
                                showToastMessage("Önce Ayarlar'dan çevrimiçi zenginleştirmeyi açıp Gemini anahtarı ekle.")
                            } else {
                                val safeWords = missingWords
                                    .map { it.trim() }
                                    .filter { it.isNotEmpty() && com.snapword.app.domain.SensitiveText.find(it) == null }
                                    .distinctBy { com.snapword.app.domain.SearchFold.normalizeKey(it) }
                                    .take(20)
                                if (safeWords.isEmpty()) {
                                    showToastMessage("Eklenecek uygun kelime bulunamadı.")
                                } else {
                                    fillingMissing = true
                                    scope.launch {
                                        try {
                                            val translated = com.snapword.app.data.remote.GeminiTranslator.translateBatch(
                                                words = safeWords,
                                                apiKey = apiKey,
                                                model = settings.model
                                            )
                                            var added = 0
                                            val handledKeys = mutableSetOf<String>()
                                            for (original in safeWords) {
                                                val origKey = com.snapword.app.domain.SearchFold.normalizeKey(original)
                                                val line = translated[origKey] ?: continue
                                                repo.upsertWord(
                                                    com.snapword.app.domain.WordEntry(
                                                        word = line.word.ifBlank { original },
                                                        turkish = line.meaning,
                                                        exampleEn = line.example,
                                                        exampleTr = line.exampleMeaning,
                                                        enrichState = com.snapword.app.domain.WordEntry.ENRICH_DONE
                                                    ),
                                                    overwriteContent = false,
                                                    incrementLookup = false
                                                )
                                                repo.clearMissingLookupWords(origKey)
                                                val lineKey = com.snapword.app.domain.SearchFold.normalizeKey(line.word)
                                                if (lineKey.isNotEmpty() && lineKey != origKey) {
                                                    repo.clearMissingLookupWords(lineKey)
                                                }
                                                handledKeys.add(origKey)
                                                added++
                                            }
                                            for ((k, line) in translated) {
                                                if (k !in handledKeys) {
                                                    repo.upsertWord(
                                                        com.snapword.app.domain.WordEntry(
                                                            word = line.word,
                                                            turkish = line.meaning,
                                                            exampleEn = line.example,
                                                            exampleTr = line.exampleMeaning,
                                                            enrichState = com.snapword.app.domain.WordEntry.ENRICH_DONE
                                                        ),
                                                        overwriteContent = false,
                                                        incrementLookup = false
                                                    )
                                                    repo.clearMissingLookupWords(k)
                                                    added++
                                                }
                                            }
                                            showToastMessage(if (added > 0) "$added kelime eklendi." else "Eklenecek uygun kelime bulunamadı.")
                                        } catch (e: kotlinx.coroutines.CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            showToastMessage(e.message ?: "Eksik kelimeler doldurulamadı.")
                                        } finally {
                                            fillingMissing = false
                                        }
                                    }
                                }
                            }
                        },
                        onCopyMissingList = { list ->
                            val cm = app.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("VocaBolt", list.joinToString("\n")))
                            showToastMessage(copiedText)
                        },
                        onDismissMissingWord = { w ->
                            scope.launch { repo.clearMissingLookupWords(w) }
                        },
                        onSaveMissingWord = { w, meaning ->
                            scope.launch {
                                repo.upsertWord(
                                    com.snapword.app.domain.WordEntry(
                                        word = w.trim(),
                                        turkish = meaning.trim(),
                                        enrichState = com.snapword.app.domain.WordEntry.ENRICH_DONE
                                    ),
                                    overwriteContent = false,
                                    incrementLookup = false
                                )
                                showToastMessage("Kelime kaydedildi.")
                            }
                        },
                        onQueryChange = libraryVm::setQuery,
                        onFilterChange = libraryVm::setFilter,
                        onTagChange = libraryVm::setSelectedTag,
                        onSortChange = { prefs.setSortMode(it) },
                        onSpeak = { speaker.speak(it) },
                        onRequeueWords = { ids ->
                            scope.launch {
                                val prev = repo.requeueWords(ids)
                                if (prev.isNotEmpty()) {
                                    showUndoSnackbar("${prev.size} kelime sıraya alındı") {
                                        repo.restoreReviewStates(prev)
                                    }
                                }
                            }
                        },
                        onMarkLearnedWords = { ids ->
                            scope.launch {
                                val prev = repo.markWordsLearned(ids)
                                if (prev.isNotEmpty()) {
                                    showUndoSnackbar("${prev.size} kelime öğrenildi sayıldı") {
                                        repo.restoreReviewStates(prev)
                                    }
                                }
                            }
                        },
                        onPauseWords = { ids ->
                            scope.launch {
                                val prev = repo.pauseWords(ids)
                                if (prev.isNotEmpty()) {
                                    showUndoSnackbar("${prev.size} kelime tekrardan çıkarıldı") {
                                        repo.restoreReviewStates(prev)
                                    }
                                }
                            }
                        },
                        onAddTagToWords = { ids, tag ->
                            scope.launch {
                                val prev = repo.addTagToWords(ids, tag)
                                if (prev.isNotEmpty()) {
                                    showUndoSnackbar("${prev.size} kelimeye '$tag' eklendi") {
                                        repo.restoreTags(prev)
                                    }
                                }
                            }
                        },
                        onStudySelected = { ids ->
                            if (ids.isNotEmpty()) {
                                undoTimerJob?.cancel()
                                snackbarHostState.currentSnackbarData?.dismiss()
                                pendingSessionIds = ids
                                pendingPackSession = null
                                pendingStudyMode = com.snapword.app.domain.study.StudyMode.MIXED
                                navController.navigate(MainActivity.ROUTE_SESSION)
                            }
                        },
                        onCreatePackFromSelected = { ids ->
                            if (ids.isNotEmpty()) {
                                val picked = libraryWords.filter { it.id in ids }
                                pendingPackEntries = picked
                                navigateTab(MainActivity.ROUTE_PACKS)
                            }
                        },
                        onDeleteWordsWithUndo = { ids ->
                            scope.launch {
                                val deleted = repo.deleteWords(ids)
                                if (deleted.isNotEmpty()) {
                                    showUndoSnackbar("${deleted.size} kelime silindi") {
                                        repo.restoreDeletedWords(deleted)
                                    }
                                }
                            }
                        },
                        onEditWord = { item ->
                            libraryVm.setEditingWord(item)
                            editingWordId = item.id
                            showAddSheet = true
                        },
                        onOpenAdd = {
                            libraryVm.setEditingWord(null)
                            editingWordId = null
                            addInitialTab = 0
                            showAddSheet = true
                        }
                    )
                }

                composable(MainActivity.ROUTE_PACKS) {
                    com.snapword.app.ui.screens.PacksScreen(
                        packRepository = packRepo,
                        wordRepository = repo,
                        offlineDictionary = container.offlineDictionary,
                        packCatalog = container.packCatalog,
                        prefs = prefs,
                        pendingCreateEntries = pendingPackEntries,
                        onConsumeCreateEntries = { pendingPackEntries = null },
                        pendingPackFile = pendingPackFile,
                        onConsumePendingPackFile = { pendingPackFile = null },
                        onStartPackStudy = { packId, packName, roundSize, practiceMode ->
                            undoTimerJob?.cancel()
                            snackbarHostState.currentSnackbarData?.dismiss()
                            pendingSessionIds = emptySet()
                            pendingPackSession = PackSessionLaunch(packId, packName, roundSize, practiceMode)
                            pendingStudyMode = com.snapword.app.domain.study.StudyMode.MIXED
                            navController.navigate(MainActivity.ROUTE_SESSION)
                        },
                        onOpenSettings = { navController.navigate(MainActivity.ROUTE_SETTINGS) },
                        onShowMessage = ::showToastMessage
                    )
                }

                composable(MainActivity.ROUTE_STATS) {
                    StatsScreen(
                        stats = stats,
                        onSpeak = { speaker.speak(it) },
                        learningReport = learningReport,
                        onStudyWords = { ids ->
                            if (ids.isNotEmpty()) {
                                undoTimerJob?.cancel()
                                snackbarHostState.currentSnackbarData?.dismiss()
                                pendingSessionIds = ids
                                pendingPackSession = null
                                pendingStudyMode = com.snapword.app.domain.study.StudyMode.MIXED
                                navController.navigate(MainActivity.ROUTE_SESSION)
                            }
                        },
                        badges = badges,
                        topField = topField,
                        showStreakRuleNotice = !settings.streakRuleNoticeSeen && stats.totalReviews > 0,
                        onDismissStreakRuleNotice = { prefs.setStreakRuleNoticeSeen(true) },
                        bestHour = bestHour,
                        reminderEnabled = settings.reminderEnabled,
                        reminderHour = settings.reminderHour,
                        onApplyBestHourReminder = { hour ->
                            prefs.setReminderHour(hour)
                            prefs.setReminderEnabled(true)
                            com.snapword.app.worker.ReminderScheduler.scheduleNext(app, hour)
                            showToastMessage("Günlük hatırlatma ${com.snapword.app.domain.study.BestStudyHour.formatHour(hour)} olarak ayarlandı.")
                        }
                    )
                }

                composable(MainActivity.ROUTE_SETTINGS) {
                    SettingsScreen(
                        settings = settings,
                        prefs = prefs,
                        repository = repo,
                        offlineDictionary = container.offlineDictionary,
                        onSpeakSample = { speaker.speak(it) },
                        onShowMessage = ::showToastMessage,
                        packRepository = packRepo,
                        onOpenPackFromFile = { pf ->
                            pendingPackFile = pf
                            navigateTab(MainActivity.ROUTE_PACKS)
                        },
                        syncManager = container.syncManager,
                        aiProxyAuth = container.aiProxyAuth,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(MainActivity.ROUTE_SESSION) {
                    val selectedForRun = remember { pendingSessionIds }
                    val packForRun = remember { pendingPackSession }
                    val modeForRun = remember { pendingStudyMode }
                    val vm: DailySessionViewModel = viewModel(
                        factory = DailySessionViewModel.factory(
                            repository = repo,
                            prefs = prefs,
                            initialSelectedIds = selectedForRun,
                            packRepository = packRepo,
                            initialPackId = packForRun?.packId,
                            initialPackName = packForRun?.packName,
                            initialPackRoundSize = packForRun?.roundSize ?: 10,
                            initialPackPracticeMode = packForRun?.practiceMode ?: false,
                            initialStudyMode = modeForRun,
                            trLinkLookup = { container.offlineDictionary.lookupTrLink(it) },
                            extraExamplesProvider = { container.offlineDictionary.examplesForWord(it) },
                            badgeSnapshotProvider = {
                                repo.computeProgressBadges(
                                    fieldLookup = { words -> container.offlineDictionary.fieldsForWords(words) },
                                    trapLookup = { words -> container.offlineDictionary.trapWords(words) },
                                    legacyBestStreak = prefs.settings.value.legacyBestStreak
                                ).second
                            }
                        )
                    )
                    DailySessionScreen(
                        viewModel = vm,
                        remainingQueued = sessionCounts.totalQueued,
                        autoSpeak = settings.autoSpeak,
                        onSpeak = { speaker.speak(it) },
                        onBack = {
                            if (settings.syncEnabled) {
                                container.syncManager.triggerImmediateBackgroundSync()
                            }
                            pendingSessionIds = emptySet()
                            pendingPackSession = null
                            navController.popBackStack()
                        }
                    )
                }

                composable(MainActivity.ROUTE_FLASHCARDS) {
                    val vm: FlashcardViewModel = viewModel(factory = FlashcardViewModel.factory(repo, prefs))
                    FlashcardScreen(
                        viewModel = vm,
                        autoSpeak = settings.autoSpeak,
                        onSpeak = { speaker.speak(it) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(MainActivity.ROUTE_QUIZ) {
                    val vm: QuizViewModel = viewModel(factory = QuizViewModel.factory(repo))
                    QuizScreen(
                        viewModel = vm,
                        onSpeak = { speaker.speak(it) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(MainActivity.ROUTE_STORY) {
                    val vm: StoryViewModel = viewModel(
                        factory = StoryViewModel.factory(repo, prefs, container.offlineDictionary)
                    )
                    StoryScreen(
                        viewModel = vm,
                        isSpeaking = isSpeaking,
                        onSpeak = { speaker.speak(it) },
                        onStopSpeak = { speaker.stop() },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(MainActivity.ROUTE_AUDIO_STUDY) {
                    com.snapword.app.ui.screens.AudioStudyScreen(
                        repository = repo,
                        packRepository = packRepo,
                        speaker = speaker,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(MainActivity.ROUTE_DUEL) {
                    com.snapword.app.ui.screens.WordDuelScreen(
                        repository = repo,
                        packRepository = packRepo,
                        offlineDictionary = container.offlineDictionary,
                        onShowMessage = ::showToastMessage,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }

    LaunchedEffect(settings.syncEnabled) {
        if (settings.syncEnabled) {
            container.syncManager.triggerImmediateBackgroundSync()
        }
    }

    LaunchedEffect(startRouteExtra) {
        if (!startRouteExtra.isNullOrBlank()) {
            if (startRouteExtra in BOTTOM_TABS.map { it.route }) {
                navigateTab(startRouteExtra)
            } else {
                pendingSessionIds = emptySet()
                pendingPackSession = null
                navController.navigate(startRouteExtra) { launchSingleTop = true }
            }
            onConsumeStartRoute()
        }
    }

    if (showAddSheet && (editingWordId == null || editingWord != null)) {
        AddEditWordSheet(
            editingWord = editingWord,
            initialTab = addInitialTab,
            offlineDictionary = container.offlineDictionary,
            pipeline = container.translationPipeline,
            onSpeak = { speaker.speak(it) },
            onUndoQuickSave = { upsert ->
                withContext(NonCancellable) {
                    val prev = upsert.previous
                    if (prev != null) repo.restoreWord(prev)
                    else repo.deleteWord(upsert.id)
                }
            },
            onReSaveQuickWord = { entry ->
                repo.upsertWord(entry, overwriteContent = false, incrementLookup = true)
            },
            onSaveManual = { entry ->
                if (editingWord != null) {
                    repo.updateWordContent(entry)
                } else {
                    val inserted = repo.insertManualIfAbsent(entry)
                    if (inserted) {
                        showToastMessage("\"${entry.word}\" eklendi.")
                    }
                    inserted
                }
            },
            onDelete = if (editingWord != null) {
                { item ->
                    withContext(NonCancellable) {
                        repo.deleteWord(item.id)
                    }
                    showToastMessage("\"${item.word}\" silindi.")
                }
            } else null,
            onScheduleDeferredEnrich = { id -> EnrichWordWorker.enqueue(app, id) },
            onDismiss = {
                showAddSheet = false
                libraryVm.setEditingWord(null)
                editingWordId = null
            }
        )
    }
}

@Composable
private fun CleanTextBottomBar(
    currentRoute: String?,
    onSelect: (String) -> Unit
) {
    val c = SnapTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.bg)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = c.line, thickness = 1.dp)
        Row(
            modifier = Modifier.fillMaxWidth().height(52.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val strings = SnapTheme.strings
            BOTTOM_TABS.forEach { tab ->
                val selected = currentRoute == tab.route
                val tabLabel = when (tab.route) {
                    MainActivity.ROUTE_STUDY -> strings.tabToday
                    MainActivity.ROUTE_LIBRARY -> strings.tabLibrary
                    MainActivity.ROUTE_PACKS -> strings.tabPacks
                    MainActivity.ROUTE_STATS -> strings.tabStats
                    else -> tab.label
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clickable { onSelect(tab.route) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = tabLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) c.text else c.dim,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .width(if (selected) 24.dp else 0.dp)
                            .height(2.dp)
                            .background(if (selected) c.accent else Color.Transparent)
                    )
                }
            }
        }
    }
}
