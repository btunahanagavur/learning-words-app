package com.snapword.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.snapword.app.data.local.OfflineDictionary
import com.snapword.app.data.remote.CatalogExamDate
import com.snapword.app.data.repository.PackRepository
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.PackPreviewItem
import com.snapword.app.domain.PackSummary
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.classroom.ClassQr
import com.snapword.app.domain.classroom.ClassroomHelper
import com.snapword.app.domain.study.ExamPlanner
import com.snapword.app.domain.study.ExamPreset
import com.snapword.app.domain.study.PackExamEngine
import com.snapword.app.platform.nowMillis
import com.snapword.app.ui.components.AndroidQrScanner
import com.snapword.app.ui.components.VbButton
import com.snapword.app.ui.components.VbChoicePill
import com.snapword.app.ui.components.VbIcons
import com.snapword.app.ui.components.VbSearchField
import com.snapword.app.ui.components.VbStatus
import com.snapword.app.ui.components.VbTextButton
import com.snapword.app.ui.theme.SnapTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PackDetailView(
    summary: PackSummary,
    packRepository: PackRepository,
    wordRepository: WordRepository,
    offlineDictionary: OfflineDictionary,
    cachedExamDates: List<CatalogExamDate>,
    teacherMode: Boolean,
    roundSize: Int,
    onRoundSizeChange: (Int) -> Unit,
    onBack: () -> Unit,
    onStartStudy: (practiceMode: Boolean, roundOverride: Int?) -> Unit,
    onAddWords: () -> Unit,
    onShare: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val c = SnapTheme.colors
    val s = SnapTheme.strings
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val words by remember(summary.pack.id) { packRepository.observePackWords(summary.pack.id) }
        .collectAsStateWithLifecycle(emptyList())
    val isClassPack = summary.pack.classId.isNotBlank()
    val classResults by remember(summary.pack.classId) {
        if (isClassPack) packRepository.observeClassResults(summary.pack.classId)
        else flowOf(emptyList())
    }.collectAsStateWithLifecycle(emptyList())

    var query by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var menuOpen by remember { mutableStateOf(false) }
    var renameOpen by remember { mutableStateOf(false) }
    var renameInput by remember { mutableStateOf(summary.pack.name) }
    var resetConfirm by remember { mutableStateOf(false) }
    var deleteConfirm by remember { mutableStateOf(false) }
    var examDialogOpen by remember { mutableStateOf(false) }
    var selectedPreset by remember { mutableStateOf(ExamPreset.YDS) }
    val todayDay = ExamPlanner.epochDayOf(nowMillis())
    var dateInput by remember { mutableStateOf("") }
    var avgSecPerAnswer by remember { mutableStateOf<Double?>(null) }

    var packQrDialogOpen by remember { mutableStateOf(false) }
    var packQrIndex by remember { mutableStateOf(0) }
    var studentResultDialogOpen by remember { mutableStateOf(false) }
    var studentNumberInput by remember { mutableStateOf("") }
    var collectResultsDialogOpen by remember { mutableStateOf(false) }
    var resultPasteInput by remember { mutableStateOf("") }
    var lastCollectedLabel by remember { mutableStateOf<String?>(null) }
    var packExamOpen by remember(summary.pack.id) { mutableStateOf(false) }

    val saveResultText: suspend (String) -> Boolean = { raw ->
        val saved = packRepository.saveScannedStudentResult(summary.pack.id, raw)
        if (saved != null) {
            val totalNow = packRepository.getClassResultsOnce(summary.pack.classId).size
            val msg = "No ${saved.number} kaydedildi (Toplam $totalNow)"
            lastCollectedLabel = msg
            onShowMessage(msg)
            true
        } else {
            onShowMessage(s.packsQrInvalidResult)
            false
        }
    }

    val resultImageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val decoded = withContext(Dispatchers.IO) { AndroidQrScanner.decodeQrFromUri(context, uri) }
            if (decoded != null) saveResultText(decoded)
            else onShowMessage(s.packsQrNotFound)
        }
    }

    LaunchedEffect(examDialogOpen, summary.pack.id) {
        if (examDialogOpen) {
            avgSecPerAnswer = packRepository.estimateUserSecondsPerAnswer(summary.pack.id)
        }
    }

    val filtered = remember(words, query) {
        val q = SearchFold.fold(query.trim())
        if (q.isEmpty()) words
        else words.filter { SearchFold.fold(it.word).contains(q) || SearchFold.fold(it.meaning).contains(q) }
    }
    val hasDueOrNew = summary.dueCount > 0 || summary.unseenCount > 0
    val plan = summary.examPlan

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(VbIcons.ArrowBack, contentDescription = s.actionBack, tint = c.text)
            }
            Text(
                summary.pack.name,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(VbIcons.MoreHoriz, contentDescription = s.actionMenu, tint = c.text)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(text = { Text(if (plan == null) s.examSetDate else s.examChangeDate) }, onClick = {
                        menuOpen = false
                        dateInput = if (summary.pack.examDay > todayDay) {
                            ExamPlanner.formatIsoDate(summary.pack.examDay)
                        } else {
                            ExamPlanner.formatIsoDate(todayDay + 90L)
                        }
                        examDialogOpen = true
                    })
                    // Her paket (<=400 kelime) öğretmen modu gerekmeden doğrudan QR ile paylaşılabilir
                    if (words.isNotEmpty() && words.size <= ClassQr.MAX_WORDS) {
                        DropdownMenuItem(text = { Text(s.packsQrShare) }, onClick = {
                            menuOpen = false; packQrIndex = 0; packQrDialogOpen = true
                        })
                    }
                    if (!isClassPack && teacherMode) {
                        DropdownMenuItem(text = { Text(s.classMakeClassPack) }, onClick = {
                            menuOpen = false
                            if (words.size > ClassQr.MAX_WORDS || words.isEmpty()) {
                                onShowMessage(if (words.isEmpty()) s.packsDetailEmpty else s.classTooManyWords)
                            } else {
                                scope.launch {
                                    runCatching { packRepository.enableClassModeOnPack(summary.pack.id) }
                                        .onSuccess { packQrIndex = 0; packQrDialogOpen = true }
                                        .onFailure { onShowMessage(it.message ?: s.packsClassCreateErr) }
                                }
                            }
                        })
                    }
                    if (isClassPack && teacherMode) {
                        DropdownMenuItem(text = { Text(s.classCollectResults) }, onClick = {
                            menuOpen = false; resultPasteInput = ""; lastCollectedLabel = null; collectResultsDialogOpen = true
                        })
                    }
                    DropdownMenuItem(text = { Text(s.packsRename) }, onClick = {
                        menuOpen = false; renameInput = summary.pack.name; renameOpen = true
                    })
                    if (!isClassPack) {
                        DropdownMenuItem(text = { Text(s.packsAddWords) }, onClick = {
                            menuOpen = false; onAddWords()
                        })
                    }
                    DropdownMenuItem(text = { Text(s.packsShare) }, onClick = {
                        menuOpen = false; onShare()
                    })
                    DropdownMenuItem(text = { Text(s.packsReset) }, onClick = {
                        menuOpen = false; resetConfirm = true
                    })
                    DropdownMenuItem(
                        text = { Text(if (isClassPack && teacherMode) s.classDelete else s.actionDelete, color = c.bad) },
                        onClick = { menuOpen = false; deleteConfirm = true }
                    )
                }
            }
        }

        if (isClassPack) {
            val classPack = remember(summary.pack, words) { ClassroomHelper.toClassPack(summary.pack, words) }
            val decodedResults = remember(classResults, classPack) {
                classResults.mapNotNull { ClassQr.decodeResult(it.payload, classPack) }
            }
            val report = remember(classPack, decodedResults) { ClassQr.report(classPack, decodedResults) }
            val stale = remember(summary.pack, classResults) {
                ClassroomHelper.isClassStale(summary.pack, classResults, nowMillis())
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(c.raised)
                    .border(1.dp, c.line, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(s.classOrderLocked, style = MaterialTheme.typography.labelMedium, color = c.accentText)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VbButton(s.classShowMyResult, primary = false, onClick = { studentResultDialogOpen = true })
                    if (teacherMode) {
                        VbButton(s.packsQrShare, primary = false, onClick = {
                            packQrIndex = 0; packQrDialogOpen = true
                        })
                        VbButton(s.classCollectResults, primary = true, onClick = {
                            resultPasteInput = ""; lastCollectedLabel = null; collectResultsDialogOpen = true
                        })
                    }
                }
                if (teacherMode) {
                    Text(
                        s.packsClassReportLine.replace("{title}", s.classReportTitle).replace("{students}", report.students.toString()).replace("{avg}", report.averagePercent.toString()),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = c.text
                    )
                    Text(s.classResultDisclaimer, style = MaterialTheme.typography.bodySmall, color = c.dim)
                    if (report.hardest.isNotEmpty()) {
                        Text(
                            "${s.classHardestWords}: " + report.hardest.joinToString(", ") { "${it.first} (${it.second})" },
                            style = MaterialTheme.typography.bodySmall,
                            color = c.text
                        )
                        VbTextButton(s.classMakePackFromHardest, accent = true, onClick = {
                            val hardWords = ClassroomHelper.hardestPackWords(words, report)
                            if (hardWords.isNotEmpty()) {
                                scope.launch {
                                    val items = hardWords.map {
                                        PackPreviewItem(
                                            word = it.word,
                                            wordKey = it.wordKey,
                                            meaning = it.meaning,
                                            phonetic = it.phonetic,
                                            partOfSpeech = it.partOfSpeech,
                                            exampleSource = it.exampleSource,
                                            exampleTarget = it.exampleTarget
                                        )
                                    }
                                    packRepository.createPackWithPreview("${summary.pack.name} — Zor kelimeler", items)
                                    onShowMessage(s.packsHardPackCreated.replace("{count}", items.size.toString()))
                                }
                            }
                        })
                    }
                    if (stale) {
                        Text(s.classStaleNotice, style = MaterialTheme.typography.bodySmall, color = c.bad)
                    }
                    VbTextButton(s.classDelete, destructive = true, onClick = { deleteConfirm = true })
                }
            }
        }

        if (plan != null) {
            val daysText = s.examDaysLeft.replace("{days}", plan.daysLeft.toString())
            val todayText = s.examTodaySummary
                .replace("{new}", summary.newTodayCount.toString())
                .replace("{due}", summary.dueReviewsCount.toString())
            val phaseSuffix = if (plan.reviewOnly) " · ${s.examReviewPhase}" else ""
            val examTotalSpan = (summary.pack.examDay - summary.pack.examStartDay).coerceAtLeast(1L)
            val examProgress = (1f - plan.daysLeft.toFloat() / examTotalSpan.toFloat()).coerceIn(0f, 1f)
            val masteryProgress = if (summary.totalCount > 0) summary.learnedCount.toFloat() / summary.totalCount else 0f
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(c.raised)
                    .border(1.dp, c.line, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${ExamPlanner.formatDisplayDate(summary.pack.examDay)} · $daysText · $todayText$phaseSuffix",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = c.accentText,
                        modifier = Modifier.weight(1f)
                    )
                    VbTextButton(s.examChangeDate, accent = true, onClick = {
                        dateInput = ExamPlanner.formatIsoDate(summary.pack.examDay)
                        examDialogOpen = true
                    })
                }
                LinearProgressIndicator(
                    progress = { examProgress },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                    color = c.accent,
                    trackColor = c.line
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        s.packsDetailSummary.replace("{studied}", summary.studiedCount.toString()).replace("{total}", summary.totalCount.toString()).replace("{learned}", summary.learnedCount.toString()) + " (%${(masteryProgress * 100).toInt()})",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.dim,
                        modifier = Modifier.weight(1f)
                    )
                    VbTextButton(s.examClearDate, onClick = {
                        scope.launch { packRepository.setPackExamDate(summary.pack.id, 0L) }
                    })
                }
                if (plan.wordsLeftOut > 0) {
                    Text(
                        s.examWordsLeftOut.replace("{count}", plan.wordsLeftOut.toString()),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.bad
                    )
                }
                if (summary.dueReviewsCount + summary.newTodayCount > ExamPlanner.SPLIT_LOAD_THRESHOLD) {
                    Text(s.examSplitNotice, style = MaterialTheme.typography.bodySmall, color = c.dim)
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    s.packsDetailSummary.replace("{studied}", summary.studiedCount.toString()).replace("{total}", summary.totalCount.toString()).replace("{learned}", summary.learnedCount.toString()),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.dim
                )
                Spacer(Modifier.weight(1f))
                VbTextButton(s.examSetDate, accent = true, onClick = {
                    dateInput = ExamPlanner.formatIsoDate(todayDay + 90L)
                    examDialogOpen = true
                })
            }
        }

        // Günlük kelime sayısı seçici + Günlük vs Tüm paketi baştan sona çalışma düğmeleri
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
        ) {
            listOf(10 to "10", 20 to "20", 30 to "30", 0 to s.packsAllRound).forEach { (value, label) ->
                VbChoicePill(text = label, selected = roundSize == value, onClick = { onRoundSizeChange(value) })
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
        ) {
            if (hasDueOrNew) {
                VbButton(s.packsStudyDaily, primary = true, onClick = { onStartStudy(false, null) })
            }
            if (words.isNotEmpty()) {
                VbButton(
                    text = s.packsStudyAll,
                    primary = !hasDueOrNew,
                    onClick = { onStartStudy(true, DailySessionController.WHOLE_PACK) }
                )
            }
            if (words.size >= PackExamEngine.MIN_WORDS) {
                VbButton(s.packExamStart, primary = false, onClick = { packExamOpen = true })
            }
            if (words.isNotEmpty() && words.size <= ClassQr.MAX_WORDS) {
                VbTextButton(s.packsQrShare, accent = true, onClick = {
                    packQrIndex = 0
                    packQrDialogOpen = true
                })
            }
        }

        if (packExamOpen) {
            PackExamDialog(
                packName = summary.pack.name,
                words = words,
                wordRepository = wordRepository,
                offlineDictionary = offlineDictionary,
                onShowMessage = onShowMessage,
                onDismiss = { packExamOpen = false }
            )
        }

        if (selectedIds.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(c.raised)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.packsSelectedCount.replace("{count}", selectedIds.size.toString()), color = c.text, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.weight(1f))
                VbButton(s.actionAddToNotebook, primary = true, onClick = {
                    val picked = words.filter { it.id in selectedIds }
                    selectedIds = emptySet()
                    scope.launch {
                        val added = packRepository.copyWordsToNotebook(picked, wordRepository)
                        onShowMessage("$added kelime deftere eklendi.")
                    }
                })
                VbTextButton(s.actionClear, onClick = { selectedIds = emptySet() })
            }
        }

        VbSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = s.packsSearchPlaceholder,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        )

        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            items(filtered, key = { it.id }) { pw ->
                val checked = pw.id in selectedIds
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedIds = if (checked) selectedIds - pw.id else selectedIds + pw.id
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                selectedIds = if (checked) selectedIds - pw.id else selectedIds + pw.id
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pw.word, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = c.text)
                            Text(
                                pw.meaning.ifBlank { s.packsMissingMeaning },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (pw.meaning.isNotBlank()) c.dim else c.bad,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        VbStatus(pw.status())
                    }
                    HorizontalDivider(color = c.line.copy(alpha = 0.6f))
                }
            }
        }
    }

    PackDetailDialogs(
        summary = summary,
        words = words,
        classResults = classResults,
        packRepository = packRepository,
        cachedExamDates = cachedExamDates,
        todayDay = todayDay,
        avgSecPerAnswer = avgSecPerAnswer,
        context = context,
        scope = scope,
        renameOpen = renameOpen,
        renameInput = renameInput,
        onRenameInput = { renameInput = it },
        onDismissRename = { renameOpen = false },
        resetConfirm = resetConfirm,
        onDismissReset = { resetConfirm = false },
        deleteConfirm = deleteConfirm,
        onDismissDelete = { deleteConfirm = false },
        onDeleted = onBack,
        examDialogOpen = examDialogOpen,
        selectedPreset = selectedPreset,
        onPresetChange = { selectedPreset = it },
        dateInput = dateInput,
        onDateInput = { dateInput = it },
        onDismissExam = { examDialogOpen = false },
        packQrDialogOpen = packQrDialogOpen,
        packQrIndex = packQrIndex,
        onPackQrIndex = { packQrIndex = it },
        onDismissPackQr = { packQrDialogOpen = false },
        studentResultDialogOpen = studentResultDialogOpen,
        studentNumberInput = studentNumberInput,
        onStudentNumberInput = { studentNumberInput = it },
        onDismissStudentResult = { studentResultDialogOpen = false },
        collectResultsDialogOpen = collectResultsDialogOpen,
        resultPasteInput = resultPasteInput,
        onResultPasteInput = { resultPasteInput = it },
        lastCollectedLabel = lastCollectedLabel,
        onSaveResultText = saveResultText,
        onPickResultImage = { resultImageLauncher.launch("image/*") },
        onDismissCollectResults = { collectResultsDialogOpen = false },
        onShowMessage = onShowMessage
    )
}
