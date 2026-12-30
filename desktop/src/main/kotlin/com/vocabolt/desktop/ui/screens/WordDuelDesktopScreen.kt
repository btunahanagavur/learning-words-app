package com.vocabolt.desktop.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.snapword.app.domain.classroom.QrEncoder
import com.snapword.app.domain.duel.DuelChallenge
import com.snapword.app.domain.duel.DuelComparison
import com.snapword.app.domain.duel.DuelOutcome
import com.snapword.app.domain.duel.DuelResult
import com.snapword.app.domain.duel.WordDuel
import com.snapword.app.platform.nowMillis
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.components.QrCodeBox
import com.vocabolt.desktop.ui.components.VbButton
import com.vocabolt.desktop.ui.components.VbChoicePill
import com.vocabolt.desktop.ui.components.VbTextButton
import com.vocabolt.desktop.ui.components.decodeQrFromClipboard
import com.vocabolt.desktop.ui.components.decodeQrFromFile
import com.vocabolt.desktop.ui.components.qrMatrixToPng
import com.vocabolt.desktop.ui.theme.VocaTheme
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter
import kotlinx.coroutines.launch

private enum class DuelMode { SETUP, PLAY, SUMMARY }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordDuelDesktopScreen(
    appState: DesktopAppState,
    onBack: () -> Unit
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val scope = rememberCoroutineScope()
    val packs by remember { appState.packRepository.observePackSummaries() }.collectAsState(initial = emptyList())

    var mode by remember { mutableStateOf(DuelMode.SETUP) }
    var setupTab by remember { mutableStateOf(0) } // 0=create, 1=join
    var playerName by remember { mutableStateOf("") }
    var selectedPackId by remember { mutableStateOf<Long?>(null) }
    var joinCode by remember { mutableStateOf("") }
    var opponentCode by remember { mutableStateOf("") }

    var activeChallenge by remember { mutableStateOf<DuelChallenge?>(null) }
    var currentQ by remember { mutableStateOf(0) }
    var startedAtMs by remember { mutableStateOf(0L) }
    var pickedOption by remember { mutableStateOf<String?>(null) }
    var correctCount by remember { mutableStateOf(0) }
    var wrongIndices by remember { mutableStateOf<List<Int>>(emptyList()) }
    var myResult by remember { mutableStateOf<DuelResult?>(null) }
    var comparison by remember { mutableStateOf<DuelComparison?>(null) }

    fun startPlaying(challenge: DuelChallenge) {
        activeChallenge = challenge
        currentQ = 0
        startedAtMs = nowMillis()
        pickedOption = null
        correctCount = 0
        wrongIndices = emptyList()
        myResult = null
        comparison = null
        opponentCode = ""
        mode = DuelMode.PLAY
    }

    fun copyText(text: String, msg: String) {
        runCatching {
            Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
            appState.showToast(msg)
        }
    }

    fun pickQrPng(): String? {
        val chooser = JFileChooser().apply {
            fileFilter = FileNameExtensionFilter("PNG/JPG Görsel", "png", "jpg", "jpeg")
        }
        return if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
            decodeQrFromFile(chooser.selectedFile)
        } else null
    }

    fun saveQrPng(text: String, defaultName: String) {
        val matrix = runCatching { QrEncoder.encode(text) }.getOrNull() ?: return
        val chooser = JFileChooser().apply {
            selectedFile = File(defaultName)
            fileFilter = FileNameExtensionFilter("PNG Görsel", "png")
        }
        if (chooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
            val target = if (chooser.selectedFile.extension.equals("png", ignoreCase = true)) {
                chooser.selectedFile
            } else {
                File(chooser.selectedFile.parentFile, "${chooser.selectedFile.name}.png")
            }
            runCatching { target.writeBytes(qrMatrixToPng(matrix)) }
                .onSuccess { appState.showToast("QR kaydedildi: ${target.name}") }
                .onFailure { appState.showToast("QR kaydedilemedi.") }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 24.dp),
        contentAlignment = Alignment.TopStart
    ) {
        Column(
            modifier = Modifier.widthIn(max = 780.dp).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                VbTextButton("← Geri", onClick = onBack)
                Spacer(Modifier.weight(1f))
                Text(s.duelTitle, style = MaterialTheme.typography.titleLarge, color = c.text)
            }
            Text(s.duelSubtitle, style = MaterialTheme.typography.bodyMedium, color = c.dim)

            when (mode) {
                DuelMode.SETUP -> {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VbChoicePill(s.duelCreate, selected = setupTab == 0, onClick = { setupTab = 0 })
                        VbChoicePill(s.duelJoin, selected = setupTab == 1, onClick = { setupTab = 1 })
                    }

                    OutlinedTextField(
                        value = playerName,
                        onValueChange = { playerName = it.take(24) },
                        label = { Text("Adın veya takma ad (isteğe bağlı)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (setupTab == 0) {
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.panel).padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text("Kelime kaynağı", style = MaterialTheme.typography.labelLarge, color = c.dim)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                VbChoicePill("Defterim", selected = selectedPackId == null, onClick = { selectedPackId = null })
                                packs.filter { it.totalCount >= WordDuel.MIN_QUESTIONS }.forEach { ps ->
                                    VbChoicePill(
                                        text = "${ps.pack.name} (${ps.totalCount})",
                                        selected = selectedPackId == ps.pack.id,
                                        onClick = { selectedPackId = ps.pack.id }
                                    )
                                }
                            }
                            VbButton(
                                text = "Düelloyu başlat (10 soru)",
                                primary = true,
                                onClick = {
                                    scope.launch {
                                        val packId = selectedPackId
                                        val (title, pairs) = if (packId == null) {
                                            "Defter Düellosu" to appState.repository.getAllWordsOnce().map { it.word to it.turkish }
                                        } else {
                                            val name = packs.firstOrNull { it.pack.id == packId }?.pack?.name ?: "Paket Düellosu"
                                            name to appState.packRepository.getPackWordsOnce(packId).map { it.word to it.meaning }
                                        }
                                        val trapMap = buildMap<String, String> {
                                            for ((w, _) in pairs) {
                                                val link = appState.dictionary.lookupTrLink(w)
                                                if (link != null && link.isTrap && link.lookalike.isNotBlank()) put(w, link.lookalike)
                                            }
                                        }
                                        val duel = WordDuel.createFromWords(
                                            entries = pairs,
                                            title = title,
                                            creatorName = playerName,
                                            questionCount = WordDuel.DEFAULT_QUESTIONS,
                                            trapProvider = { trapMap[it] }
                                        )
                                        if (duel == null) {
                                            appState.showToast("Düello için en az 4 farklı kelime gerekiyor.")
                                        } else {
                                            startPlaying(duel)
                                        }
                                    }
                                }
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.panel).padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = joinCode,
                                onValueChange = { joinCode = it },
                                label = { Text("VBD1|... düello kodu") },
                                minLines = 3,
                                maxLines = 6,
                                modifier = Modifier.fillMaxWidth()
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                VbButton("Görselden QR oku", primary = false, onClick = {
                                    val raw = pickQrPng()
                                    if (raw != null) joinCode = raw else appState.showToast("Görselde QR kodu bulunamadı.")
                                })
                                VbButton("Panodan al", primary = false, onClick = {
                                    val raw = decodeQrFromClipboard()
                                    if (raw != null) joinCode = raw else appState.showToast("Panoda düello QR'ı veya kodu yok.")
                                })
                                VbButton("Düelloya başla", primary = true, onClick = {
                                    val parsed = WordDuel.decodeChallenge(joinCode)
                                    if (parsed == null) {
                                        appState.showToast("Geçersiz veya bozuk düello kodu.")
                                    } else {
                                        startPlaying(parsed)
                                    }
                                })
                            }
                        }
                    }
                }

                DuelMode.PLAY -> {
                    val ch = activeChallenge
                    val q = ch?.questions?.getOrNull(currentQ)
                    if (ch != null && q != null) {
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.panel).padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("${ch.title} · Soru ${currentQ + 1}/${ch.questions.size}", style = MaterialTheme.typography.labelLarge, color = c.accentText)
                                Spacer(Modifier.weight(1f))
                                Text("Doğru: $correctCount", style = MaterialTheme.typography.labelLarge, color = c.ok)
                            }
                            Text(q.word, style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold), color = c.text)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                q.options.forEach { opt ->
                                    val isCorrect = opt == q.answer
                                    val isPicked = pickedOption == opt
                                    val bg = when {
                                        pickedOption == null -> c.raised
                                        isCorrect -> c.ok.copy(alpha = 0.22f)
                                        isPicked -> c.bad.copy(alpha = 0.22f)
                                        else -> c.raised.copy(alpha = 0.55f)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(bg)
                                            .padding(horizontal = 14.dp, vertical = 12.dp)
                                    ) {
                                        VbTextButton(
                                            text = opt,
                                            onClick = {
                                                if (pickedOption != null) return@VbTextButton
                                                pickedOption = opt
                                                if (isCorrect) {
                                                    correctCount++
                                                } else {
                                                    wrongIndices = wrongIndices + currentQ
                                                }
                                            },
                                            accent = isPicked && pickedOption == null
                                        )
                                    }
                                }
                            }
                            if (pickedOption != null) {
                                VbButton(
                                    text = if (currentQ + 1 < ch.questions.size) "Sonraki soru" else "Sonucu gör",
                                    primary = true,
                                    onClick = {
                                        if (currentQ + 1 < ch.questions.size) {
                                            currentQ++
                                            pickedOption = null
                                        } else {
                                            val durSec = ((nowMillis() - startedAtMs) / 1000L).toInt().coerceIn(1, 3600)
                                            val res = DuelResult(
                                                duelId = ch.id,
                                                playerName = playerName.ifBlank { "Sen" },
                                                correct = correctCount,
                                                total = ch.questions.size,
                                                durationSec = durSec,
                                                wrongIndices = wrongIndices
                                            )
                                            myResult = res
                                            val oppCorrect = ch.creatorCorrect
                                            if (oppCorrect != null) {
                                                val opp = DuelResult(
                                                    duelId = ch.id,
                                                    playerName = ch.creatorName.ifBlank { "Rakip" },
                                                    correct = oppCorrect,
                                                    total = ch.questions.size,
                                                    durationSec = ch.creatorDurationSec ?: 0
                                                )
                                                comparison = WordDuel.compare(res, opp)
                                            }
                                            mode = DuelMode.SUMMARY
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                DuelMode.SUMMARY -> {
                    val ch = activeChallenge
                    val res = myResult
                    if (ch != null && res != null) {
                        val isCreator = ch.creatorCorrect == null
                        val challengeWithScore = if (isCreator) {
                            ch.copy(
                                creatorName = playerName.ifBlank { ch.creatorName },
                                creatorCorrect = res.correct,
                                creatorDurationSec = res.durationSec
                            )
                        } else ch
                        val sharePayload = if (isCreator) WordDuel.encodeChallenge(challengeWithScore) else WordDuel.encodeResult(res)
                        val shareMatrix = remember(sharePayload) { runCatching { QrEncoder.encode(sharePayload) }.getOrNull() }

                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.panel).padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text("${res.correct} / ${res.total} doğru · ${res.durationSec} sn", style = MaterialTheme.typography.headlineSmall, color = c.text)

                            comparison?.let { cmp ->
                                val banner = when (cmp.outcome) {
                                    DuelOutcome.WIN -> s.duelWin
                                    DuelOutcome.LOSS -> s.duelLoss
                                    DuelOutcome.DRAW -> s.duelDraw
                                }
                                Text(
                                    "$banner (${cmp.myResult.playerName}: ${cmp.myResult.correct}/${cmp.myResult.total} · ${cmp.myResult.durationSec}s  vs  ${cmp.opponentResult.playerName}: ${cmp.opponentResult.correct}/${cmp.opponentResult.total}${if (cmp.opponentResult.durationSec > 0) " · ${cmp.opponentResult.durationSec}s" else ""})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = when (cmp.outcome) {
                                        DuelOutcome.WIN -> c.ok
                                        DuelOutcome.LOSS -> c.bad
                                        DuelOutcome.DRAW -> c.accentText
                                    }
                                )
                            }

                            HorizontalDivider(color = c.line)
                            Text(
                                if (isCreator) "Arkadaşına bu QR veya kodu gönder:" else s.duelResultQr + " (kurucuya gönder):",
                                style = MaterialTheme.typography.labelLarge,
                                color = c.dim
                            )
                            if (shareMatrix != null) {
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    QrCodeBox(matrix = shareMatrix, modifier = Modifier.fillMaxWidth(0.45f))
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                VbButton("Kodu kopyala", primary = true, onClick = { copyText(sharePayload, "Düello kodu kopyalandı.") })
                                if (shareMatrix != null) {
                                    VbButton("PNG kaydet", primary = false, onClick = {
                                        saveQrPng(sharePayload, if (isCreator) "vocabolt_duello.png" else "vocabolt_duello_sonuc.png")
                                    })
                                }
                                VbTextButton("Yeni düello", onClick = { mode = DuelMode.SETUP })
                            }

                            if (isCreator) {
                                HorizontalDivider(color = c.line)
                                Text(s.duelCompare, style = MaterialTheme.typography.titleSmall, color = c.text)
                                OutlinedTextField(
                                    value = opponentCode,
                                    onValueChange = { opponentCode = it },
                                    label = { Text("Rakibin VBDR1|... sonuç kodu") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    VbButton("Sonuç QR oku", primary = false, onClick = {
                                        val raw = pickQrPng()
                                        if (raw != null) opponentCode = raw else appState.showToast("QR okunamadı.")
                                    })
                                    VbButton("Panodan al", primary = false, onClick = {
                                        val raw = decodeQrFromClipboard()
                                        if (raw != null) opponentCode = raw else appState.showToast("Panoda sonuç QR'ı yok.")
                                    })
                                    VbButton("Karşılaştır", primary = true, onClick = {
                                        val opp = WordDuel.decodeResult(opponentCode, expectedDuelId = ch.id)
                                        if (opp == null) {
                                            appState.showToast("Geçersiz veya farklı bir düelloya ait sonuç kodu.")
                                        } else {
                                            comparison = WordDuel.compare(res, opp)
                                        }
                                    })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
