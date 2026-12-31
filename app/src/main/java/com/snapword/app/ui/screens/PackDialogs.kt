package com.snapword.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.snapword.app.data.remote.CatalogExamDate
import com.snapword.app.data.repository.PackRepository
import com.snapword.app.domain.PackSummary
import com.snapword.app.domain.PackWord
import com.snapword.app.domain.classroom.ClassQr
import com.snapword.app.domain.classroom.ClassResultRecord
import com.snapword.app.domain.classroom.ClassroomHelper
import com.snapword.app.domain.classroom.QrEcc
import com.snapword.app.domain.classroom.QrEncoder
import com.snapword.app.domain.study.ExamPlanner
import com.snapword.app.domain.study.ExamPreset
import com.snapword.app.ui.components.AndroidQrScanner
import com.snapword.app.ui.components.QrCodeBox
import com.snapword.app.ui.components.VbButton
import com.snapword.app.ui.components.VbChoicePill
import com.snapword.app.ui.components.VbDialog
import com.snapword.app.ui.components.VbTextButton
import com.snapword.app.ui.theme.SnapTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PackDetailDialogs(
    summary: PackSummary,
    words: List<PackWord>,
    classResults: List<ClassResultRecord>,
    packRepository: PackRepository,
    cachedExamDates: List<CatalogExamDate>,
    todayDay: Long,
    avgSecPerAnswer: Double?,
    context: Context,
    scope: CoroutineScope,
    renameOpen: Boolean,
    renameInput: String,
    onRenameInput: (String) -> Unit,
    onDismissRename: () -> Unit,
    resetConfirm: Boolean,
    onDismissReset: () -> Unit,
    deleteConfirm: Boolean,
    onDismissDelete: () -> Unit,
    onDeleted: () -> Unit,
    examDialogOpen: Boolean,
    selectedPreset: ExamPreset,
    onPresetChange: (ExamPreset) -> Unit,
    dateInput: String,
    onDateInput: (String) -> Unit,
    onDismissExam: () -> Unit,
    packQrDialogOpen: Boolean,
    packQrIndex: Int,
    onPackQrIndex: (Int) -> Unit,
    onDismissPackQr: () -> Unit,
    studentResultDialogOpen: Boolean,
    studentNumberInput: String,
    onStudentNumberInput: (String) -> Unit,
    onDismissStudentResult: () -> Unit,
    collectResultsDialogOpen: Boolean,
    resultPasteInput: String,
    onResultPasteInput: (String) -> Unit,
    lastCollectedLabel: String?,
    onSaveResultText: suspend (String) -> Boolean,
    onPickResultImage: () -> Unit,
    onDismissCollectResults: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val c = SnapTheme.colors
    val s = SnapTheme.strings
    val plan = summary.examPlan

    if (renameOpen) {
        VbDialog(
            title = s.packsRename,
            onDismiss = onDismissRename,
            confirmText = s.actionSave,
            onConfirm = {
                onDismissRename()
                scope.launch { packRepository.renamePack(summary.pack.id, renameInput) }
            }
        ) {
            OutlinedTextField(
                value = renameInput,
                onValueChange = onRenameInput,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (resetConfirm) {
        VbDialog(
            title = s.packsReset,
            onDismiss = onDismissReset,
            confirmText = s.actionReset,
            destructive = true,
            onConfirm = {
                onDismissReset()
                scope.launch {
                    packRepository.resetProgress(summary.pack.id)
                    onShowMessage(s.packsResetDone)
                }
            }
        ) {
            Text(s.packsResetBody, color = c.dim)
        }
    }

    if (deleteConfirm) {
        VbDialog(
            title = "Paketi sil",
            onDismiss = onDismissDelete,
            confirmText = s.actionDelete,
            destructive = true,
            onConfirm = {
                onDismissDelete()
                onDeleted()
                scope.launch {
                    packRepository.deletePack(summary.pack.id)
                    onShowMessage("Paket silindi.")
                }
            }
        ) {
            Text(s.packsDeleteBody.replace("{name}", summary.pack.name), color = c.dim)
        }
    }

    if (examDialogOpen) {
        var dailyChoice by remember(summary.pack.id) { mutableStateOf(summary.pack.dailyNew) }
        val parsedDay = ExamPlanner.parseIsoDateEpochDay(dateInput)
        val validDay = parsedDay != null && parsedDay > todayDay
        val previewPlan = if (validDay) {
            ExamPlanner.plan(summary.unseenCount, todayDay, parsedDay!!, chosenPerDay = dailyChoice)
        } else null
        val load = if (previewPlan != null) {
            ExamPlanner.estimateLoad(summary.unseenCount, summary.dueReviewsCount, previewPlan, avgSecPerAnswer)
        } else null
        val suggestedDates = if (selectedPreset != ExamPreset.CUSTOM) {
            cachedExamDates.filter { it.exam.equals(selectedPreset.key, ignoreCase = true) }
        } else emptyList()

        VbDialog(
            title = if (plan == null) s.examSetDate else s.examChangeDate,
            onDismiss = onDismissExam,
            confirmText = s.actionSave,
            onConfirm = {
                if (!validDay) {
                    onShowMessage(s.examInvalidDate)
                    return@VbDialog
                }
                val chosenDay = parsedDay!!
                onDismissExam()
                scope.launch {
                    packRepository.setPackDailyNew(summary.pack.id, dailyChoice)
                    packRepository.setPackExamDate(summary.pack.id, chosenDay)
                    onShowMessage(s.packsExamSaved)
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExamPreset.entries.forEach { preset ->
                        VbChoicePill(
                            text = preset.label,
                            selected = selectedPreset == preset,
                            onClick = { onPresetChange(preset) }
                        )
                    }
                }
                if (suggestedDates.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        suggestedDates.forEach { ed ->
                            VbChoicePill(
                                text = "${ed.label} (${ed.date})",
                                selected = dateInput.trim() == ed.date,
                                onClick = { onDateInput(ed.date) }
                            )
                        }
                    }
                    Text(s.examOsymCheck, style = MaterialTheme.typography.bodySmall, color = c.dim)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(14L, 30L, 60L, 90L, 180L).forEach { offset ->
                        val iso = ExamPlanner.formatIsoDate(todayDay + offset)
                        VbChoicePill(
                            text = "+${offset}g",
                            selected = dateInput.trim() == iso,
                            onClick = { onDateInput(iso) }
                        )
                    }
                }
                OutlinedTextField(
                    value = dateInput,
                    onValueChange = onDateInput,
                    label = { Text(s.examDateLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(s.packDailyTitle, style = MaterialTheme.typography.labelLarge, color = c.dim)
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
                if (validDay && load != null) {
                    val previewText = s.examLoadPreview
                        .replace("{new}", load.newPerDay.toString())
                        .replace("{answers}", load.estimatedAnswers.toString())
                        .replace("{min}", load.minMinutes.toString())
                        .replace("{max}", load.maxMinutes.toString())
                    Text(previewText, style = MaterialTheme.typography.bodySmall, color = c.text)
                    if (load.wordsLeftOut > 0) {
                        Text(
                            s.examWordsLeftOut.replace("{count}", load.wordsLeftOut.toString()),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.bad
                        )
                    }
                    if (load.shouldSplit) {
                        Text(s.examSplitNotice, style = MaterialTheme.typography.bodySmall, color = c.dim)
                    }
                } else {
                    Text(s.examInvalidDate, style = MaterialTheme.typography.bodySmall, color = c.bad)
                }
                if (plan != null) {
                    VbTextButton(s.examClearDate, onClick = {
                        onDismissExam()
                        scope.launch { packRepository.setPackExamDate(summary.pack.id, 0L) }
                    })
                }
            }
        }
    }

    if (packQrDialogOpen && words.isNotEmpty() && words.size <= ClassQr.MAX_WORDS) {
        val orderedPairs = remember(words) {
            words.sortedWith(compareBy<PackWord> { it.position }.thenBy { it.id })
                .map { it.word to it.meaning }
        }
        val parts = remember(summary.pack.name, orderedPairs) { ClassQr.encodePack(summary.pack.name, orderedPairs) }
        val safeIdx = packQrIndex.coerceIn(0, parts.lastIndex)
        val currentText = parts[safeIdx]
        val matrix = remember(currentText) { QrEncoder.encode(currentText, QrEcc.LOW) }

        VbDialog(
            title = "${s.packsQrShare} (${safeIdx + 1} / ${parts.size})",
            onDismiss = onDismissPackQr,
            confirmText = s.actionClose,
            onConfirm = onDismissPackQr
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(s.packsQrImportHint, style = MaterialTheme.typography.bodySmall, color = c.dim)
                QrCodeBox(matrix = matrix, modifier = Modifier.fillMaxWidth(0.92f))
                Text(
                    s.packsQrMeta.replace("{idx}", (safeIdx + 1).toString()).replace("{total}", parts.size.toString()).replace("{words}", orderedPairs.size.toString()).replace("{bytes}", currentText.encodeToByteArray().size.toString()),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.dim
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VbButton(s.actionPrevious, primary = false, enabled = safeIdx > 0, onClick = { onPackQrIndex(safeIdx - 1) })
                    VbButton("Sonraki", primary = true, enabled = safeIdx < parts.lastIndex, onClick = { onPackQrIndex(safeIdx + 1) })
                    VbTextButton(s.actionCopy, accent = true, onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Boltfolio QR", currentText))
                        onShowMessage(s.packsQrCopied)
                    })
                }
            }
        }
    }

    if (studentResultDialogOpen) {
        val orderedWords = remember(words) {
            words.sortedWith(compareBy<PackWord> { it.position }.thenBy { it.id })
        }
        val cleanNum = studentNumberInput.filter(Char::isDigit).take(4)
        val result = remember(summary.pack.classId, cleanNum, orderedWords) {
            ClassroomHelper.buildStudentResult(summary.pack.classId, cleanNum, orderedWords)
        }
        val resultText = remember(result) { ClassQr.encodeResult(result) }
        val hardNames = remember(result.hard, orderedWords) {
            result.hard.mapNotNull { orderedWords.getOrNull(it)?.word }
        }
        VbDialog(
            title = s.classShowMyResult,
            onDismiss = onDismissStudentResult,
            confirmText = s.actionClose,
            onConfirm = onDismissStudentResult
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = studentNumberInput,
                    onValueChange = { onStudentNumberInput(it.filter(Char::isDigit).take(4)) },
                    label = { Text(s.classStudentNumber) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    s.packsResultShareBody.replace("{num}", cleanNum.ifEmpty { "-" }).replace("{studied}", result.studied.toString()).replace("{total}", orderedWords.size.toString()).replace("{learned}", result.learned.toString()).replace("{correct}", result.correct.toString()).replace("{wrong}", result.wrong.toString()) + "${s.classHardestWords}: ${if (hardNames.isEmpty()) "-" else hardNames.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.text,
                    modifier = Modifier.fillMaxWidth()
                )
                if (cleanNum.isNotEmpty()) {
                    val matrix = remember(resultText) { QrEncoder.encode(resultText, QrEcc.LOW) }
                    QrCodeBox(matrix = matrix, modifier = Modifier.fillMaxWidth(0.75f))
                    VbTextButton(s.actionCopy, accent = true, onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Boltfolio Sonuç", resultText))
                        onShowMessage(s.packsResultCopied)
                    })
                }
            }
        }
    }

    if (collectResultsDialogOpen) {
        fun launchContinuousScan() {
            if (!collectResultsDialogOpen) return
            AndroidQrScanner.scanQrCode(
                context = context,
                onResult = { raw ->
                    scope.launch {
                        onSaveResultText(raw)
                        if (collectResultsDialogOpen) launchContinuousScan()
                    }
                },
                onCancelled = {},
                onUnavailable = { msg -> onShowMessage(msg) }
            )
        }
        VbDialog(
            title = s.classCollectResults,
            onDismiss = onDismissCollectResults,
            confirmText = s.actionClose,
            onConfirm = onDismissCollectResults
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Text(s.packsResultsScannedCount.replace("{count}", classResults.size.toString()), style = MaterialTheme.typography.bodyMedium, color = c.text)
                lastCollectedLabel?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = c.accentText)
                }
                Text(s.classResultDisclaimer, style = MaterialTheme.typography.bodySmall, color = c.dim)
                VbButton(
                    text = s.classScanCamera,
                    primary = true,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { launchContinuousScan() }
                )
                VbButton(
                    text = s.classScanImage,
                    primary = false,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onPickResultImage
                )
                OutlinedTextField(
                    value = resultPasteInput,
                    onValueChange = onResultPasteInput,
                    label = { Text(s.classPasteQrText) },
                    placeholder = { Text("VBR1|...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                VbButton(
                    text = "Sonucu ekle",
                    primary = false,
                    enabled = resultPasteInput.isNotBlank(),
                    onClick = {
                        val text = resultPasteInput
                        onResultPasteInput("")
                        scope.launch { onSaveResultText(text) }
                    }
                )
            }
        }
    }
}
