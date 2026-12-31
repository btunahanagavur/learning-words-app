package com.snapword.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snapword.app.data.local.OfflineDictionary
import com.snapword.app.data.repository.PackRepository
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.classroom.QrEncoder
import com.snapword.app.domain.duel.DuelChallenge
import com.snapword.app.domain.duel.DuelComparison
import com.snapword.app.domain.duel.DuelDifficulty
import com.snapword.app.domain.duel.DuelOutcome
import com.snapword.app.domain.duel.DuelResult
import com.snapword.app.domain.duel.WordDuel
import com.snapword.app.platform.nowMillis
import com.snapword.app.ui.components.AndroidQrScanner
import com.snapword.app.ui.components.QrCodeBox
import com.snapword.app.ui.components.SnapCard
import com.snapword.app.ui.components.VbButton
import com.snapword.app.ui.components.VbChoicePill
import com.snapword.app.ui.components.VbIcons
import com.snapword.app.ui.components.VbTextButton
import com.snapword.app.ui.components.boltReveal
import com.snapword.app.ui.theme.SnapTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class AndroidDuelMode { SETUP, INVITE, PLAY, SUMMARY }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordDuelScreen(
    repository: WordRepository,
    packRepository: PackRepository,
    offlineDictionary: OfflineDictionary,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val c = SnapTheme.colors
    val s = SnapTheme.strings
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val packs by remember { packRepository.observePackSummaries() }.collectAsState(initial = emptyList())

    var mode by remember { mutableStateOf(AndroidDuelMode.SETUP) }
    var setupTab by remember { mutableIntStateOf(0) }
    var playerName by remember { mutableStateOf("") }
    var selectedPackId by remember { mutableStateOf<Long?>(null) } // null=Defterim, -1L=Sözlükten rastgele
    var difficulty by remember { mutableStateOf(DuelDifficulty.MEDIUM) }
    var joinCode by remember { mutableStateOf("") }
    var opponentCode by remember { mutableStateOf("") }
    var scanTargetIsResult by remember { mutableStateOf(false) }

    var activeChallenge by remember { mutableStateOf<DuelChallenge?>(null) }
    var currentQ by remember { mutableIntStateOf(0) }
    var startedAtMs by remember { mutableLongStateOf(0L) }
    var pickedOption by remember { mutableStateOf<String?>(null) }
    var correctCount by remember { mutableIntStateOf(0) }
    var wrongIndices by remember { mutableStateOf<List<Int>>(emptyList()) }
    var myResult by remember { mutableStateOf<DuelResult?>(null) }
    var comparison by remember { mutableStateOf<DuelComparison?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val decoded = withContext(Dispatchers.IO) { AndroidQrScanner.decodeQrFromUri(context, uri) }
            if (decoded == null) {
                onShowMessage(s.duelQrNotFound)
            } else if (scanTargetIsResult) {
                opponentCode = decoded
            } else {
                joinCode = decoded
            }
        }
    }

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
        mode = AndroidDuelMode.PLAY
    }

    fun createDuel(onReady: (DuelChallenge) -> Unit) {
        scope.launch {
            val pid = selectedPackId
            val (title, pairs) = when (pid) {
                null -> s.duelNotebookTitle to repository.getAllWordsOnce().map { it.word to it.turkish }
                -1L -> "${s.duelDictPrefix} · ${difficulty.label}" to offlineDictionary.randomDuelWords(difficulty, limit = 40)
                else -> {
                    val name = packs.firstOrNull { it.pack.id == pid }?.pack?.name ?: s.duelPackTitle
                    name to packRepository.getPackWordsOnce(pid).map { it.word to it.meaning }
                }
            }
            val traps = withContext(Dispatchers.IO) {
                buildMap<String, String> {
                    for ((w, _) in pairs) {
                        val link = offlineDictionary.lookupTrLink(w)
                        if (link != null && link.isTrap && link.lookalike.isNotBlank()) put(w, link.lookalike)
                    }
                }
            }
            val duel = WordDuel.createFromWords(
                entries = pairs,
                title = title,
                creatorName = playerName,
                questionCount = WordDuel.DEFAULT_QUESTIONS,
                trapProvider = { traps[it] }
            )
            if (duel == null) {
                onShowMessage(s.duelMinWords)
            } else {
                onReady(duel)
            }
        }
    }

    fun copyText(text: String, msg: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Boltfolio Duel", text))
        onShowMessage(msg)
    }

    fun launchCameraScan(forResult: Boolean) {
        scanTargetIsResult = forResult
        AndroidQrScanner.scanQrCode(
            context = context,
            onResult = { raw ->
                if (forResult) opponentCode = raw else joinCode = raw
            },
            onUnavailable = { onShowMessage(it) }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            VbTextButton(s.actionBackArrow, onClick = onBack)
            Spacer(Modifier.weight(1f))
            Text(s.duelTitle, style = MaterialTheme.typography.titleLarge, color = c.text)
        }
        Text(s.duelSubtitle, style = MaterialTheme.typography.bodyMedium, color = c.dim)

        when (mode) {
            AndroidDuelMode.SETUP -> {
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
                    SnapCard(contentPadding = PaddingValues(18.dp)) {
                        Text(s.duelSourceLabel, style = MaterialTheme.typography.labelLarge, color = c.dim)
                        Spacer(Modifier.height(6.dp))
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
                            Spacer(Modifier.height(10.dp))
                            Text("Zorluk seviyesi", style = MaterialTheme.typography.labelLarge, color = c.dim)
                            Spacer(Modifier.height(6.dp))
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
                        Spacer(Modifier.height(14.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            VbButton(
                                text = s.duelCreateQrBtn,
                                primary = true,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    createDuel { duel ->
                                        activeChallenge = duel
                                        mode = AndroidDuelMode.INVITE
                                    }
                                }
                            )
                            VbButton(
                                text = s.duelPlayFirstBtn,
                                primary = false,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { createDuel { duel -> startPlaying(duel) } }
                            )
                        }
                    }
                } else {
                    SnapCard(contentPadding = PaddingValues(18.dp)) {
                        OutlinedTextField(
                            value = joinCode,
                            onValueChange = { joinCode = it },
                            label = { Text(s.duelCodeHint) },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            VbButton("QR tara", primary = false, onClick = { launchCameraScan(forResult = false) })
                            VbButton("Galeriden QR", primary = false, onClick = {
                                scanTargetIsResult = false
                                imagePicker.launch("image/*")
                            })
                            VbButton(s.duelBeginBtn, primary = true, onClick = {
                                val parsed = WordDuel.decodeChallenge(joinCode)
                                if (parsed == null) onShowMessage(s.duelInvalidCode) else startPlaying(parsed)
                            })
                        }
                    }
                }
            }

            AndroidDuelMode.INVITE -> {
                val ch = activeChallenge
                if (ch != null) {
                    val invitePayload = remember(ch) { WordDuel.encodeChallenge(ch) }
                    val matrix = remember(invitePayload) { runCatching { QrEncoder.encode(invitePayload) }.getOrNull() }
                    SnapCard(contentPadding = PaddingValues(20.dp)) {
                        Text(s.duelInviteTitle, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = c.text)
                        Spacer(Modifier.height(4.dp))
                        Text(s.duelInviteDesc, style = MaterialTheme.typography.bodySmall, color = c.dim)
                        Spacer(Modifier.height(6.dp))
                        Text("${ch.title} · ${ch.questions.size}", style = MaterialTheme.typography.labelLarge, color = c.accentText)
                        Spacer(Modifier.height(12.dp))
                        if (matrix != null) {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                QrCodeBox(matrix = matrix, modifier = Modifier.fillMaxWidth(0.84f))
                            }
                        } else {
                            Text(s.duelQrEncodeError, style = MaterialTheme.typography.bodyMedium, color = c.bad)
                        }
                        Spacer(Modifier.height(12.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            VbButton(s.duelPlayNowBtn, primary = true, onClick = { startPlaying(ch) })
                            VbButton(s.duelCopyCode, primary = false, onClick = { copyText(invitePayload, s.duelCodeCopied) })
                            VbTextButton(s.duelNewBtn, onClick = { mode = AndroidDuelMode.SETUP })
                        }
                    }
                }
            }

            AndroidDuelMode.PLAY -> {
                val ch = activeChallenge
                val q = ch?.questions?.getOrNull(currentQ)
                if (ch != null && q != null) {
                    SnapCard(contentPadding = PaddingValues(20.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("${ch.title} · ${currentQ + 1}/${ch.questions.size}", style = MaterialTheme.typography.labelLarge, color = c.accentText)
                            Spacer(Modifier.weight(1f))
                            Text(s.duelCorrectCount.replace("{count}", correctCount.toString()), style = MaterialTheme.typography.labelLarge, color = c.ok)
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(q.word, style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold), color = c.text)
                        Spacer(Modifier.height(12.dp))
                        q.options.forEach { opt ->
                            val isCorrect = opt == q.answer
                            val isPicked = pickedOption == opt
                            val bg = when {
                                pickedOption == null -> c.raised
                                isCorrect -> c.ok.copy(alpha = 0.22f)
                                isPicked -> c.bad.copy(alpha = 0.22f)
                                else -> c.raised.copy(alpha = 0.5f)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(bg)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                VbTextButton(
                                    text = opt,
                                    onClick = {
                                        if (pickedOption != null) return@VbTextButton
                                        pickedOption = opt
                                        if (isCorrect) correctCount++ else wrongIndices = wrongIndices + currentQ
                                    }
                                )
                            }
                        }
                        if (pickedOption != null) {
                            Spacer(Modifier.height(10.dp))
                            VbButton(
                                text = if (currentQ + 1 < ch.questions.size) s.duelNextQ else s.duelSeeResult,
                                primary = true,
                                modifier = Modifier.fillMaxWidth(),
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
                                        mode = AndroidDuelMode.SUMMARY
                                    }
                                }
                            )
                        }
                    }
                }
            }

            AndroidDuelMode.SUMMARY -> {
                val ch = activeChallenge
                val res = myResult
                if (ch != null && res != null) {
                    val isCreator = ch.creatorCorrect == null
                    val sharePayload = if (isCreator) {
                        WordDuel.encodeChallenge(
                            ch.copy(
                                creatorName = playerName.ifBlank { ch.creatorName },
                                creatorCorrect = res.correct,
                                creatorDurationSec = res.durationSec
                            )
                        )
                    } else {
                        WordDuel.encodeResult(res)
                    }
                    val matrix = remember(sharePayload) { runCatching { QrEncoder.encode(sharePayload) }.getOrNull() }

                    SnapCard(contentPadding = PaddingValues(20.dp)) {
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
                            Spacer(Modifier.height(10.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .boltReveal(cmp.duelId)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(c.raised)
                                    .border(1.5.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                    .padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                                androidx.compose.material3.Icon(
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
                                                androidx.compose.material3.Icon(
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
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = c.line)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            if (isCreator) s.duelSharePrompt else s.duelResultQr,
                            style = MaterialTheme.typography.labelLarge,
                            color = c.dim
                        )
                        if (matrix != null) {
                            Spacer(Modifier.height(8.dp))
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                QrCodeBox(matrix = matrix, modifier = Modifier.fillMaxWidth(0.82f))
                            }
                        } else {
                            Spacer(Modifier.height(8.dp))
                            Text(s.duelQrEncodeError, style = MaterialTheme.typography.bodyMedium, color = c.bad)
                        }
                        Spacer(Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            VbButton(s.duelCopyCode, primary = true, onClick = { copyText(sharePayload, s.duelCodeCopied) })
                            VbTextButton(s.duelNewBtn, onClick = { mode = AndroidDuelMode.SETUP })
                        }
                        if (isCreator) {
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = c.line)
                            Spacer(Modifier.height(10.dp))
                            Text(s.duelCompare, style = MaterialTheme.typography.titleSmall, color = c.text)
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = opponentCode,
                                onValueChange = { opponentCode = it },
                                label = { Text(s.duelOppCodeHint) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                VbButton(s.duelScanResultQr, primary = false, onClick = { launchCameraScan(forResult = true) })
                                VbButton("Galeriden", primary = false, onClick = {
                                    scanTargetIsResult = true
                                    imagePicker.launch("image/*")
                                })
                                VbButton(s.duelCompareBtn, primary = true, onClick = {
                                    val opp = WordDuel.decodeResult(opponentCode, expectedDuelId = ch.id)
                                    if (opp == null) onShowMessage(s.duelInvalidResult) else comparison = WordDuel.compare(res, opp)
                                })
                            }
                        }
                    }
                }
            }
        }
    }
}
