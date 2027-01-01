package com.vocabolt.desktop.ui.screens

import com.vocabolt.desktop.ui.components.VbIcons
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snapword.app.data.local.TrLink
import com.snapword.app.data.repository.LookupEvent
import com.snapword.app.design.DesignTokens
import com.snapword.app.domain.DragSelection
import com.snapword.app.domain.FilterMode
import com.snapword.app.domain.SortMode
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordFormat
import com.snapword.app.domain.WordStatus
import com.snapword.app.domain.WordStatusCounts
import com.snapword.app.domain.status
import com.vocabolt.desktop.ui.BulkUndoAction
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.components.VbBanner
import com.vocabolt.desktop.ui.components.VbButton
import com.vocabolt.desktop.ui.components.VbDialog
import com.vocabolt.desktop.ui.components.VbSearchField
import com.vocabolt.desktop.ui.components.VbStatus
import com.vocabolt.desktop.ui.components.VbTabItem
import com.vocabolt.desktop.ui.components.VbTabs
import com.vocabolt.desktop.ui.components.VbTextButton
import com.vocabolt.desktop.ui.theme.IpaFontFamily
import com.vocabolt.desktop.ui.theme.VocaTheme
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryDesktopScreen(appState: DesktopAppState) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val settings by appState.prefs.settings.collectAsState()
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(FilterMode.ALL) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var editorMode by remember { mutableStateOf<EditorState?>(null) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var lastClickedId by remember { mutableStateOf<Long?>(null) }
    var selectionBannerVisible by remember { mutableStateOf(false) }
    var bulkMenuOpen by remember { mutableStateOf(false) }
    var tagDialogOpen by remember { mutableStateOf(false) }
    var tagInput by remember { mutableStateOf("") }
    var deleteConfirmIds by remember { mutableStateOf<Set<Long>?>(null) }
    var missingExpanded by remember { mutableStateOf(false) }
    var fillingMissing by remember { mutableStateOf(false) }

    val searchFocus = remember { FocusRequester() }
    val statusCountsFlow = remember { appState.repository.observeStatusCounts() }
    val statusCounts by statusCountsFlow.collectAsState(initial = WordStatusCounts())
    val allWordIdsFlow = remember { appState.repository.observeAllWordIds() }
    val allWordIds by allWordIdsFlow.collectAsState(initial = emptySet())
    val missingWordsFlow = remember { appState.repository.observeMissingLookupWords() }
    val missingWords by missingWordsFlow.collectAsState(initial = emptyList())

    LaunchedEffect(appState.libraryFocusRequest) {
        if (appState.libraryFocusRequest > 0) {
            runCatching { searchFocus.requestFocus() }
        }
    }
    LaunchedEffect(appState.librarySelectionModeRequest) {
        if (appState.librarySelectionModeRequest) {
            selectionBannerVisible = true
            appState.librarySelectionModeRequest = false
        }
    }

    val visibleFilters = remember(statusCounts.paused) {
        buildList {
            add(FilterMode.ALL)
            add(FilterMode.QUEUED)
            add(FilterMode.LEARNING)
            add(FilterMode.LEARNED)
            if (statusCounts.paused > 0 || filter == FilterMode.PAUSED) {
                add(FilterMode.PAUSED)
            }
        }
    }
    LaunchedEffect(visibleFilters) {
        if (filter !in visibleFilters) filter = FilterMode.ALL
    }

    val wordsFlow = remember(query, filter, selectedTag, settings.sortMode) {
        appState.repository.observeWords(query, filter, selectedTag, settings.sortMode)
    }
    val words by wordsFlow.collectAsState(initial = emptyList())
    val selectedWord = words.firstOrNull { it.id == appState.selectedLibraryWordId } ?: words.firstOrNull()
    val now = remember(words, statusCounts) { System.currentTimeMillis() }
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val currentWords by rememberUpdatedState(words)
    val currentSelectedIds by rememberUpdatedState(selectedIds)
    val currentLastClickedId by rememberUpdatedState(lastClickedId)
    val checkboxHitWidthPx = with(density) { 42.dp.toPx() }
    val edgePx = with(density) { 44.dp.toPx() }
    val maxStepPx = with(density) { 18.dp.toPx() }
    var activeDrag by remember { mutableStateOf<CheckboxDragState?>(null) }

    LaunchedEffect(activeDrag != null) {
        if (activeDrag == null) return@LaunchedEffect
        while (true) {
            val drag = activeDrag ?: break
            val delta = DragSelection.autoScrollDeltaPx(
                pointerY = drag.pointerY,
                viewportHeight = drag.viewportHeight,
                edgePx = edgePx,
                maxStepPx = maxStepPx
            )
            if (delta != 0f) {
                listState.scrollBy(delta)
                val list = currentWords
                val hoveredIdx = listState.wordIndexAtY(drag.pointerY, list.size)
                if (hoveredIdx != null) {
                    selectedIds = DragSelection.applyRange(
                        orderedIds = list.map { it.id },
                        baseSelection = drag.baseIds,
                        anchorIndex = drag.anchorIndex,
                        currentIndex = hoveredIdx,
                        targetSelected = drag.targetSelected
                    )
                }
            }
            delay(16L)
        }
    }

    LaunchedEffect(allWordIds, statusCounts.total) {
        if (allWordIds.isEmpty() && statusCounts.total > 0) return@LaunchedEffect
        if (selectedIds.any { it !in allWordIds }) {
            selectedIds = selectedIds.intersect(allWordIds)
        }
    }

    fun applyRequeue(ids: Set<Long>) {
        if (ids.isEmpty()) return
        appState.launchAction(s.homeRequeueError) {
            val prev = appState.repository.requeueWords(ids)
            if (prev.isNotEmpty()) {
                appState.showPendingUndo(BulkUndoAction.ReviewStates(s.homeRequeuedToast.replace("{count}", prev.size.toString()), prev))
            }
            selectedIds = emptySet()
            selectionBannerVisible = false
        }
    }

    fun applyLearned(ids: Set<Long>) {
        if (ids.isEmpty()) return
        appState.launchAction(s.libUpdateErr) {
            val prev = appState.repository.markWordsLearned(ids)
            if (prev.isNotEmpty()) {
                appState.showPendingUndo(BulkUndoAction.ReviewStates(s.libLearnedToast.replace("{count}", prev.size.toString()), prev))
            }
            selectedIds = emptySet()
            selectionBannerVisible = false
        }
    }

    fun applyPause(ids: Set<Long>) {
        if (ids.isEmpty()) return
        appState.launchAction(s.libUpdateErr) {
            val prev = appState.repository.pauseWords(ids)
            if (prev.isNotEmpty()) {
                appState.showPendingUndo(BulkUndoAction.ReviewStates(s.libPausedToast.replace("{count}", prev.size.toString()), prev))
            }
            selectedIds = emptySet()
            selectionBannerVisible = false
        }
    }

    fun applyDelete(ids: Set<Long>) {
        if (ids.isEmpty()) return
        appState.launchAction("Kelimeler silinemedi.") {
            val deleted = appState.repository.deleteWords(ids)
            if (deleted.isNotEmpty()) {
                appState.showPendingUndo(BulkUndoAction.Deleted("${deleted.size} kelime silindi", deleted))
            }
            if (appState.selectedLibraryWordId in ids) appState.selectedLibraryWordId = null
            selectedIds = emptySet()
            selectionBannerVisible = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when {
                    ev.isCtrlPressed && ev.key == Key.A && editorMode == null && words.isNotEmpty() -> {
                        selectedIds = selectedIds + words.map { it.id }
                        selectionBannerVisible = true
                        true
                    }
                    ev.key == Key.Escape && (selectedIds.isNotEmpty() || selectionBannerVisible) -> {
                        selectedIds = emptySet()
                        selectionBannerVisible = false
                        true
                    }
                    ev.key == Key.Escape && query.isNotEmpty() -> {
                        query = ""
                        true
                    }
                    else -> false
                }
            }
            .focusable()
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Sol panel: arama, sekmeler, liste
            Column(
                modifier = Modifier
                    .weight(1.15f)
                    .fillMaxHeight()
                    .padding(start = 32.dp, end = 24.dp, top = 16.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    VbSearchField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = s.libSearchHintDesktop,
                        focusRequester = searchFocus,
                        modifier = Modifier.weight(1f)
                    )
                    VbButton(
                        text = s.actionAddShort,
                        primary = false,
                        onClick = { editorMode = EditorState.empty() }
                    )
                }

                if (selectionBannerVisible && selectedIds.isEmpty()) {
                    VbBanner(s.libPickBannerDesktop) {
                        VbTextButton(s.actionClose, onClick = { selectionBannerVisible = false })
                    }
                }

                val tabItems = visibleFilters.map { mode ->
                    val count = when (mode) {
                        FilterMode.ALL -> statusCounts.total
                        FilterMode.QUEUED -> statusCounts.queued
                        FilterMode.LEARNING -> statusCounts.learning
                        FilterMode.LEARNED -> statusCounts.learned
                        FilterMode.PAUSED -> statusCounts.paused
                    }
                    VbTabItem(VocaTheme.strings.label(mode), count)
                }
                VbTabs(
                    items = tabItems,
                    selectedIndex = visibleFilters.indexOf(filter).coerceAtLeast(0),
                    onSelect = { filter = visibleFilters[it] }
                )

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        s.libShowingCount.replace("{count}", words.size.toString()),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.dim,
                        modifier = Modifier.weight(1f)
                    )
                    if (selectedTag != null) {
                        VbTextButton("Etiket: $selectedTag ×", onClick = { selectedTag = null }, accent = true)
                    }
                    Box {
                        VbTextButton(
                            "${VocaTheme.strings.actionSortPrefix} ${VocaTheme.strings.label(settings.sortMode)}",
                            onClick = { sortMenuOpen = true }
                        )
                        DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                            SortMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = { Text(VocaTheme.strings.label(mode)) },
                                    onClick = {
                                        appState.prefs.setSortMode(mode)
                                        sortMenuOpen = false
                                    }
                                )
                            }
                        }
                    }
                }

                appState.pendingUndo?.let { undo ->
                    VbBanner(text = undo.label, dotColor = c.accent) {
                        VbTextButton(s.actionUndo, onClick = { appState.performUndo() }, accent = true)
                    }
                }

                if (missingWords.isNotEmpty()) {
                    val copiedText = s.missingCopied
                    Surface(
                        shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp),
                        color = c.panel,
                        border = BorderStroke(1.dp, c.line),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { missingExpanded = !missingExpanded },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${s.missingTitle} (${missingWords.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = c.accentText
                                )
                                Text(
                                    if (missingExpanded) "▲" else "▼",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.dim
                                )
                            }
                            if (missingExpanded) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    VbButton(
                                        text = s.missingFillAll,
                                        primary = true,
                                        enabled = !fillingMissing,
                                        onClick = {
                                            if (!settings.effectiveOnlineEnrichment || !settings.hasApiKey) {
                                                appState.showToast(s.libEnableOnlineGemini)
                                            } else {
                                                fillingMissing = true
                                                appState.launchAction(s.libFillMissingErr) {
                                                    try {
                                                        val count = appState.fillMissingWordsWithGemini(missingWords)
                                                        appState.showToast(
                                                            if (count > 0) s.libWordsAddedToast.replace("{count}", count.toString()) else s.libNoWordsToAdd
                                                        )
                                                    } finally {
                                                        fillingMissing = false
                                                    }
                                                }
                                            }
                                        }
                                    )
                                    VbButton(
                                        text = s.missingCopyList,
                                        primary = false,
                                        onClick = {
                                            runCatching {
                                                val clip = Toolkit.getDefaultToolkit().systemClipboard
                                                clip.setContents(StringSelection(missingWords.joinToString("\n")), null)
                                                appState.showToast(copiedText)
                                            }
                                        }
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    missingWords.forEach { w ->
                                        Surface(
                                            shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp),
                                            color = c.bg,
                                            border = BorderStroke(1.dp, c.line)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    w,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = c.text,
                                                    modifier = Modifier.clickable {
                                                        editorMode = EditorState.empty().copy(word = w)
                                                    }
                                                )
                                                Text(
                                                    "×",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = c.dim,
                                                    modifier = Modifier
                                                        .clickable {
                                                            appState.launchAction(s.libRemoveEntryErr) {
                                                                appState.repository.clearMissingLookupWords(w)
                                                            }
                                                        }
                                                        .padding(horizontal = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (words.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            if (query.isBlank()) s.libEmptyView else s.libNoMatch,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.dim
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val pressEvent = awaitPointerEvent(PointerEventPass.Initial)
                                        if (pressEvent.type != PointerEventType.Press) continue
                                        if (!pressEvent.buttons.isPrimaryPressed) continue
                                        val down = pressEvent.changes.firstOrNull { it.pressed && !it.isConsumed } ?: continue
                                        if (down.position.x > checkboxHitWidthPx) continue
                                        val startList = currentWords
                                        val anchorIdx = listState.wordIndexAtY(down.position.y, startList.size) ?: continue
                                        down.consume()
                                        if (pressEvent.keyboardModifiers.isShiftPressed && currentLastClickedId != null) {
                                            val prevIdx = startList.indexOfFirst { it.id == currentLastClickedId }
                                            if (prevIdx >= 0) {
                                                val start = minOf(prevIdx, anchorIdx)
                                                val end = maxOf(prevIdx, anchorIdx)
                                                selectedIds = currentSelectedIds + startList.subList(start, end + 1).map { it.id }.toSet()
                                            } else {
                                                val anchorId = startList[anchorIdx].id
                                                selectedIds = if (anchorId in currentSelectedIds) currentSelectedIds - anchorId else currentSelectedIds + anchorId
                                                lastClickedId = anchorId
                                            }
                                            continue
                                        }
                                        val baseIds = currentSelectedIds
                                        val anchorId = startList[anchorIdx].id
                                        val targetSelect = anchorId !in baseIds
                                        selectedIds = DragSelection.applyRange(
                                            orderedIds = startList.map { it.id },
                                            baseSelection = baseIds,
                                            anchorIndex = anchorIdx,
                                            currentIndex = anchorIdx,
                                            targetSelected = targetSelect
                                        )
                                        lastClickedId = anchorId
                                        activeDrag = CheckboxDragState(
                                            baseIds = baseIds,
                                            anchorIndex = anchorIdx,
                                            targetSelected = targetSelect,
                                            pointerY = down.position.y,
                                            viewportHeight = size.height.toFloat()
                                        )
                                        val pointerId = down.id
                                        try {
                                            while (true) {
                                                val moveEvent = awaitPointerEvent(PointerEventPass.Initial)
                                                val change = moveEvent.changes.firstOrNull { it.id == pointerId } ?: break
                                                change.consume()
                                                if (!change.pressed) break
                                                activeDrag = activeDrag?.copy(
                                                    pointerY = change.position.y,
                                                    viewportHeight = size.height.toFloat()
                                                )
                                                val curList = currentWords
                                                val hoveredIdx = listState.wordIndexAtY(change.position.y, curList.size)
                                                if (hoveredIdx != null) {
                                                    selectedIds = DragSelection.applyRange(
                                                        orderedIds = curList.map { it.id },
                                                        baseSelection = baseIds,
                                                        anchorIndex = anchorIdx,
                                                        currentIndex = hoveredIdx,
                                                        targetSelected = targetSelect
                                                    )
                                                }
                                            }
                                        } finally {
                                            activeDrag = null
                                        }
                                    }
                                }
                            }
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(words, key = { _, w -> w.id }) { idx, entry ->
                                val isChecked = entry.id in selectedIds
                                val isActive = selectedWord?.id == entry.id && editorMode == null
                                LibraryWordRow(
                                    entry = entry,
                                    status = entry.status(now),
                                    checked = isChecked,
                                    active = isActive,
                                    onToggleCheck = {
                                        selectedIds = if (isChecked) selectedIds - entry.id else selectedIds + entry.id
                                        lastClickedId = entry.id
                                    },
                                    onRowClick = { ctrl, shift ->
                                        when {
                                            shift && lastClickedId != null -> {
                                                val anchorIdx = words.indexOfFirst { it.id == lastClickedId }
                                                if (anchorIdx >= 0) {
                                                    val start = minOf(anchorIdx, idx)
                                                    val end = maxOf(anchorIdx, idx)
                                                    val rangeIds = words.subList(start, end + 1).map { it.id }.toSet()
                                                    selectedIds = selectedIds + rangeIds
                                                } else {
                                                    selectedIds = selectedIds + entry.id
                                                    lastClickedId = entry.id
                                                }
                                            }
                                            ctrl -> {
                                                selectedIds = if (isChecked) selectedIds - entry.id else selectedIds + entry.id
                                                lastClickedId = entry.id
                                            }
                                            else -> {
                                                editorMode = null
                                                appState.selectedLibraryWordId = entry.id
                                                lastClickedId = entry.id
                                            }
                                        }
                                    }
                                )
                                HorizontalDivider(color = c.line.copy(alpha = 0.55f), thickness = 1.dp)
                            }
                            if (selectedIds.isNotEmpty()) {
                                item { Spacer(Modifier.height(76.dp)) }
                            }
                        }
                    }
                }
            }

            VerticalDivider(color = c.line, thickness = 1.dp)

            // Sağ panel: kelime detayı veya ekle/düzenle formu
            Box(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight()
                    .padding(horizontal = 32.dp, vertical = 20.dp)
            ) {
                val activeEditor = editorMode
                when {
                    activeEditor != null -> WordEditorPane(
                        state = activeEditor,
                        onChange = { editorMode = it },
                        onFillMissing = {
                            appState.launchAction(s.libFillFieldsErr) {
                                runCatching {
                                    val filled = appState.pipeline.fillMissingFields(activeEditor.toWordEntry())
                                    editorMode = EditorState.fromEntry(filled, activeEditor.editingId)
                                    appState.showToast(s.libFillFieldsDone)
                                }.onFailure { err ->
                                    if (err is CancellationException) throw err
                                    appState.showToast(err.message ?: s.libFillFieldsErr)
                                }
                            }
                        },
                        onSave = {
                            val entry = activeEditor.toWordEntry()
                            if (entry.word.isBlank() || entry.turkish.isBlank()) {
                                appState.showToast(s.libWordMeaningReq)
                            } else {
                                appState.launchAction("Kelime kaydedilemedi.") {
                                    val ok = if (activeEditor.editingId != null) {
                                        appState.repository.updateWordContent(entry)
                                    } else {
                                        appState.repository.insertManualIfAbsent(entry)
                                    }
                                    if (ok) {
                                        editorMode = null
                                        appState.showToast("Kelime kaydedildi.")
                                    } else {
                                        appState.showToast("Bu kelime zaten defterde mevcut.")
                                    }
                                }
                            }
                        },
                        onCancel = { editorMode = null }
                    )
                    selectedWord != null -> WordDetailPane(
                        entry = selectedWord,
                        status = selectedWord.status(now),
                        trLinkLookup = { w -> appState.dictionary.lookupTrLink(w) },
                        onSpeak = { appState.speaker.speak(selectedWord.word) },
                        onRequeue = { applyRequeue(setOf(selectedWord.id)) },
                        onMarkLearned = { applyLearned(setOf(selectedWord.id)) },
                        onPause = { applyPause(setOf(selectedWord.id)) },
                        onEdit = { editorMode = EditorState.fromEntry(selectedWord, selectedWord.id) },
                        onRefreshOnline = {
                            appState.launchAction(s.libWordUpdateErr) {
                                appState.showToast(s.libWordUpdating.replace("{word}", selectedWord.word))
                                val events = appState.pipeline.lookupAndEnrich(
                                    rawText = selectedWord.word,
                                    forceRefresh = true,
                                    autoSave = true,
                                    contextSentence = selectedWord.contextSentence,
                                    refreshWordId = selectedWord.id
                                ).toList()
                                val last = events.filterIsInstance<LookupEvent.Ready>().lastOrNull()
                                appState.showToast(last?.enrichmentNote ?: s.libWordUpdated)
                            }
                        },
                        onDelete = { applyDelete(setOf(selectedWord.id)) }
                    )
                    else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(s.libSelectWordHint, color = c.dim)
                    }
                }
            }
        }

        // Yüzen toplu işlem çubuğu
        if (selectedIds.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 20.dp),
                shape = RoundedCornerShape(DesignTokens.PANEL_RADIUS_DP.dp),
                color = c.panel,
                border = BorderStroke(1.dp, c.line),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val visibleSelectedCount = words.count { it.id in selectedIds }
                    val bulkLabel = if (visibleSelectedCount == selectedIds.size) {
                        s.libSelectedCount.replace("{count}", selectedIds.size.toString())
                    } else {
                        s.libSelectedInView.replace("{total}", selectedIds.size.toString()).replace("{visible}", visibleSelectedCount.toString())
                    }
                    Text(
                        bulkLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = c.text,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    VbButton(s.actionLearnedMark, primary = false, onClick = { applyLearned(selectedIds) })
                    VbButton(s.actionQueueAll, primary = false, onClick = { applyRequeue(selectedIds) })
                    VbButton(s.actionStudyNow, primary = true, onClick = {
                        val ids = selectedIds
                        selectedIds = emptySet()
                        selectionBannerVisible = false
                        appState.startSelectedSession(ids)
                    })
                    Box {
                        IconButton(onClick = { bulkMenuOpen = true }, modifier = Modifier.size(34.dp)) {
                            Icon(VbIcons.MoreHoriz, contentDescription = s.actionMoreActions, tint = c.text)
                        }
                        DropdownMenu(expanded = bulkMenuOpen, onDismissRequest = { bulkMenuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(s.libAddTag) },
                                onClick = {
                                    bulkMenuOpen = false
                                    tagInput = ""
                                    tagDialogOpen = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(s.actionCreatePack) },
                                onClick = {
                                    bulkMenuOpen = false
                                    val picked = words.filter { it.id in selectedIds }
                                    selectedIds = emptySet()
                                    selectionBannerVisible = false
                                    appState.openCreatePackFromSelection(picked)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(s.actionDontReview) },
                                onClick = {
                                    bulkMenuOpen = false
                                    applyPause(selectedIds)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(s.actionDelete, color = c.bad) },
                                onClick = {
                                    bulkMenuOpen = false
                                    deleteConfirmIds = selectedIds
                                }
                            )
                        }
                    }
                    VbTextButton("Temizle", onClick = {
                        selectedIds = emptySet()
                        selectionBannerVisible = false
                    })
                }
            }
        }
    }

    if (tagDialogOpen) {
        VbDialog(
            title = "Etiket ekle (${selectedIds.size} kelime)",
            onDismiss = { tagDialogOpen = false },
            confirmText = "Ekle",
            onConfirm = {
                val clean = tagInput.trim()
                val ids = selectedIds
                tagDialogOpen = false
                if (clean.isNotEmpty() && ids.isNotEmpty()) {
                    appState.launchAction("Etiket eklenemedi.") {
                        val prev = appState.repository.addTagToWords(ids, clean)
                        if (prev.isNotEmpty()) {
                            appState.showPendingUndo(BulkUndoAction.Tags("${prev.size} kelimeye '$clean' eklendi", prev))
                        }
                        selectedIds = emptySet()
                        selectionBannerVisible = false
                    }
                }
            }
        ) {
            OutlinedTextField(
                value = tagInput,
                onValueChange = { tagInput = it },
                label = { Text("Etiket") },
                singleLine = true,
                shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = c.accent,
                    unfocusedBorderColor = c.line,
                    focusedTextColor = c.text,
                    unfocusedTextColor = c.text
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    deleteConfirmIds?.let { ids ->
        VbDialog(
            title = "${ids.size} kelime silinsin mi?",
            onDismiss = { deleteConfirmIds = null },
            confirmText = "Sil",
            destructive = true,
            onConfirm = {
                deleteConfirmIds = null
                applyDelete(ids)
            }
        ) {
            Text(
                s.libDeleteUndoHint,
                style = MaterialTheme.typography.bodyMedium,
                color = c.dim
            )
        }
    }
}

private data class CheckboxDragState(
    val baseIds: Set<Long>,
    val anchorIndex: Int,
    val targetSelected: Boolean,
    val pointerY: Float,
    val viewportHeight: Float
)

private fun LazyListState.wordIndexAtY(y: Float, wordCount: Int): Int? {
    if (wordCount <= 0) return null
    val items = layoutInfo.visibleItemsInfo.filter { it.index in 0 until wordCount }
    if (items.isEmpty()) return null
    val relY = y - layoutInfo.viewportStartOffset
    return items.firstOrNull { relY >= it.offset && relY <= it.offset + it.size }?.index
        ?: if (relY < items.first().offset) items.first().index
        else if (relY > items.last().offset + items.last().size) items.last().index
        else items.minByOrNull { abs((it.offset + it.size / 2f) - relY) }?.index
}

private fun formatTrPossessiveCount(n: Int): String {
    val suffix = when {
        n == 0 -> "'ı"
        n % 10 == 1 || n % 10 == 5 || n % 10 == 8 -> "'i"
        n % 10 == 2 || n % 10 == 7 -> "'si"
        n % 10 == 3 || n % 10 == 4 -> "'ü"
        n % 10 == 6 -> "'sı"
        n % 10 == 9 -> "'u"
        n % 100 == 10 || n % 100 == 30 -> "'u"
        n % 100 == 20 || n % 100 == 50 -> "'si"
        n % 100 == 40 || n % 100 == 60 || n % 100 == 90 -> "'ı"
        n % 100 == 0 && n > 0 -> "'ü"
        else -> "'i"
    }
    return "$n$suffix"
}

@Composable
private fun LibraryWordRow(
    entry: WordEntry,
    status: WordStatus,
    checked: Boolean,
    active: Boolean,
    onToggleCheck: () -> Unit,
    onRowClick: (ctrl: Boolean, shift: Boolean) -> Unit
) {
    val c = VocaTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val currentOnRowClick by rememberUpdatedState(onRowClick)

    val bg = when {
        checked -> c.raised.copy(alpha = 0.72f)
        active -> c.panel
        hovered -> c.panel.copy(alpha = 0.55f)
        else -> Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bg)
            .hoverable(interaction)
            .pointerInput(entry.id) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press &&
                            event.buttons.isPrimaryPressed &&
                            event.changes.none { it.isConsumed }
                        ) {
                            currentOnRowClick(
                                event.keyboardModifiers.isCtrlPressed,
                                event.keyboardModifiers.isShiftPressed
                            )
                        }
                    }
                }
            }
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = { onToggleCheck() },
            colors = CheckboxDefaults.colors(
                checkedColor = c.accent,
                checkmarkColor = c.onAccent,
                uncheckedColor = c.dim.copy(alpha = 0.6f)
            ),
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = entry.word,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = entry.turkish,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = c.dim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        VbStatus(status = status)
    }
}

@Composable
private fun WordDetailPane(
    entry: WordEntry,
    status: WordStatus,
    trLinkLookup: suspend (String) -> TrLink?,
    onSpeak: () -> Unit,
    onRequeue: () -> Unit,
    onMarkLearned: () -> Unit,
    onPause: () -> Unit,
    onEdit: () -> Unit,
    onRefreshOnline: () -> Unit,
    onDelete: () -> Unit
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    var menuOpen by remember { mutableStateOf(false) }
    val trLink by produceState<TrLink?>(initialValue = null, entry.word) {
        value = trLinkLookup(entry.word)
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                VbStatus(status = status)
                Text(entry.word, style = MaterialTheme.typography.displaySmall, color = c.text)
                if (entry.phonetic.isNotBlank()) {
                    Text(entry.phonetic, fontFamily = IpaFontFamily, fontSize = 14.sp, color = c.dim)
                }
                val meta = listOfNotNull(
                    entry.partOfSpeech.takeIf { it.isNotBlank() },
                    entry.level.takeIf { it.isNotBlank() }
                ).joinToString(" · ")
                if (meta.isNotEmpty()) {
                    Text(meta, style = MaterialTheme.typography.bodySmall, color = c.dim)
                }
            }
            IconButton(onClick = onSpeak) {
                Icon(VbIcons.VolumeUp, contentDescription = "Seslendir", tint = c.dim)
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(VbIcons.MoreHoriz, contentDescription = s.actionMore, tint = c.dim)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(if (status == WordStatus.PAUSED) s.actionQueueAll else s.actionDontReview) },
                        onClick = {
                            menuOpen = false
                            if (status == WordStatus.PAUSED) onRequeue() else onPause()
                        }
                    )
                    DropdownMenuItem(text = { Text(s.actionEdit) }, onClick = { menuOpen = false; onEdit() })
                    DropdownMenuItem(text = { Text(s.actionRefreshOnline) }, onClick = { menuOpen = false; onRefreshOnline() })
                    DropdownMenuItem(text = { Text(s.actionDelete, color = c.bad) }, onClick = { menuOpen = false; onDelete() })
                }
            }
        }

        HorizontalDivider(color = c.line, thickness = 1.dp)

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(entry.turkish, style = MaterialTheme.typography.titleLarge, color = c.text)
            trLink?.let { link ->
                if (link.isSame) {
                    Text(
                        s.trLinkSame.replace("{word}", TrLink.capitalizeTr(link.lookalike)),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.dim
                    )
                } else if (link.isTrap) {
                    val prefix = s.trLinkTrapPrefix
                        .replace("{lookalike}", link.lookalike)
                        .replace("{meaning}", link.realMeaning)
                    val suffix = if (link.useInstead.isNotBlank()) {
                        " " + s.trLinkTrapUse
                            .replace("{lookalike}", link.lookalike)
                            .replace("{instead}", link.useInstead)
                    } else ""
                    Text(prefix + suffix, style = MaterialTheme.typography.bodySmall, color = c.accentText)
                }
            }
        }

        val examples = WordFormat.examples(entry)
        if (examples.isNotEmpty()) {
            HorizontalDivider(color = c.line.copy(alpha = 0.65f), thickness = 1.dp)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                examples.forEach { ex ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(ex.en, style = MaterialTheme.typography.bodyLarge, color = c.text)
                        if (ex.tr.isNotBlank()) {
                            Text(ex.tr, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic, color = c.dim)
                        }
                    }
                }
            }
        }

        if (entry.contextSentence.isNotBlank()) {
            HorizontalDivider(color = c.line.copy(alpha = 0.65f), thickness = 1.dp)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(s.sessionContextSentence, style = MaterialTheme.typography.labelMedium, color = c.dim)
                Text(entry.contextSentence, style = MaterialTheme.typography.bodyMedium, color = c.text)
            }
        }

        if (entry.synonyms.isNotBlank() || entry.antonyms.isNotBlank() || entry.note.isNotBlank() || entry.tags.isNotBlank()) {
            HorizontalDivider(color = c.line.copy(alpha = 0.65f), thickness = 1.dp)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (entry.synonyms.isNotBlank()) Text("${s.libSynonyms}: ${entry.synonyms}", style = MaterialTheme.typography.bodyMedium, color = c.dim)
                if (entry.antonyms.isNotBlank()) Text("${s.libAntonyms}: ${entry.antonyms}", style = MaterialTheme.typography.bodyMedium, color = c.dim)
                if (entry.note.isNotBlank()) Text("Not: ${entry.note}", style = MaterialTheme.typography.bodyMedium, color = c.text)
                if (entry.tags.isNotBlank()) Text("Etiketler: ${entry.tags}", style = MaterialTheme.typography.bodySmall, color = c.dim)
            }
        }

        HorizontalDivider(color = c.line, thickness = 1.dp)

        // Birincil eylemler: Sıraya al (veya "Sırada") + Öğrendim; Tekrarda sorma ⋯ menüsünde
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (status != WordStatus.QUEUED) {
                VbButton(s.actionQueueAll, primary = false, onClick = onRequeue)
            } else {
                Text(s.statusQueued, style = MaterialTheme.typography.labelLarge, color = c.dim, modifier = Modifier.padding(horizontal = 4.dp))
            }
            if (status != WordStatus.LEARNED) {
                VbButton(s.actionLearnedMark, primary = false, onClick = onMarkLearned)
            }
        }

        Text(
            s.libStatsLine.replace("{due}", Srs.dueLabel(entry, s)).replace("{ok}", entry.correctCount.toString()).replace("{wrong}", entry.wrongCount.toString()).replace("{lookups}", entry.lookupCount.toString()),
            style = MaterialTheme.typography.bodySmall,
            color = c.dim
        )
    }
}

private data class EditorState(
    val editingId: Long?,
    val word: String,
    val turkish: String,
    val phonetic: String,
    val pos: String,
    val level: String,
    val exampleEn: String,
    val exampleTr: String,
    val synonyms: String,
    val antonyms: String,
    val tags: String,
    val note: String
) {
    fun toWordEntry(): WordEntry = WordEntry(
        id = editingId ?: 0L,
        word = word,
        turkish = turkish,
        phonetic = phonetic,
        partOfSpeech = pos,
        level = level,
        exampleEn = exampleEn,
        exampleTr = exampleTr,
        synonyms = synonyms,
        antonyms = antonyms,
        tags = tags,
        note = note
    )

    companion object {
        fun empty() = EditorState(null, "", "", "", "", "", "", "", "", "", "", "")

        fun fromEntry(e: WordEntry, id: Long?) = EditorState(
            editingId = id,
            word = e.word,
            turkish = e.turkish,
            phonetic = e.phonetic,
            pos = e.partOfSpeech,
            level = e.level,
            exampleEn = e.exampleEn,
            exampleTr = e.exampleTr,
            synonyms = e.synonyms,
            antonyms = e.antonyms,
            tags = e.tags,
            note = e.note
        )
    }
}

@Composable
private fun WordEditorPane(
    state: EditorState,
    onChange: (EditorState) -> Unit,
    onFillMissing: () -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    val c = VocaTheme.colors
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = c.accent,
        unfocusedBorderColor = c.line,
        focusedTextColor = c.text,
        unfocusedTextColor = c.text,
        cursorColor = c.accent
    )
    val shape = RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp)

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                if (state.editingId == null) VocaTheme.strings.libNewWord else VocaTheme.strings.actionEdit,
                style = MaterialTheme.typography.headlineSmall,
                color = c.text,
                modifier = Modifier.weight(1f)
            )
            VbButton(VocaTheme.strings.libFillEmptyBtn, primary = false, onClick = onFillMissing)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(state.word, { onChange(state.copy(word = it)) }, label = { Text(VocaTheme.strings.libFieldEn) }, singleLine = true, shape = shape, colors = fieldColors, modifier = Modifier.weight(1f))
            OutlinedTextField(state.level, { onChange(state.copy(level = it)) }, label = { Text("Seviye") }, singleLine = true, shape = shape, colors = fieldColors, modifier = Modifier.width(100.dp))
        }
        OutlinedTextField(state.turkish, { onChange(state.copy(turkish = it)) }, label = { Text(VocaTheme.strings.libFieldTr) }, shape = shape, colors = fieldColors, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(state.phonetic, { onChange(state.copy(phonetic = it)) }, label = { Text("Telaffuz (IPA)") }, singleLine = true, shape = shape, colors = fieldColors, modifier = Modifier.weight(1f))
            OutlinedTextField(state.pos, { onChange(state.copy(pos = it)) }, label = { Text(VocaTheme.strings.libFieldPos) }, singleLine = true, shape = shape, colors = fieldColors, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(state.exampleEn, { onChange(state.copy(exampleEn = it)) }, label = { Text(VocaTheme.strings.libFieldExEn) }, shape = shape, colors = fieldColors, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(state.exampleTr, { onChange(state.copy(exampleTr = it)) }, label = { Text(VocaTheme.strings.libFieldExTr) }, shape = shape, colors = fieldColors, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(state.synonyms, { onChange(state.copy(synonyms = it)) }, label = { Text(VocaTheme.strings.libSynonyms) }, singleLine = true, shape = shape, colors = fieldColors, modifier = Modifier.weight(1f))
            OutlinedTextField(state.antonyms, { onChange(state.copy(antonyms = it)) }, label = { Text(VocaTheme.strings.libAntonyms) }, singleLine = true, shape = shape, colors = fieldColors, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(state.tags, { onChange(state.copy(tags = it)) }, label = { Text(VocaTheme.strings.libFieldTags) }, singleLine = true, shape = shape, colors = fieldColors, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(state.note, { onChange(state.copy(note = it)) }, label = { Text("Not") }, shape = shape, colors = fieldColors, modifier = Modifier.fillMaxWidth())

        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            VbButton("Kaydet", primary = true, onClick = onSave)
            VbButton(VocaTheme.strings.actionDismissShort, primary = false, onClick = onCancel)
        }
    }
}
