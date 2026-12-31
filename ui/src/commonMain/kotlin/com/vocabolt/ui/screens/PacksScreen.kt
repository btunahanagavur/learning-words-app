package com.vocabolt.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.vocabolt.ui.components.VbIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.snapword.app.data.remote.PackCatalogClient
import com.snapword.app.data.remote.PackCatalogIndex
import com.snapword.app.domain.PackImportPreview
import com.snapword.app.domain.PackSummary
import com.snapword.app.domain.PackTextParser
import com.snapword.app.domain.PackWord
import com.snapword.app.domain.SearchFold
import com.snapword.app.domain.WordListSplitter
import com.snapword.app.domain.classroom.ClassQr
import com.snapword.app.domain.classroom.ClassroomHelper
import com.snapword.app.domain.classroom.QrEncoder
import com.snapword.app.domain.study.ExamPlanner
import com.snapword.app.platform.nowMillis
import com.snapword.app.ui.screens.DailySessionController
import com.vocabolt.ui.VocaIosHost
import com.vocabolt.ui.components.VbBanner
import com.vocabolt.ui.components.VbChoicePill
import com.vocabolt.ui.components.VbPrimaryButton
import com.vocabolt.ui.components.VbSearchField
import com.vocabolt.ui.components.VbSecondaryButton
import com.vocabolt.ui.components.VbSectionCard
import com.vocabolt.ui.components.VbStatus
import com.vocabolt.ui.components.VbTextButton
import com.vocabolt.ui.theme.VocaTheme
import kotlinx.coroutines.launch

@Composable
fun PacksScreen(
    host: VocaIosHost,
    isWide: Boolean,
    modifier: Modifier = Modifier
) {
    val summaries by host.packSummaries.collectAsState()
    val pendingFile by host.pendingPackFile.collectAsState()

    var selectedPackId by remember { mutableStateOf<Long?>(null) }
    var importOpen by remember { mutableStateOf(false) }
    var importTargetPackId by remember { mutableStateOf<Long?>(null) }
    var importInitialName by remember { mutableStateOf("") }
    var importInitialText by remember { mutableStateOf("") }
    var catalogOpen by remember { mutableStateOf(false) }
    var qrPasteOpen by remember { mutableStateOf(false) }

    LaunchedEffect(pendingFile) {
        val pf = pendingFile ?: return@LaunchedEffect
        importTargetPackId = null
        importInitialName = pf.name
        importInitialText = pf.words.joinToString("\n") { line ->
            val parts = listOf(line.word, line.meaning, line.example, line.exampleMeaning)
            when {
                line.exampleMeaning.isNotBlank() -> parts.joinToString("\t")
                line.example.isNotBlank() -> parts.take(3).joinToString("\t")
                line.meaning.isNotBlank() -> "${line.word} = ${line.meaning}"
                else -> line.word
            }
        }
        importOpen = true
        host.consumePendingPackFile()
    }

    LaunchedEffect(summaries) {
        if (selectedPackId != null && summaries.none { it.pack.id == selectedPackId }) {
            selectedPackId = null
        }
    }

    val selectedSummary = summaries.firstOrNull { it.pack.id == selectedPackId }

    if (isWide) {
        Row(modifier = modifier.fillMaxSize()) {
            PackListPane(
                summaries = summaries,
                selectedPackId = selectedPackId,
                onSelectPack = { selectedPackId = it },
                onAddPack = {
                    importTargetPackId = null
                    importInitialName = ""
                    importInitialText = ""
                    importOpen = true
                },
                onOpenFile = { host.pickImportFile() },
                onOpenCatalog = { catalogOpen = true },
                onOpenQrPaste = { qrPasteOpen = true },
                onScanQrCamera = { host.scanQrWithCamera(targetPackId = null) },
                modifier = Modifier.weight(0.42f)
            )
            Box(modifier = Modifier.width(1.dp).fillMaxSize().background(VocaTheme.colors.line))
            if (selectedSummary != null) {
                PackDetailPane(
                    summary = selectedSummary,
                    host = host,
                    showBack = false,
                    onBack = { selectedPackId = null },
                    onAddWords = {
                        importTargetPackId = selectedSummary.pack.id
                        importInitialName = selectedSummary.pack.name
                        importInitialText = ""
                        importOpen = true
                    },
                    modifier = Modifier.weight(0.58f)
                )
            } else {
                Box(modifier = Modifier.weight(0.58f).fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(VocaTheme.strings.packsEmpty, style = MaterialTheme.typography.bodyMedium, color = VocaTheme.colors.dim)
                }
            }
        }
    } else {
        if (selectedSummary != null) {
            PackDetailPane(
                summary = selectedSummary,
                host = host,
                showBack = true,
                onBack = { selectedPackId = null },
                onAddWords = {
                    importTargetPackId = selectedSummary.pack.id
                    importInitialName = selectedSummary.pack.name
                    importInitialText = ""
                    importOpen = true
                },
                modifier = modifier.fillMaxSize()
            )
        } else {
            PackListPane(
                summaries = summaries,
                selectedPackId = null,
                onSelectPack = { selectedPackId = it },
                onAddPack = {
                    importTargetPackId = null
                    importInitialName = ""
                    importInitialText = ""
                    importOpen = true
                },
                onOpenFile = { host.pickImportFile() },
                onOpenCatalog = { catalogOpen = true },
                onOpenQrPaste = { qrPasteOpen = true },
                onScanQrCamera = { host.scanQrWithCamera(targetPackId = null) },
                modifier = modifier.fillMaxSize()
            )
        }
    }

    if (importOpen) {
        PackImportDialog(
            host = host,
            targetPackId = importTargetPackId,
            initialName = importInitialName,
            initialText = importInitialText,
            onDismiss = { importOpen = false }
        )
    }

    if (catalogOpen) {
        ReadyPacksCatalogDialog(
            host = host,
            onDismiss = { catalogOpen = false }
        )
    }

    if (qrPasteOpen) {
        QrPasteDialog(
            host = host,
            title = VocaTheme.strings.classAddByQr,
            targetPackId = null,
            onDismiss = { qrPasteOpen = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PackListPane(
    summaries: List<PackSummary>,
    selectedPackId: Long?,
    onSelectPack: (Long) -> Unit,
    onAddPack: () -> Unit,
    onOpenFile: () -> Unit,
    onOpenCatalog: () -> Unit,
    onOpenQrPaste: () -> Unit,
    onScanQrCamera: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VbPrimaryButton(text = s.packsAdd, onClick = onAddPack, modifier = Modifier.weight(1f))
            VbSecondaryButton(text = s.actionOpenFile, onClick = onOpenFile)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VbSecondaryButton(text = s.packsReadyDownload, onClick = onOpenCatalog)
            VbSecondaryButton(text = s.classAddByQr, onClick = onOpenQrPaste)
            VbSecondaryButton(text = s.classScanCamera, onClick = onScanQrCamera)
        }

        if (summaries.isEmpty()) {
            VbSectionCard {
                Text(s.packsEmpty, style = MaterialTheme.typography.bodyMedium, color = c.dim)
                VbPrimaryButton(text = s.packsAdd, onClick = onAddPack, modifier = Modifier.fillMaxWidth())
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(summaries, key = { it.pack.id }) { summary ->
                    val selected = summary.pack.id == selectedPackId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectPack(summary.pack.id) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) c.accent.copy(alpha = 0.12f) else c.panel,
                        border = BorderStroke(1.dp, if (selected) c.accent else c.line)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = summary.pack.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = c.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${summary.totalCount} kelime, ${summary.studiedCount} çalışıldı, ${summary.learnedCount} öğrenildi",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.dim
                            )
                            val prog = if (summary.totalCount > 0) summary.learnedCount.toFloat() / summary.totalCount.toFloat() else 0f
                            LinearProgressIndicator(
                                progress = { prog.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(999.dp)),
                                color = c.accent,
                                trackColor = c.line
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PackDetailPane(
    summary: PackSummary,
    host: VocaIosHost,
    showBack: Boolean,
    onBack: () -> Unit,
    onAddWords: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val settings by host.settings.collectAsState()
    val words by remember(summary.pack.id) { host.observePackWords(summary.pack.id) }.collectAsState(initial = emptyList())

    var search by remember { mutableStateOf("") }
    var menuOpen by remember { mutableStateOf(false) }
    var renameOpen by remember { mutableStateOf(false) }
    var deleteConfirm by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val now = nowMillis()

    val filtered = remember(words, search) {
        val q = SearchFold.fold(search.trim())
        if (q.isEmpty()) words else words.filter {
            SearchFold.buildSearchNorm(it.word, it.meaning, "", "", "").contains(q)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (showBack) {
                IconButton(onClick = onBack) {
                    Icon(VbIcons.ArrowBack, contentDescription = s.actionBack, tint = c.text)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.pack.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${summary.totalCount} · ${summary.dueCount} tekrar · ${summary.unseenCount} yeni",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.dim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(VbIcons.MoreVert, contentDescription = null, tint = c.text)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, containerColor = c.panel) {
                    DropdownMenuItem(text = { Text(s.packsRename, color = c.text) }, onClick = { menuOpen = false; renameOpen = true })
                    DropdownMenuItem(text = { Text(s.packsAddWords, color = c.text) }, onClick = { menuOpen = false; onAddWords() })
                    DropdownMenuItem(text = { Text(s.packsShare, color = c.text) }, onClick = { menuOpen = false; host.sharePack(summary.pack.id) })
                    DropdownMenuItem(text = { Text(s.packsReset, color = c.text) }, onClick = { menuOpen = false; host.resetPackProgress(summary.pack.id) })
                    DropdownMenuItem(text = { Text(s.actionDelete, color = c.bad) }, onClick = { menuOpen = false; deleteConfirm = true })
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(10 to "10", 20 to "20", 30 to "30", 0 to s.packsAllRound).forEach { (size, label) ->
                VbChoicePill(
                    text = label,
                    selected = settings.packRoundSize == size,
                    onClick = { host.setPackRoundSize(size) }
                )
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val hasWork = summary.dueCount + summary.unseenCount > 0
            VbPrimaryButton(
                text = if (hasWork) s.packsStudyDaily else s.actionPracticeAnyway,
                enabled = summary.totalCount > 0,
                onClick = {
                    host.startPackSession(
                        packId = summary.pack.id,
                        packName = summary.pack.name,
                        roundSize = settings.packRoundSize,
                        practiceMode = !hasWork
                    )
                }
            )
            if (summary.totalCount > 0) {
                VbSecondaryButton(
                    text = s.packsStudyAll,
                    onClick = {
                        host.startPackSession(
                            packId = summary.pack.id,
                            packName = summary.pack.name,
                            roundSize = DailySessionController.WHOLE_PACK,
                            practiceMode = true
                        )
                    }
                )
            }
        }
        if (words.size >= com.snapword.app.domain.study.PackExamEngine.MIN_WORDS) {
            var packExamOpen by remember(summary.pack.id) { mutableStateOf(false) }
            VbSecondaryButton(
                text = s.packExamStart,
                onClick = { packExamOpen = true },
                modifier = Modifier.fillMaxWidth()
            )
            if (packExamOpen) {
                PackExamSheetDialog(
                    host = host,
                    packName = summary.pack.name,
                    words = words,
                    onDismiss = { packExamOpen = false }
                )
            }
        }

        val todayEpoch = ExamPlanner.epochDayOf(now)
        val examPlan = if (summary.pack.examDay > 0L) {
            ExamPlanner.plan(
                unseen = summary.unseenCount,
                today = todayEpoch,
                examDay = summary.pack.examDay,
                startDay = summary.pack.examStartDay.takeIf { it > 0L } ?: todayEpoch,
                chosenPerDay = summary.pack.dailyNew
            )
        } else null
        val examLoad = remember(examPlan, summary.unseenCount, summary.dueCount) {
            examPlan?.let { ExamPlanner.estimateLoad(summary.unseenCount, summary.dueCount, it) }
        }
        var customDateOpen by remember { mutableStateOf(false) }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = c.raised,
            border = BorderStroke(1.dp, c.line)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (examPlan != null) {
                        val base = s.examDaysLeft.replace("{days}", examPlan.daysLeft.toString()) + " · " +
                            s.examTodaySummary
                                .replace("{new}", examPlan.newPerDay.toString())
                                .replace("{due}", summary.dueCount.toString())
                        if (examPlan.reviewOnly) "$base · ${s.examReviewPhase}" else base
                    } else {
                        s.examSetDate
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (examPlan != null) c.accentText else c.dim
                )
                if (examPlan != null) {
                    val prog = if (summary.totalCount > 0) (summary.studiedCount.toFloat() / summary.totalCount.toFloat()).coerceIn(0f, 1f) else 0f
                    LinearProgressIndicator(
                        progress = { prog },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(999.dp)),
                        color = c.accent,
                        trackColor = c.line
                    )
                }
                if (examLoad != null) {
                    Text(
                        text = s.examLoadPreview
                            .replace("{new}", examLoad.newPerDay.toString())
                            .replace("{answers}", examLoad.estimatedAnswers.toString())
                            .replace("{min}", examLoad.minMinutes.toString())
                            .replace("{max}", examLoad.maxMinutes.toString()),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.dim
                    )
                    if (examLoad.wordsLeftOut > 0) {
                        Text(
                            text = s.examWordsLeftOut.replace("{count}", examLoad.wordsLeftOut.toString()),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.bad
                        )
                    }
                    Text(
                        text = s.examOsymCheck,
                        style = MaterialTheme.typography.labelSmall,
                        color = c.dim
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(30L to "+30g", 60L to "+60g", 90L to "+90g").forEach { (offset, lbl) ->
                        VbChoicePill(
                            text = lbl,
                            selected = summary.pack.examDay == todayEpoch + offset,
                            onClick = { host.setPackExamDate(summary.pack.id, todayEpoch + offset) }
                        )
                    }
                    VbChoicePill(
                        text = if (summary.pack.examDay > 0L) s.examChangeDate else s.examDateLabel.substringBefore(" "),
                        selected = false,
                        onClick = { customDateOpen = true }
                    )
                    if (summary.pack.examDay > 0L) {
                        VbChoicePill(
                            text = s.examClearDate,
                            selected = false,
                            onClick = { host.setPackExamDate(summary.pack.id, 0L) }
                        )
                    }
                }
            }
        }

        if (customDateOpen) {
            var dateInput by remember {
                mutableStateOf(
                    if (summary.pack.examDay > 0L) ExamPlanner.formatIsoDate(summary.pack.examDay) else ""
                )
            }
            var dailyChoice by remember(summary.pack.id) { mutableStateOf(summary.pack.dailyNew) }
            var dateError by remember { mutableStateOf<String?>(null) }
            AlertDialog(
                onDismissRequest = { customDateOpen = false },
                containerColor = c.panel,
                title = { Text(s.examSetDate, color = c.text) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dateInput,
                            onValueChange = {
                                dateInput = it
                                dateError = null
                            },
                            label = { Text(s.examDateLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = c.accent,
                                unfocusedBorderColor = c.line,
                                focusedTextColor = c.text,
                                unfocusedTextColor = c.text
                            )
                        )
                        dateError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = c.bad) }
                        Text(s.packDailyTitle, style = MaterialTheme.typography.labelLarge, color = c.text)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(0, 5, 10, 15, 20, 30, 40).forEach { n ->
                                VbChoicePill(
                                    text = if (n == 0) s.packDailyAuto else n.toString(),
                                    selected = dailyChoice == n,
                                    onClick = { dailyChoice = n }
                                )
                            }
                        }
                        Text(s.examOsymCheck, style = MaterialTheme.typography.bodySmall, color = c.dim)
                    }
                },
                dismissButton = { VbTextButton(text = s.actionCancel, onClick = { customDateOpen = false }) },
                confirmButton = {
                    VbPrimaryButton(
                        text = s.actionSave,
                        onClick = {
                            val parsed = ExamPlanner.parseIsoDateEpochDay(dateInput)
                            if (parsed == null || parsed <= todayEpoch) {
                                dateError = s.examInvalidDate
                            } else {
                                host.setPackExamDate(summary.pack.id, parsed)
                                host.setPackDailyNew(summary.pack.id, dailyChoice)
                                customDateOpen = false
                            }
                        }
                    )
                }
            )
        }

        val qrScope = rememberCoroutineScope()
        var qrPayloads by remember { mutableStateOf<List<String>?>(null) }
        var qrDialogTitle by remember { mutableStateOf("") }
        var collectResultOpen by remember { mutableStateOf(false) }
        var studentNumOpen by remember { mutableStateOf(false) }
        var deleteClassConfirm by remember { mutableStateOf(false) }
        val classId = summary.pack.classId
        val classResults by remember(classId) {
            if (classId.isNotBlank()) host.observeClassResults(classId) else kotlinx.coroutines.flow.flowOf(emptyList())
        }.collectAsState(initial = emptyList())

        if (settings.teacherMode && classId.isNotBlank() && ClassroomHelper.isClassStale(summary.pack, classResults, now)) {
            VbBanner(text = s.classStaleNotice, dotColor = c.accent)
        }

        val canShareQr = words.size in 1..ClassQr.MAX_WORDS
        if (canShareQr || settings.teacherMode || classId.isNotBlank()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (canShareQr) {
                    VbSecondaryButton(
                        text = s.packsQrShare,
                        onClick = {
                            val orderedPairs = words
                                .sortedWith(compareBy<PackWord> { it.position }.thenBy { it.id })
                                .map { it.word to it.meaning }
                            qrDialogTitle = summary.pack.name
                            qrPayloads = ClassQr.encodePack(summary.pack.name, orderedPairs)
                        }
                    )
                }
                if (settings.teacherMode) {
                    VbSecondaryButton(
                        text = s.classShowPackQr,
                        onClick = {
                            qrScope.launch {
                                host.buildPackQrPayloads(summary.pack.id).fold(
                                    onSuccess = { list ->
                                        qrDialogTitle = summary.pack.name
                                        qrPayloads = list
                                    },
                                    onFailure = { host.showToast(it.message ?: "QR oluşturulamadı.") }
                                )
                            }
                        }
                    )
                }
                if (settings.teacherMode && classId.isNotBlank()) {
                    VbSecondaryButton(
                        text = s.classCollectResults,
                        onClick = { collectResultOpen = true }
                    )
                    VbTextButton(
                        text = s.classDelete,
                        destructive = true,
                        onClick = { deleteClassConfirm = true }
                    )
                }
                if (classId.isNotBlank()) {
                    VbSecondaryButton(
                        text = s.classShowMyResult,
                        onClick = { studentNumOpen = true }
                    )
                }
            }
        }

        if (settings.teacherMode && classId.isNotBlank() && classResults.isNotEmpty()) {
            val classPack = remember(summary.pack, words) { ClassroomHelper.toClassPack(summary.pack, words) }
            val report = remember(classPack, classResults) {
                val decoded = classResults.mapNotNull { rec -> ClassQr.decodeResult(rec.payload, classPack) }
                ClassQr.report(classPack, decoded)
            }
            if (report.students > 0) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = c.panel,
                    border = BorderStroke(1.dp, c.line)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${s.classReportTitle}: ${report.students} öğrenci · %${report.averagePercent}",
                            style = MaterialTheme.typography.labelLarge,
                            color = c.accentText
                        )
                        if (report.hardest.isNotEmpty()) {
                            Text(
                                text = "${s.classHardestWords}: ${report.hardest.take(5).joinToString(", ") { "${it.first} (${it.second})" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.dim
                            )
                            val hardestWords = remember(words, report) { ClassroomHelper.hardestPackWords(words, report) }
                            if (hardestWords.isNotEmpty()) {
                                VbSecondaryButton(
                                    text = s.classMakePackFromHardest,
                                    onClick = { host.createPackFromHardest(summary.pack.name, hardestWords) }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (deleteClassConfirm) {
            AlertDialog(
                onDismissRequest = { deleteClassConfirm = false },
                containerColor = c.panel,
                title = { Text(s.classDelete, color = c.text) },
                text = { Text("\"${summary.pack.name}\" sınıfı ve tüm sonuç kayıtları silinsin mi?", color = c.dim) },
                dismissButton = { VbTextButton(text = s.actionCancel, onClick = { deleteClassConfirm = false }) },
                confirmButton = {
                    VbTextButton(
                        text = s.actionDelete,
                        destructive = true,
                        onClick = {
                            deleteClassConfirm = false
                            host.deleteClassPack(summary.pack.id)
                            onBack()
                        }
                    )
                }
            )
        }

        qrPayloads?.let { list ->
            QrDisplayDialog(
                title = qrDialogTitle,
                payloads = list,
                onCopy = { host.copyToClipboard(it) },
                onDismiss = { qrPayloads = null }
            )
        }

        if (collectResultOpen) {
            QrPasteDialog(
                host = host,
                title = s.classCollectResults,
                targetPackId = summary.pack.id,
                onDismiss = { collectResultOpen = false }
            )
        }

        if (studentNumOpen) {
            StudentNumberDialog(
                onSubmit = { num ->
                    studentNumOpen = false
                    qrScope.launch {
                        val payload = host.buildStudentResultQrPayload(summary.pack.id, num)
                        if (payload != null) {
                            qrDialogTitle = "${summary.pack.name} · No $num"
                            qrPayloads = listOf(payload)
                        } else {
                            host.showToast("Sonuç QR oluşturulamadı.")
                        }
                    }
                },
                onDismiss = { studentNumOpen = false }
            )
        }

        VbSearchField(
            value = search,
            onValueChange = { search = it },
            placeholder = s.packsSearchPlaceholder
        )

        if (selectedIds.isNotEmpty()) {
            VbBanner(
                text = s.selectedCount.format(selectedIds.size),
                dotColor = c.accent,
                action = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        VbTextButton(
                            text = s.actionAddToNotebook,
                            accent = true,
                            onClick = {
                                val chosen = words.filter { it.id in selectedIds }
                                host.copyPackToNotebook(chosen)
                                selectedIds = emptySet()
                            }
                        )
                        VbTextButton(text = s.actionClear, onClick = { selectedIds = emptySet() })
                    }
                }
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.id }) { pw ->
                val checked = pw.id in selectedIds
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedIds = if (checked) selectedIds - pw.id else selectedIds + pw.id
                        },
                    shape = RoundedCornerShape(10.dp),
                    color = if (checked) c.accent.copy(alpha = 0.12f) else c.panel,
                    border = BorderStroke(1.dp, if (checked) c.accent else c.line)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            if (checked) VbIcons.CheckBox else VbIcons.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = if (checked) c.accentText else c.dim,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(pw.word, style = MaterialTheme.typography.titleSmall, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                VbStatus(status = pw.status(now))
                            }
                            Text(
                                text = pw.meaning.ifBlank { s.packsMissingMeaning },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (pw.meaning.isBlank()) c.bad else c.dim,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { host.speak(pw.word) }, modifier = Modifier.size(32.dp)) {
                            Icon(VbIcons.VolumeUp, contentDescription = null, tint = c.dim, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (renameOpen) {
        var name by remember { mutableStateOf(summary.pack.name) }
        AlertDialog(
            onDismissRequest = { renameOpen = false },
            containerColor = c.panel,
            title = { Text(s.packsRename, color = c.text) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = c.accent,
                        unfocusedBorderColor = c.line,
                        focusedTextColor = c.text,
                        unfocusedTextColor = c.text
                    )
                )
            },
            confirmButton = {
                VbPrimaryButton(
                    text = s.actionSave,
                    enabled = name.isNotBlank(),
                    onClick = {
                        host.renamePack(summary.pack.id, name.trim())
                        renameOpen = false
                    }
                )
            },
            dismissButton = { VbTextButton(text = s.actionCancel, onClick = { renameOpen = false }) }
        )
    }

    if (deleteConfirm) {
        AlertDialog(
            onDismissRequest = { deleteConfirm = false },
            containerColor = c.panel,
            title = { Text(s.actionDelete, color = c.text) },
            text = { Text("\"${summary.pack.name}\" silinsin mi?", color = c.dim) },
            confirmButton = {
                VbTextButton(
                    text = s.actionDelete,
                    destructive = true,
                    onClick = {
                        host.deletePack(summary.pack.id)
                        deleteConfirm = false
                        onBack()
                    }
                )
            },
            dismissButton = { VbTextButton(text = s.actionCancel, onClick = { deleteConfirm = false }) }
        )
    }
}

@Composable
private fun PackImportDialog(
    host: VocaIosHost,
    targetPackId: Long?,
    initialName: String,
    initialText: String,
    onDismiss: () -> Unit
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val settings by host.settings.collectAsState()
    val scope = rememberCoroutineScope()

    var name by remember(initialName) { mutableStateOf(initialName) }
    var rawText by remember(initialText) { mutableStateOf(initialText) }
    var preview by remember { mutableStateOf<PackImportPreview?>(null) }
    var splitDismissed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var fillingGemini by remember { mutableStateOf(false) }

    val splitSuggestion = remember(rawText, splitDismissed) {
        if (splitDismissed) null else WordListSplitter.suggest(rawText)
    }

    fun runPreview(text: String) {
        busy = true
        scope.launch {
            preview = host.buildPackPreview(text)
            busy = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.panel,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (targetPackId == null) s.packsAdd else s.packsAddWords, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                IconButton(onClick = onDismiss) {
                    Icon(VbIcons.Close, contentDescription = s.actionClose, tint = c.dim)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (preview == null) {
                    if (targetPackId == null) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Paket adı") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = c.accent,
                                unfocusedBorderColor = c.line,
                                focusedTextColor = c.text,
                                unfocusedTextColor = c.text
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VbSecondaryButton(
                            text = s.actionOpenFile,
                            onClick = {
                                host.pickPackFileForPreview { fileName, text ->
                                    if (name.isBlank()) name = fileName.substringBeforeLast('.')
                                    rawText = text
                                    splitDismissed = false
                                }
                            }
                        )
                        VbTextButton(
                            text = s.actionCopy,
                            onClick = {
                                host.copyToClipboard(PackTextParser.EXAMPLE_FORMAT)
                                host.showToast("Örnek biçim kopyalandı.")
                            }
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(c.raised)
                            .border(1.dp, c.line, RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = PackTextParser.EXAMPLE_FORMAT,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = c.dim
                        )
                    }
                    OutlinedTextField(
                        value = rawText,
                        onValueChange = {
                            rawText = it
                            splitDismissed = false
                        },
                        placeholder = { Text(s.packsPaste) },
                        minLines = 5,
                        maxLines = 10,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = c.accent,
                            unfocusedBorderColor = c.line,
                            focusedTextColor = c.text,
                            unfocusedTextColor = c.text
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (busy) {
                        CircularProgressIndicator(color = c.accent, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                } else {
                    val pv = preview!!
                    if (splitSuggestion != null) {
                        VbBanner(
                            text = "Bunlar ${splitSuggestion.size} ayrı kelime mi?",
                            dotColor = c.accent,
                            action = {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    VbTextButton(
                                        text = "Evet, ayır",
                                        accent = true,
                                        onClick = {
                                            val separated = splitSuggestion.joinToString("\n")
                                            rawText = separated
                                            splitDismissed = true
                                            runPreview(separated)
                                        }
                                    )
                                    VbTextButton(text = "Kalsın", onClick = { splitDismissed = true })
                                }
                            }
                        )
                    }

                    Text(
                        text = "${pv.readyCount} hazır · ${pv.missingCount} anlam eksik · ${pv.duplicateCount} tekrar" +
                            if (pv.truncatedCount > 0) " · ${pv.truncatedCount} sınır dışı" else "",
                        style = MaterialTheme.typography.labelLarge,
                        color = c.accentText
                    )

                    if (pv.missingCount > 0 && settings.hasApiKey) {
                        VbSecondaryButton(
                            text = if (fillingGemini) "Dolduruluyor…" else "Eksikleri doldur (Gemini)",
                            enabled = !fillingGemini,
                            onClick = {
                                fillingGemini = true
                                scope.launch {
                                    val missingWords = pv.items.filter { it.meaning.isBlank() }.map { it.word }
                                    val res = host.fillMissingWithGemini(missingWords)
                                    res.onSuccess { map ->
                                        val updatedItems = pv.items.map { item ->
                                            if (item.userProvidedMeaning || item.meaning.isNotBlank()) item
                                            else {
                                                val hit = map[item.wordKey]
                                                if (hit != null && hit.meaning.isNotBlank()) {
                                                    item.copy(
                                                        meaning = hit.meaning,
                                                        exampleSource = item.exampleSource.ifBlank { hit.example },
                                                        exampleTarget = item.exampleTarget.ifBlank { hit.exampleMeaning }
                                                    )
                                                } else item
                                            }
                                        }
                                        val miss = updatedItems.count { it.meaning.isBlank() }
                                        preview = pv.copy(items = updatedItems, readyCount = updatedItems.size - miss, missingCount = miss)
                                    }.onFailure { err ->
                                        host.showToast(err.message ?: "Gemini doldurma başarısız.")
                                    }
                                    fillingGemini = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    HorizontalDivider(color = c.line)
                    pv.items.take(80).forEachIndexed { idx, item ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(c.raised)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(item.word, style = MaterialTheme.typography.titleSmall, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = {
                                        val nextItems = pv.items.toMutableList().also { it.removeAt(idx) }
                                        val miss = nextItems.count { it.meaning.isBlank() }
                                        preview = pv.copy(items = nextItems, readyCount = nextItems.size - miss, missingCount = miss)
                                    },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(VbIcons.Close, contentDescription = s.actionDelete, tint = c.dim, modifier = Modifier.size(14.dp))
                                }
                            }
                            Text(
                                text = item.meaning.ifBlank { s.packsMissingMeaning },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (item.meaning.isBlank()) c.bad else c.dim
                            )
                            if (item.suspectJoined) {
                                Text(s.packsSuspectJoined, style = MaterialTheme.typography.labelSmall, color = c.accentText)
                            }
                        }
                    }
                    if (pv.items.size > 80) {
                        Text("+${pv.items.size - 80} kelime daha", style = MaterialTheme.typography.bodySmall, color = c.dim)
                    }
                }
            }
        },
        confirmButton = {
            if (preview == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VbTextButton(text = s.actionCancel, onClick = onDismiss)
                    VbPrimaryButton(
                        text = "Önizle",
                        enabled = rawText.isNotBlank() && !busy,
                        onClick = { runPreview(rawText) }
                    )
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VbSecondaryButton(text = s.actionBack, onClick = { preview = null })
                    VbPrimaryButton(
                        text = s.actionSave,
                        enabled = preview!!.items.isNotEmpty() && !busy && !fillingGemini,
                        onClick = {
                            busy = true
                            scope.launch {
                                host.savePackFromPreview(
                                    name = name.trim().ifEmpty { "Yeni Paket" },
                                    preview = preview!!,
                                    targetPackId = targetPackId
                                )
                                busy = false
                                onDismiss()
                            }
                        }
                    )
                }
            }
        }
    )
}

@Composable
private fun ReadyPacksCatalogDialog(
    host: VocaIosHost,
    onDismiss: () -> Unit
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var catalog by remember { mutableStateOf<PackCatalogIndex?>(null) }
    var installingId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        loading = true
        errorMsg = null
        host.fetchReadyPackCatalog().fold(
            onSuccess = { catalog = it },
            onFailure = { errorMsg = it.message ?: "Katalog yüklenemedi." }
        )
        loading = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.panel,
        title = { Text(s.packsReadyTitle, color = c.text) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(PackCatalogClient.OSYM_DISCLAIMER, style = MaterialTheme.typography.bodySmall, color = c.dim)
                when {
                    loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(color = c.accent, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(s.packsLoadingCatalog, style = MaterialTheme.typography.bodySmall, color = c.dim)
                        }
                    }
                    errorMsg != null -> {
                        Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = c.bad)
                    }
                    catalog != null -> {
                        val packs = catalog!!.packs
                        if (packs.isEmpty()) {
                            Text(s.packsEmpty, style = MaterialTheme.typography.bodySmall, color = c.dim)
                        } else {
                            packs.forEach { item ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = c.raised,
                                    border = BorderStroke(1.dp, c.line)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(item.name, style = MaterialTheme.typography.titleSmall, color = c.text)
                                        Text(
                                            text = "${item.description} (${s.wordsCount.format(item.wordCount)})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.dim
                                        )
                                        VbPrimaryButton(
                                            text = if (installingId == item.id) s.writeLoading else s.packsInstall,
                                            enabled = installingId == null,
                                            onClick = {
                                                installingId = item.id
                                                scope.launch {
                                                    host.downloadReadyPack(item).fold(
                                                        onSuccess = { p ->
                                                            host.showToast("\"${p.name}\" yüklendi.")
                                                            onDismiss()
                                                        },
                                                        onFailure = { err ->
                                                            host.showToast(err.message ?: "Paket indirilemedi.")
                                                        }
                                                    )
                                                    installingId = null
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { VbTextButton(text = s.actionClose, onClick = onDismiss) }
    )
}

@Composable
private fun QrPasteDialog(
    host: VocaIosHost,
    title: String,
    targetPackId: Long?,
    onDismiss: () -> Unit
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val scope = rememberCoroutineScope()
    var raw by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.panel,
        title = { Text(title, color = c.text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${s.packsQrImportHint}\n${s.qrPlainHint}", style = MaterialTheme.typography.bodySmall, color = c.dim)
                OutlinedTextField(
                    value = raw,
                    onValueChange = { raw = it },
                    label = { Text(s.classPasteQrText) },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = c.accent,
                        unfocusedBorderColor = c.line,
                        focusedTextColor = c.text,
                        unfocusedTextColor = c.text
                    )
                )
                VbSecondaryButton(
                    text = s.classScanCamera,
                    onClick = {
                        host.scanQrWithCamera(targetPackId = targetPackId) { code ->
                            raw = code
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                VbSecondaryButton(
                    text = s.todayPasteTranslate.substringBefore(" "),
                    onClick = {
                        val clip = host.pasteIntoMixedWrite()
                        if (clip.isNotBlank()) raw = clip
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = { VbTextButton(text = s.actionCancel, onClick = onDismiss) },
        confirmButton = {
            VbPrimaryButton(
                text = s.actionSave,
                enabled = raw.isNotBlank() && !busy,
                onClick = {
                    busy = true
                    scope.launch {
                        host.importClassQrPayload(raw, targetPackId = targetPackId).fold(
                            onSuccess = { msg ->
                                host.showToast(msg)
                                onDismiss()
                            },
                            onFailure = { err -> host.showToast(err.message ?: "Kod okunamadı.") }
                        )
                        busy = false
                    }
                }
            )
        }
    )
}

@Composable
private fun QrDisplayDialog(
    title: String,
    payloads: List<String>,
    onCopy: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    var page by remember(payloads) { mutableStateOf(0) }
    val safePage = page.coerceIn(0, (payloads.size - 1).coerceAtLeast(0))
    val current = payloads.getOrNull(safePage).orEmpty()
    val matrix = remember(current) { if (current.isNotBlank()) runCatching { QrEncoder.encode(current) }.getOrNull() else null }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.panel,
        title = { Text("$title (${safePage + 1}/${payloads.size.coerceAtLeast(1)})", color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (matrix != null) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White)
                    ) {
                        drawRect(Color.White)
                        val quiet = 4
                        val total = matrix.size + quiet * 2
                        val cell = size.width / total.toFloat()
                        for (y in 0 until matrix.size) {
                            for (x in 0 until matrix.size) {
                                if (matrix.get(x, y)) {
                                    drawRect(
                                        color = Color.Black,
                                        topLeft = Offset((x + quiet) * cell, (y + quiet) * cell),
                                        size = Size(cell + 0.5f, cell + 0.5f)
                                    )
                                }
                            }
                        }
                    }
                }
                if (payloads.size > 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VbSecondaryButton(text = "◀", enabled = safePage > 0, onClick = { page = safePage - 1 })
                        VbSecondaryButton(text = "▶", enabled = safePage < payloads.lastIndex, onClick = { page = safePage + 1 })
                    }
                }
                VbSecondaryButton(
                    text = s.actionCopy,
                    onClick = { onCopy(current) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = { VbTextButton(text = s.actionClose, onClick = onDismiss) }
    )
}

@Composable
private fun StudentNumberDialog(
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    var number by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.panel,
        title = { Text(s.classShowMyResult, color = c.text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(s.classResultDisclaimer, style = MaterialTheme.typography.bodySmall, color = c.dim)
                OutlinedTextField(
                    value = number,
                    onValueChange = { number = it.filter(Char::isDigit).take(4) },
                    label = { Text(s.classStudentNumber) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = c.accent,
                        unfocusedBorderColor = c.line,
                        focusedTextColor = c.text,
                        unfocusedTextColor = c.text
                    )
                )
            }
        },
        dismissButton = { VbTextButton(text = s.actionCancel, onClick = onDismiss) },
        confirmButton = {
            VbPrimaryButton(
                text = s.actionSave,
                enabled = number.isNotBlank(),
                onClick = { onSubmit(number) }
            )
        }
    )
}
