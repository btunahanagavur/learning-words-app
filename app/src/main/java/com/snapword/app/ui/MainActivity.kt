package com.snapword.app.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.snapword.app.SnapWordApp
import com.snapword.app.domain.Speaker
import com.snapword.app.domain.WordEntry
import com.snapword.app.ui.components.AddEditWordSheet
import com.snapword.app.ui.components.DailySessionCard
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
import com.snapword.app.ui.theme.SnapWordTheme
import com.snapword.app.worker.EnrichWordWorker
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class BottomTab(val route: String, val label: String, val icon: ImageVector)

private val BOTTOM_TABS = listOf(
    BottomTab(MainActivity.ROUTE_STUDY, "Çalış", Icons.Rounded.PlayArrow),
    BottomTab(MainActivity.ROUTE_LIBRARY, "Defterim", Icons.Rounded.Book),
    BottomTab(MainActivity.ROUTE_STATS, "İstatistik", Icons.Rounded.BarChart),
    BottomTab(MainActivity.ROUTE_SETTINGS, "Ayarlar", Icons.Rounded.Settings)
)

class MainActivity : ComponentActivity() {

    private lateinit var speaker: Speaker
    private var pendingStartRoute by mutableStateOf<String?>(null)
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
        }

        setContent {
            val settings by container.prefs.settings.collectAsStateWithLifecycle()
            SnapWordTheme(themeMode = settings.themeMode) {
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
                    onConsumeStartRoute = { pendingStartRoute = null }
                )
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) return
        // P1-9: Inspect metadata ONLY — never read clipboard contents unprompted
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
    }

    override fun onDestroy() {
        speaker.shutdown()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_START_ROUTE = "start_route"
        const val ROUTE_STUDY = "study"
        const val ROUTE_LIBRARY = "library"
        const val ROUTE_STATS = "stats"
        const val ROUTE_SETTINGS = "settings"
        const val ROUTE_FLASHCARDS = "flashcards"
        const val ROUTE_QUIZ = "quiz"
        const val ROUTE_STORY = "story"
        const val ROUTE_SESSION = "session"

        private val VALID_START_ROUTES = setOf(
            ROUTE_STUDY,
            ROUTE_LIBRARY,
            ROUTE_STATS,
            ROUTE_SETTINGS,
            ROUTE_FLASHCARDS,
            ROUTE_QUIZ,
            ROUTE_STORY,
            ROUTE_SESSION
        )

        private fun sanitizeStartRoute(raw: String?): String? =
            raw?.takeIf { it in VALID_START_ROUTES }
    }
}

@Composable
private fun SnapWordRoot(
    app: SnapWordApp,
    speaker: Speaker,
    hasClipboardReady: Boolean,
    onUseClipboard: () -> Unit,
    onDismissClipboard: () -> Unit,
    startRouteExtra: String?,
    onConsumeStartRoute: () -> Unit
) {
    val container = app.container
    val prefs = container.prefs
    val repo = container.repository
    val settings by prefs.settings.collectAsStateWithLifecycle()

    val statsVm: StatsViewModel = viewModel(factory = StatsViewModel.factory(repo, prefs))
    val libraryVm: LibraryViewModel = viewModel(factory = LibraryViewModel.factory(repo, prefs))
    val stats by statsVm.stats.collectAsStateWithLifecycle()
    val sessionCounts by statsVm.sessionCounts.collectAsStateWithLifecycle()
    val libraryWords by libraryVm.words.collectAsStateWithLifecycle()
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

    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    var addInitialTab by rememberSaveable { mutableIntStateOf(0) }
    var editingWordId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editingWord by libraryVm.editingWord.collectAsStateWithLifecycle()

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

    fun navigateTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    BOTTOM_TABS.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { navigateTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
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
                        dailySession = {
                            DailySessionCard(
                                counts = sessionCounts,
                                onStart = { navController.navigate(MainActivity.ROUTE_SESSION) }
                            )
                        },
                        stats = stats,
                        settings = settings,
                        hasClipboardReady = hasClipboardReady,
                        onUseClipboard = onUseClipboard,
                        onDismissClipboard = onDismissClipboard,
                        onOpenFlashcards = { navController.navigate(MainActivity.ROUTE_FLASHCARDS) },
                        onOpenQuiz = { navController.navigate(MainActivity.ROUTE_QUIZ) },
                        onOpenStory = { navController.navigate(MainActivity.ROUTE_STORY) },
                        onOpenAdd = { tab ->
                            libraryVm.setEditingWord(null)
                            editingWordId = null
                            addInitialTab = tab
                            showAddSheet = true
                        },
                        onOpenLibrary = { navigateTab(MainActivity.ROUTE_LIBRARY) },
                        onOpenSettings = { navigateTab(MainActivity.ROUTE_SETTINGS) },
                        onDismissBanner = { prefs.setFreeBannerDismissed(true) }
                    )
                }

                composable(MainActivity.ROUTE_LIBRARY) {
                    LibraryScreen(
                        words = libraryWords,
                        allTags = stats.allTags,
                        query = searchQuery,
                        filter = filterMode,
                        selectedTag = selectedTag,
                        sortMode = settings.sortMode,
                        onQueryChange = libraryVm::setQuery,
                        onFilterChange = libraryVm::setFilter,
                        onTagChange = libraryVm::setSelectedTag,
                        onSortChange = { prefs.setSortMode(it) },
                        onSpeak = { speaker.speak(it) },
                        onToggleLearned = { item ->
                            scope.launch { repo.setLearned(item.id, !item.learned) }
                        },
                        onDeleteWithUndo = { item ->
                            scope.launch {
                                repo.deleteWord(item.id)
                                val res = snackbarHostState.showSnackbar(
                                    message = "\"${item.word}\" silindi",
                                    actionLabel = "Geri Al",
                                    duration = SnackbarDuration.Short
                                )
                                if (res == SnackbarResult.ActionPerformed) {
                                    repo.restoreWord(item)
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

                composable(MainActivity.ROUTE_STATS) {
                    StatsScreen(
                        stats = stats,
                        onSpeak = { speaker.speak(it) }
                    )
                }

                composable(MainActivity.ROUTE_SETTINGS) {
                    SettingsScreen(
                        settings = settings,
                        prefs = prefs,
                        repository = repo,
                        offlineDictionary = container.offlineDictionary,
                        onSpeakSample = { speaker.speak(it) },
                        onShowMessage = ::showToastMessage
                    )
                }

                composable(MainActivity.ROUTE_SESSION) {
                    val vm: DailySessionViewModel = viewModel(factory = DailySessionViewModel.factory(repo, prefs))
                    DailySessionScreen(
                        viewModel = vm,
                        autoSpeak = settings.autoSpeak,
                        onSpeak = { speaker.speak(it) },
                        onBack = { navController.popBackStack() }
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
                    val vm: StoryViewModel = viewModel(factory = StoryViewModel.factory(repo, prefs))
                    StoryScreen(
                        viewModel = vm,
                        isSpeaking = isSpeaking,
                        onSpeak = { speaker.speak(it) },
                        onStopSpeak = { speaker.stop() },
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }

    // P0-5: Run AFTER NavHost is composed so navigation graph is guaranteed ready
    LaunchedEffect(startRouteExtra) {
        if (!startRouteExtra.isNullOrBlank()) {
            if (startRouteExtra in BOTTOM_TABS.map { it.route }) {
                navigateTab(startRouteExtra)
            } else {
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
