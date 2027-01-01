package com.snapword.app.ui.screens

import com.snapword.app.ui.components.VbIcons
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snapword.app.data.local.TrLink
import com.snapword.app.design.DesignTokens
import com.snapword.app.domain.DragSelection
import com.snapword.app.domain.FilterMode
import kotlinx.coroutines.delay
import kotlin.math.abs
import com.snapword.app.domain.SortMode
import com.snapword.app.domain.Srs
import com.snapword.app.domain.WordEntry
import com.snapword.app.domain.WordFormat
import com.snapword.app.domain.WordStatus
import com.snapword.app.domain.WordStatusCounts
import com.snapword.app.domain.status
import com.snapword.app.ui.components.VbBanner
import com.snapword.app.ui.components.VbButton
import com.snapword.app.ui.components.VbChoicePill
import com.snapword.app.ui.components.VbDialog
import com.snapword.app.ui.components.VbSearchField
import com.snapword.app.ui.components.VbStatus
import com.snapword.app.ui.components.VbTabItem
import com.snapword.app.ui.components.VbTabs
import com.snapword.app.ui.components.VbTextButton
import com.snapword.app.ui.theme.IpaFontFamily
import com.snapword.app.ui.theme.SnapTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(
    words: List<WordEntry>,
    allWordIds: Set<Long>,
    statusCounts: WordStatusCounts,
    allTags: List<String>,
    query: String,
    filter: FilterMode,
    selectedTag: String?,
    sortMode: SortMode,
    startSelectionMode: Boolean = false,
    missingWords: List<String> = emptyList(),
    fillingMissing: Boolean = false,
    trLinkLookup: suspend (String) -> TrLink? = { null },
    onConsumeStartSelection: () -> Unit = {},
    onFillMissingWords: () -> Unit = {},
    onCopyMissingList: (List<String>) -> Unit = {},
    onDismissMissingWord: (String) -> Unit = {},
    onSaveMissingWord: (String, String) -> Unit = { _, _ -> },
    onQueryChange: (String) -> Unit,
    onFilterChange: (FilterMode) -> Unit,
    onTagChange: (String?) -> Unit,
    onSortChange: (SortMode) -> Unit,
    onSpeak: (String) -> Unit,
    onRequeueWords: (Set<Long>) -> Unit,
    onMarkLearnedWords: (Set<Long>) -> Unit,
    onPauseWords: (Set<Long>) -> Unit,
    onAddTagToWords: (Set<Long>, String) -> Unit,
    onStudySelected: (Set<Long>) -> Unit,
    onCreatePackFromSelected: (Set<Long>) -> Unit = {},
    onDeleteWordsWithUndo: (Set<Long>) -> Unit,
    onEditWord: (WordEntry) -> Unit,
    onOpenAdd: () -> Unit
) {
    val c = SnapTheme.colors
    val s = SnapTheme.strings
    var showSortSheet by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var detailWord by remember { mutableStateOf<WordEntry?>(null) }
    var bulkMenuOpen by remember { mutableStateOf(false) }
    var tagDialogOpen by remember { mutableStateOf(false) }
    var tagInput by remember { mutableStateOf("") }
    var deleteConfirmIds by remember { mutableStateOf<Set<Long>?>(null) }
    var missingExpanded by remember { mutableStateOf(false) }
    var addingMissingWord by remember { mutableStateOf<String?>(null) }
    var missingMeaningInput by remember { mutableStateOf("") }

    LaunchedEffect(startSelectionMode) {
        if (startSelectionMode) {
            selectionMode = true
            onConsumeStartSelection()
        }
    }

    val visibleFilters = remember(statusCounts.paused, filter) {
        buildList {
            add(FilterMode.ALL)
            add(FilterMode.QUEUED)
            add(FilterMode.LEARNING)
            add(FilterMode.LEARNED)
            if (statusCounts.paused > 0 || filter == FilterMode.PAUSED) add(FilterMode.PAUSED)
        }
    }
    LaunchedEffect(visibleFilters) {
        if (filter !in visibleFilters) onFilterChange(FilterMode.ALL)
    }
    LaunchedEffect(allWordIds, statusCounts.total) {
        if (allWordIds.isEmpty() && statusCounts.total > 0) return@LaunchedEffect
        if (selectedIds.any { it !in allWordIds }) selectedIds = selectedIds.intersect(allWordIds)
    }
    LaunchedEffect(words) {
        detailWord = detailWord?.let { d -> words.firstOrNull { it.id == d.id } }
    }

    val now = remember(words, statusCounts) { System.currentTimeMillis() }
    val visibleSelectedCount = remember(words, selectedIds) { words.count { it.id in selectedIds } }
    val allVisibleSelected = words.isNotEmpty() && visibleSelectedCount == words.size
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val currentWords by rememberUpdatedState(words)
    val currentSelectedIds by rememberUpdatedState(selectedIds)
    val edgePx = with(density) { 44.dp.toPx() }
    val maxStepPx = with(density) { 18.dp.toPx() }
    val checkboxHitWidthPx = with(density) { 56.dp.toPx() }
    var activeDrag by remember { mutableStateOf<AndroidCheckboxDragState?>(null) }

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

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectionMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val headerText = if (visibleSelectedCount == selectedIds.size) {
                            s.libSelectedCount.replace("{count}", selectedIds.size.toString())
                        } else {
                            s.libSelectedInView.replace("{total}", selectedIds.size.toString()).replace("{visible}", visibleSelectedCount.toString())
                        }
                        Text(
                            headerText,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = c.text,
                            modifier = Modifier.weight(1f)
                        )
                        VbTextButton(
                            text = if (allVisibleSelected) s.libDeselectList else s.libSelectAll,
                            accent = true,
                            onClick = {
                                val visibleIds = words.map { it.id }.toSet()
                                selectedIds = if (allVisibleSelected) selectedIds - visibleIds else selectedIds + visibleIds
                            }
                        )
                        VbTextButton(s.actionCancel, onClick = {
                            selectionMode = false
                            selectedIds = emptySet()
                        })
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.tabLibrary,
                            style = MaterialTheme.typography.headlineMedium,
                            color = c.text,
                            modifier = Modifier.weight(1f)
                        )
                        VbTextButton(s.actionAddShort, onClick = onOpenAdd, accent = true)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VbSearchField(
                        value = query,
                        onValueChange = onQueryChange,
                        placeholder = s.libSearchHint,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { showSortSheet = true },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(DesignTokens.CONTROL_RADIUS_DP.dp))
                            .background(c.panel)
                    ) {
                        Icon(VbIcons.Sort, contentDescription = s.actionSort, tint = c.dim)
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
                    VbTabItem(SnapTheme.strings.label(mode), count)
                }
                VbTabs(
                    items = tabItems,
                    selectedIndex = visibleFilters.indexOf(filter).coerceAtLeast(0),
                    onSelect = { onFilterChange(visibleFilters[it]) }
                )

                if (allTags.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VbChoicePill(s.libAllTags, selected = selectedTag == null, onClick = { onTagChange(null) })
                        allTags.forEach { tag ->
                            VbChoicePill(
                                "#$tag",
                                selected = selectedTag == tag,
                                onClick = { onTagChange(if (selectedTag == tag) null else tag) }
                            )
                        }
                    }
                }
                if (selectionMode && selectedIds.isEmpty()) {
                    VbBanner(s.libPickBannerAndroid) { }
                }
                if (missingWords.isNotEmpty()) {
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
                                        onClick = onFillMissingWords
                                    )
                                    VbButton(
                                        text = s.missingCopyList,
                                        primary = false,
                                        onClick = { onCopyMissingList(missingWords) }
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
                                                        missingMeaningInput = ""
                                                        addingMissingWord = w
                                                    }
                                                )
                                                Text(
                                                    "×",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = c.dim,
                                                    modifier = Modifier
                                                        .clickable { onDismissMissingWord(w) }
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
            }

            if (words.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (query.isNotBlank()) s.libNoMatch else s.libEmptyView,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.dim
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(selectionMode) {
                            if (!selectionMode) return@pointerInput
                            awaitPointerEventScope {
                                while (true) {
                                    val pressEvent = awaitPointerEvent(PointerEventPass.Initial)
                                    if (pressEvent.type != PointerEventType.Press) continue
                                    val down = pressEvent.changes.firstOrNull { it.pressed && !it.isConsumed } ?: continue
                                    if (down.position.x > checkboxHitWidthPx) continue
                                    val startList = currentWords
                                    val anchorIdx = listState.wordIndexAtY(down.position.y, startList.size) ?: continue
                                    down.consume()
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
                                    activeDrag = AndroidCheckboxDragState(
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
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = if (selectedIds.isNotEmpty()) 92.dp else 28.dp)
                    ) {
                        items(words, key = { it.id }) { item ->
                            val isChecked = item.id in selectedIds
                            val st = item.status(now)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isChecked) c.raised.copy(alpha = 0.7f) else Color.Transparent)
                                    .combinedClickable(
                                        onClick = {
                                            if (selectionMode) {
                                                selectedIds = if (isChecked) selectedIds - item.id else selectedIds + item.id
                                            } else {
                                                detailWord = item
                                            }
                                        },
                                        onLongClick = {
                                            selectionMode = true
                                            selectedIds = selectedIds + item.id
                                        }
                                    )
                                    .padding(vertical = 12.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (selectionMode) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = {
                                            selectedIds = if (isChecked) selectedIds - item.id else selectedIds + item.id
                                        },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = c.accent,
                                            checkmarkColor = c.onAccent,
                                            uncheckedColor = c.dim
                                        ),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        item.word,
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                                        color = c.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        item.turkish,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                        color = c.dim,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                VbStatus(status = st)
                            }
                            HorizontalDivider(color = c.line.copy(alpha = 0.6f), thickness = 1.dp)
                        }
                    }
                }
            }
        }

        // Bottom bulk action bar when items selected
        if (selectedIds.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                shape = RoundedCornerShape(DesignTokens.PANEL_RADIUS_DP.dp),
                color = c.panel,
                border = BorderStroke(1.dp, c.line),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VbTextButton(s.actionLearnedMark, onClick = {
                        onMarkLearnedWords(selectedIds)
                        selectedIds = emptySet()
                        selectionMode = false
                    })
                    VbTextButton(s.actionQueueAll, onClick = {
                        onRequeueWords(selectedIds)
                        selectedIds = emptySet()
                        selectionMode = false
                    })
                    Spacer(Modifier.weight(1f))
                    VbButton(s.actionStudyNow, primary = true, onClick = {
                        val ids = selectedIds
                        selectedIds = emptySet()
                        selectionMode = false
                        onStudySelected(ids)
                    })
                    Box {
                        IconButton(onClick = { bulkMenuOpen = true }, modifier = Modifier.size(34.dp)) {
                            Icon(VbIcons.MoreHoriz, contentDescription = s.actionMore, tint = c.text)
                        }
                        DropdownMenu(expanded = bulkMenuOpen, onDismissRequest = { bulkMenuOpen = false }) {
                            DropdownMenuItem(text = { Text("Etiket ekle") }, onClick = {
                                bulkMenuOpen = false
                                tagInput = ""
                                tagDialogOpen = true
                            })
                            DropdownMenuItem(text = { Text(s.actionCreatePack) }, onClick = {
                                bulkMenuOpen = false
                                val ids = selectedIds
                                selectedIds = emptySet()
                                selectionMode = false
                                onCreatePackFromSelected(ids)
                            })
                            DropdownMenuItem(text = { Text("Tekrarda sorma") }, onClick = {
                                bulkMenuOpen = false
                                onPauseWords(selectedIds)
                                selectedIds = emptySet()
                                selectionMode = false
                            })
                            DropdownMenuItem(text = { Text("Sil", color = c.bad) }, onClick = {
                                bulkMenuOpen = false
                                deleteConfirmIds = selectedIds
                            })
                        }
                    }
                }
            }
        }
    }

    // Single word detail bottom sheet
    detailWord?.let { entry ->
        val st = entry.status(now)
        var detailMenuOpen by remember(entry.id) { mutableStateOf(false) }
        val trLink by produceState<TrLink?>(initialValue = null, entry.word) {
            value = trLinkLookup(entry.word)
        }
        ModalBottomSheet(
            onDismissRequest = { detailWord = null },
            containerColor = c.panel,
            contentColor = c.text
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        VbStatus(st)
                        Text(entry.word, style = MaterialTheme.typography.headlineMedium, color = c.text)
                        if (entry.phonetic.isNotBlank()) {
                            Text(entry.phonetic, fontFamily = IpaFontFamily, fontSize = 14.sp, color = c.dim)
                        }
                    }
                    IconButton(onClick = { onSpeak(entry.word) }) {
                        Icon(VbIcons.VolumeUp, contentDescription = "Seslendir", tint = c.dim)
                    }
                    Box {
                        IconButton(onClick = { detailMenuOpen = true }) {
                            Icon(VbIcons.MoreHoriz, contentDescription = SnapTheme.strings.actionMore, tint = c.dim)
                        }
                        DropdownMenu(expanded = detailMenuOpen, onDismissRequest = { detailMenuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(if (st == WordStatus.PAUSED) SnapTheme.strings.actionQueueAll else SnapTheme.strings.actionDontReview) },
                                onClick = {
                                    detailMenuOpen = false
                                    detailWord = null
                                    if (st == WordStatus.PAUSED) onRequeueWords(setOf(entry.id))
                                    else onPauseWords(setOf(entry.id))
                                }
                            )
                            DropdownMenuItem(text = { Text(SnapTheme.strings.actionEdit) }, onClick = {
                                detailMenuOpen = false
                                detailWord = null
                                onEditWord(entry)
                            })
                            DropdownMenuItem(text = { Text("Sil", color = c.bad) }, onClick = {
                                detailMenuOpen = false
                                detailWord = null
                                onDeleteWordsWithUndo(setOf(entry.id))
                            })
                        }
                    }
                }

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
                    examples.take(2).forEach { ex ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(ex.en, style = MaterialTheme.typography.bodyMedium, color = c.text)
                            if (ex.tr.isNotBlank()) {
                                Text(ex.tr, style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic, color = c.dim)
                            }
                        }
                    }
                }

                if (entry.note.isNotBlank()) {
                    Text("Not: ${entry.note}", style = MaterialTheme.typography.bodySmall, color = c.dim)
                }

                HorizontalDivider(color = c.line, thickness = 1.dp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (st != WordStatus.QUEUED) {
                        VbButton(SnapTheme.strings.actionQueueAll, primary = false, onClick = {
                            detailWord = null
                            onRequeueWords(setOf(entry.id))
                        })
                    } else {
                        Text(SnapTheme.strings.statusQueued, style = MaterialTheme.typography.labelLarge, color = c.dim)
                    }
                    if (st != WordStatus.LEARNED) {
                        VbButton(SnapTheme.strings.actionLearnedMark, primary = false, onClick = {
                            detailWord = null
                            onMarkLearnedWords(setOf(entry.id))
                        })
                    }
                    Spacer(Modifier.weight(1f))
                    Text(Srs.dueLabel(entry, s), style = MaterialTheme.typography.bodySmall, color = c.dim)
                }
            }
        }
    }

    if (showSortSheet) {
        ModalBottomSheet(onDismissRequest = { showSortSheet = false }, containerColor = c.panel, contentColor = c.text) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)
            ) {
                Text(s.libSortTitle, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 8.dp))
                SortMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                onSortChange(mode)
                                showSortSheet = false
                            }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = sortMode == mode, onClick = null)
                        Spacer(Modifier.width(10.dp))
                        Text(SnapTheme.strings.label(mode), style = MaterialTheme.typography.bodyLarge)
                    }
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
                    onAddTagToWords(ids, clean)
                    selectedIds = emptySet()
                    selectionMode = false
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
                onDeleteWordsWithUndo(ids)
                selectedIds = emptySet()
                selectionMode = false
            }
        ) {
            Text(s.libDeleteUndoHint, style = MaterialTheme.typography.bodyMedium, color = c.dim)
        }
    }

    addingMissingWord?.let { targetWord ->
        VbDialog(
            title = targetWord,
            onDismiss = { addingMissingWord = null },
            confirmText = s.actionSave,
            onConfirm = {
                val meaning = missingMeaningInput.trim()
                if (meaning.isNotEmpty()) {
                    onSaveMissingWord(targetWord, meaning)
                }
                addingMissingWord = null
                missingMeaningInput = ""
            }
        ) {
            OutlinedTextField(
                value = missingMeaningInput,
                onValueChange = { missingMeaningInput = it },
                label = { Text(s.popupWriteMeaning) },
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
}

private data class AndroidCheckboxDragState(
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
