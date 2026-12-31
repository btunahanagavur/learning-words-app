package com.vocabolt.desktop.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snapword.app.domain.classroom.QrEncoder
import com.snapword.app.domain.duel.DuelChallenge
import com.snapword.app.domain.duel.DuelComparison
import com.snapword.app.domain.duel.DuelDifficulty
import com.snapword.app.domain.duel.DuelOutcome
import com.snapword.app.domain.duel.DuelResult
import com.snapword.app.domain.duel.WordDuel
import com.snapword.app.platform.nowMillis
import com.vocabolt.desktop.ui.DesktopAppState
import com.vocabolt.desktop.ui.components.QrCodeBox
import com.vocabolt.desktop.ui.components.VbButton
import com.vocabolt.desktop.ui.components.VbChoicePill
import com.vocabolt.desktop.ui.components.VbIcons
import com.vocabolt.desktop.ui.components.VbTextButton
import com.vocabolt.desktop.ui.components.boltReveal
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

private enum class DuelMode { SETUP, INVITE, PLAY, SUMMARY }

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
    var selectedPackId by remember { mutableStateOf<Long?>(null) } // null=Defterim, -1L=Sözlükten rastgele
    var difficulty by remember { mutableStateOf(DuelDifficulty.MEDIUM) }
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

    fun createDuel(onReady: (DuelChallenge) -> Unit) {
        scope.launch {
            val packId = selectedPackId
            val (title, pairs) = when (packId) {
                null -> s.duelNotebookTitle to appState.repository.getAllWordsOnce().map { it.word to it.turkish }
                -1L -> "${s.duelDictPrefix} · ${difficulty.label}" to appState.dictionary.randomDuelWords(difficulty, limit = 40)
                else -> {
                    val name = packs.firstOrNull { it.pack.id == packId }?.pack?.name ?: s.duelPackTitle
                    name to appState.packRepository.getPackWordsOnce(packId).map { it.word to it.meaning }
                }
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
                appState.showToast(s.duelMinWords)
            } else {
                onReady(duel)
            }
        }
    }

    fun copyText(text: String, msg: String) {
        runCatching {
            Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
            appState.showToast(msg)
        }
    }

    fun pickQrPng(): String? {
        val chooser = JFileChooser().apply {
            fileFilter = FileNameExtensionFilter(s.duelFileImages, "png", "jpg", "jpeg")
        }
        return if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
            decodeQrFromFile(chooser.selectedFile)
        } else null
    }

    fun saveQrPng(text: String, defaultName: String) {
        val matrix = runCatching { QrEncoder.encode(text) }.getOrNull() ?: return
        val chooser = JFileChooser().apply {
            selectedFile = File(defaultName)
            fileFilter = FileNameExtensionFilter(s.duelFilePng, "png")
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
                VbTextButton(s.actionBackArrow, onClick = onBack)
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
                        label = { Text(s.duelNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (setupTab == 0) {
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.panel).padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(s.duelSourceLabel, style = MaterialTheme.typography.labelLarge, color = c.dim)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                VbChoicePill("Defterim", selected = selectedPackId == null, onClick = { selectedPackId = null })
                                VbChoicePill(s.duelSourceDict, selected = selectedPackId == -1L, onClick = { selectedPackId = -1L })
                                packs.filter { it.totalCount >= WordDuel.MIN_QUESTIONS }.forEach { ps ->
                                    VbChoicePill(
                                        text = "${ps.pack.name} (${ps.totalCount})",
                                        selected = selectedPackId == ps.pack.id,
                                        onClick = { selectedPackId = ps.pack.id }
                                    )
                                }
                            }
                            if (selectedPackId == -1L) {
                                Text("Zorluk seviyesi", style = MaterialTheme.typography.labelLarge, color = c.dim)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DuelDifficulty.entries.forEach { d ->
                                        val label = when (d) {
                                            DuelDifficulty.EASY -> s.duelDiffEasy
                                            DuelDifficulty.MEDIUM -> s.duelDiffMedium
                                            DuelDifficulty.HARD -> s.duelDiffHard
                                            DuelDifficulty.MIXED -> s.duelDiffMixed
                                        }
                                        VbChoicePill(label, selected = difficulty == d, onClick = { difficulty = d })
                                    }
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                VbButton(
                                    text = s.duelCreateQrBtn,
                                    primary = true,
                                    onClick = {
                                        createDuel { duel ->
                                            activeChallenge = duel
                                            mode = DuelMode.INVITE
                                        }
                                    }
                                )
                                VbButton(
                                    text = s.duelPlayFirstBtn,
                                    primary = false,
                                    onClick = { createDuel { duel -> startPlaying(duel) } }
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.panel).padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = joinCode,
                                onValueChange = { joinCode = it },
                                label = { Text(s.duelCodeHint) },
                                minLines = 3,
                                maxLines = 6,
                                modifier = Modifier.fillMaxWidth()
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                VbButton(s.duelReadQrImage, primary = false, onClick = {
                                    val raw = pickQrPng()
                                    if (raw != null) joinCode = raw else appState.showToast(s.duelQrNotFound)
                                })
                                VbButton("Panodan al", primary = false, onClick = {
                                    val raw = decodeQrFromClipboard()
                                    if (raw != null) joinCode = raw else appState.showToast(s.duelNoClipCode)
                                })
                                VbButton(s.duelBeginBtn, primary = true, onClick = {
                                    val parsed = WordDuel.decodeChallenge(joinCode)
                                    if (parsed == null) {
                                        appState.showToast(s.duelInvalidCode)
                                    } else {
                                        startPlaying(parsed)
                                    }
                                })
                            }
                        }
                    }
                }

                DuelMode.INVITE -> {
                    val ch = activeChallenge
                    if (ch != null) {
                        val invitePayload = remember(ch) { WordDuel.encodeChallenge(ch) }
                        val inviteMatrix = remember(invitePayload) { runCatching { QrEncoder.encode(invitePayload) }.getOrNull() }
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.panel).padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(s.duelInviteTitle, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = c.text)
                            Text(s.duelInviteDesc, style = MaterialTheme.typography.bodySmall, color = c.dim)
                            Text("${ch.title} · ${ch.questions.size}", style = MaterialTheme.typography.labelLarge, color = c.accentText)
                            if (inviteMatrix != null) {
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    QrCodeBox(matrix = inviteMatrix, modifier = Modifier.fillMaxWidth(0.5f))
                                }
                            } else {
                                Text(s.duelQrEncodeError, style = MaterialTheme.typography.bodyMedium, color = c.bad)
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                VbButton(s.duelPlayNowBtn, primary = true, onClick = { startPlaying(ch) })
                                VbButton(s.duelCopyCode, primary = false, onClick = { copyText(invitePayload, s.duelCodeCopied) })
                                if (inviteMatrix != null) {
                                    VbButton("PNG kaydet", primary = false, onClick = {
                                        saveQrPng(invitePayload, "boltfolio_duello.png")
                                    })
                                }
                                VbTextButton(s.duelNewBtn, onClick = { mode = DuelMode.SETUP })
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
                                Text(s.duelQProgress.replace("{title}", ch.title).replace("{idx}", (currentQ + 1).toString()).replace("{total}", ch.questions.size.toString()), style = MaterialTheme.typography.labelLarge, color = c.accentText)
                                Spacer(Modifier.weight(1f))
                                Text(s.duelCorrectCount.replace("{count}", correctCount.toString()), style = MaterialTheme.typography.labelLarge, color = c.ok)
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
                                    text = if (currentQ + 1 < ch.questions.size) s.duelNextQ else s.duelSeeResult,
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
                            Text(s.duelResultSummary.replace("{correct}", res.correct.toString()).replace("{total}", res.total.toString()).replace("{sec}", res.durationSec.toString()), style = MaterialTheme.typography.headlineSmall, color = c.text)

                            comparison?.let { cmp ->
                                val winnerLabel = when (cmp.outcome) {
                                    DuelOutcome.WIN -> s.duelWinnerBanner.replace("{name}", cmp.myResult.playerName.ifBlank { s.duelPlayer1 })
                                    DuelOutcome.LOSS -> s.duelWinnerBanner.replace("{name}", cmp.opponentResult.playerName.ifBlank { s.duelPlayer2 })
                                    DuelOutcome.DRAW -> s.duelDraw
                                }
                                val accentColor = when (cmp.outcome) {
                                    DuelOutcome.WIN -> c.ok
                                    DuelOutcome.LOSS -> c.bad
                                    DuelOutcome.DRAW -> c.accentText
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .boltReveal(cmp.duelId)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(c.raised)
                                        .border(1.5.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = if (cmp.outcome == DuelOutcome.DRAW) winnerLabel else "🏆 $winnerLabel",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = accentColor,
                                        textAlign = TextAlign.Center
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Box(Modifier.height(22.dp), contentAlignment = Alignment.Center) {
                                                if (cmp.outcome == DuelOutcome.WIN) {
                                                    Icon(
                                                        VbIcons.Bolt,
                                                        contentDescription = s.duelWinnerIcon,
                                                        tint = c.accent,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                            Text(cmp.myResult.playerName.ifBlank { s.duelPlayer1 }, style = MaterialTheme.typography.labelLarge, color = c.dim)
                                            Text(
                                                "${cmp.myResult.correct}/${cmp.myResult.total}",
                                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = c.text
                                            )
                                            Text("${cmp.myResult.durationSec} ${s.unitSec}", style = MaterialTheme.typography.bodySmall, color = c.dim)
                                        }
                                        Text(
                                            "VS",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black, letterSpacing = 1.sp),
                                            color = c.accent
                                        )
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Box(Modifier.height(22.dp), contentAlignment = Alignment.Center) {
                                                if (cmp.outcome == DuelOutcome.LOSS) {
                                                    Icon(
                                                        VbIcons.Bolt,
                                                        contentDescription = s.duelWinnerIcon,
                                                        tint = c.accent,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                            Text(cmp.opponentResult.playerName.ifBlank { s.duelPlayer2 }, style = MaterialTheme.typography.labelLarge, color = c.dim)
                                            Text(
                                                "${cmp.opponentResult.correct}/${cmp.opponentResult.total}",
                                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = c.text
                                            )
                                            Text(
                                                if (cmp.opponentResult.durationSec > 0) "${cmp.opponentResult.durationSec} ${s.unitSec}" else "—",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = c.dim
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = c.line)
                            Text(
                                if (isCreator) s.duelSharePrompt else "${s.duelResultQr} (${s.duelSendToCreator}):",
                                style = MaterialTheme.typography.labelLarge,
                                color = c.dim
                            )
                            if (shareMatrix != null) {
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    QrCodeBox(matrix = shareMatrix, modifier = Modifier.fillMaxWidth(0.45f))
                                }
                            } else {
                                Text(s.duelQrEncodeError, style = MaterialTheme.typography.bodyMedium, color = c.bad)
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                VbButton(s.duelCopyCode, primary = true, onClick = { copyText(sharePayload, s.duelCodeCopied) })
                                if (shareMatrix != null) {
                                    VbButton("PNG kaydet", primary = false, onClick = {
                                        saveQrPng(sharePayload, if (isCreator) "boltfolio_duello.png" else "boltfolio_duello_sonuc.png")
                                    })
                                }
                                VbTextButton(s.duelNewBtn, onClick = { mode = DuelMode.SETUP })
                            }

                            if (isCreator) {
                                HorizontalDivider(color = c.line)
                                Text(s.duelCompare, style = MaterialTheme.typography.titleSmall, color = c.text)
                                OutlinedTextField(
                                    value = opponentCode,
                                    onValueChange = { opponentCode = it },
                                    label = { Text(s.duelOppCodeHint) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    VbButton(s.duelReadResultQr, primary = false, onClick = {
                                        val raw = pickQrPng()
                                        if (raw != null) opponentCode = raw else appState.showToast(s.duelQrReadFail)
                                    })
                                    VbButton("Panodan al", primary = false, onClick = {
                                        val raw = decodeQrFromClipboard()
                                        if (raw != null) opponentCode = raw else appState.showToast(s.duelNoClipResult)
                                    })
                                    VbButton(s.duelCompareBtn, primary = true, onClick = {
                                        val opp = WordDuel.decodeResult(opponentCode, expectedDuelId = ch.id)
                                        if (opp == null) {
                                            appState.showToast(s.duelInvalidResult)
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
