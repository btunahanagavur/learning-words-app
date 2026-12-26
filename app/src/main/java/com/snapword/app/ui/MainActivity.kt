package com.snapword.app.ui

import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.snapword.app.domain.FilterMode
import com.snapword.app.domain.Speaker
import com.snapword.app.domain.TextTokenizer
import com.snapword.app.domain.WordEntry
import com.snapword.app.ui.components.AddEditWordSheet
import com.snapword.app.ui.popup.ProcessTextActivity
import com.snapword.app.ui.screens.FlashcardScreen
import com.snapword.app.ui.screens.FlashcardViewModel
import com.snapword.app.ui.screens.LibraryScreen
import com.snapword.app.ui.screens.QuizScreen
import com.snapword.app.ui.screens.QuizViewModel
import com.snapword.app.ui.screens.SettingsScreen
import com.snapword.app.ui.screens.StatsScreen
import com.snapword.app.ui.screens.StoryScreen
import com.snapword.app.ui.screens.StoryViewModel
import com.snapword.app.ui.screens.StudyHomeScreen
import com.snapword.app.ui.theme.SnapWordTheme
import kotlinx.coroutines.launch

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
    private var clipboardSuggestion by mutableStateOf<String?>(null)
    private var lastDismissedClip by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val container = (application as SnapWordApp).container
        speaker = Speaker(this) { container.prefs.settings.value.speechRate }
        pendingStartRoute = intent?.getStringExtra(EXTRA_START_ROUTE)

        setContent {
            val settings by container.prefs.settings.collectAsStateWithLifecycle()
            SnapWordTheme(themeMode = settings.themeMode) {
                SnapWordRoot(
                    app = application as SnapWordApp,
                    speaker = speaker,
                    clipboardSuggestion = clipboardSuggestion,
                    onUseClipboard = { text ->
                        lastDismissedClip = text
                        clipboardSuggestion = null
                        startActivity(
                            Intent(this, ProcessTextActivity::class.java).apply {
                                putExtra(ProcessTextActivity.EXTRA_INITIAL_TEXT, text)
                            }
                        )
                    },
                    onDismissClipboard = {
                        lastDismissedClip = clipboardSuggestion.orEmpty()
                        clipboardSuggestion = null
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
        val text = runCatching {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return@runCatching ""
            val clip = cm.primaryClip ?: return@runCatching ""
            if (clip.itemCount <= 0) return@runCatching ""
            clip.getItemAt(0).coerceToText(this)?.toString().orEmpty()
        }.getOrDefault("")
        val normalized = TextTokenizer.normalize(text)
        clipboardSuggestion = if (TextTokenizer.isUsefulClipboardText(normalized) && normalized != lastDismissedClip) {
            normalized
        } else {
            null
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(EXTRA_START_ROUTE)?.let { pendingStartRoute = it }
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
    }
}

@Composable
private fun SnapWordRoot(
    app: SnapWordApp,
    speaker: Speaker,
    clipboardSuggestion: String?,
    onUseClipboard: (String) -> Unit,
    onDismissClipboard: () -> Unit,
    startRouteExtra: String?,
    onConsumeStartRoute: () -> Unit
) {
    val container = app.container
    val prefs = container.prefs
    val repo = container.repository
    val settings by prefs.settings.collectAsStateWithLifecycle()
    val stats by remember(settings.dailyGoal) {
        repo.observeDashboardStats(settings.dailyGoal)
    }.collectAsStateWithLifecycle(initialValue = com.snapword.app.domain.DashboardStats(dailyGoal = settings.dailyGoal))
    val isSpeaking by speaker.isSpeaking.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route
    val showBottomBar = currentRoute in BOTTOM_TABS.map { it.route }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(FilterMode.ALL) }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    val libraryWords by remember(searchQuery, filterMode, selectedTag, settings.sortMode) {
        repo.observeWords(searchQuery, filterMode, selectedTag, settings.sortMode)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var showAddSheet by remember { mutableStateOf(false) }
    var addInitialTab by remember { mutableIntStateOf(0) }
    var editingWord by remember { mutableStateOf<WordEntry?>(null) }

    androidx.compose.runtime.LaunchedEffect(startRouteExtra) {
        if (!startRouteExtra.isNullOrBlank()) {
            navController.navigate(startRouteExtra) { launchSingleTop = true }
            onConsumeStartRoute()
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
                        stats = stats,
                        settings = settings,
                        clipboardSuggestion = clipboardSuggestion,
                        onUseClipboard = onUseClipboard,
                        onDismissClipboard = onDismissClipboard,
                        onOpenFlashcards = { navController.navigate(MainActivity.ROUTE_FLASHCARDS) },
                        onOpenQuiz = { navController.navigate(MainActivity.ROUTE_QUIZ) },
                        onOpenStory = { navController.navigate(MainActivity.ROUTE_STORY) },
                        onOpenAdd = { tab ->
                            editingWord = null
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
                        onQueryChange = { searchQuery = it },
                        onFilterChange = { filterMode = it },
                        onTagChange = { selectedTag = it },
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
                            editingWord = item
                            showAddSheet = true
                        },
                        onOpenAdd = {
                            editingWord = null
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

    if (showAddSheet) {
        AddEditWordSheet(
            editingWord = editingWord,
            initialTab = addInitialTab,
            offlineDictionary = container.offlineDictionary,
            pipeline = container.translationPipeline,
            onSpeak = { speaker.speak(it) },
            onUndoQuickSave = { upsert ->
                if (upsert.previous != null) repo.restoreWord(upsert.previous)
                else repo.deleteWord(upsert.id)
            },
            onReSaveQuickWord = { entry ->
                repo.upsertWord(entry, overwriteContent = false, incrementLookup = true)
            },
            onSaveManual = { entry ->
                if (editingWord != null) {
                    repo.updateWordContent(entry)
                } else {
                    val existing = repo.findByWord(entry.word)
                    if (existing != null) false
                    else {
                        repo.upsertWord(entry, overwriteContent = false, incrementLookup = false)
                        showToastMessage("\"${entry.word}\" eklendi.")
                        true
                    }
                }
            },
            onDelete = if (editingWord != null) {
                { item ->
                    repo.deleteWord(item.id)
                    showToastMessage("\"${item.word}\" silindi.")
                }
            } else null,
            onDismiss = {
                showAddSheet = false
                editingWord = null
            }
        )
    }
}
