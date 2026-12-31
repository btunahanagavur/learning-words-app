package com.vocabolt.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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
import com.vocabolt.ui.VocaIosHost
import com.vocabolt.ui.components.VbChoicePill
import com.vocabolt.ui.components.VbPrimaryButton
import com.vocabolt.ui.components.VbSecondaryButton
import com.vocabolt.ui.components.VbSectionCard
import com.vocabolt.ui.components.VbTextButton
import com.vocabolt.ui.theme.VocaTheme
import kotlinx.coroutines.launch

private enum class IosDuelMode { SETUP, PLAY, SUMMARY }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordDuelSheet(
    host: VocaIosHost,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = VocaTheme.colors
    val s = VocaTheme.strings
    val scope = rememberCoroutineScope()
    val packs by host.packSummaries.collectAsState()

    var mode by remember { mutableStateOf(IosDuelMode.SETUP) }
    var setupTab by remember { mutableStateOf(0) }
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

    fun startPlaying(ch: DuelChallenge) {
        activeChallenge = ch
        currentQ = 0
        startedAtMs = nowMillis()
        pickedOption = null
        correctCount = 0
        wrongIndices = emptyList()
        myResult = null
        comparison = null
        opponentCode = ""
        mode = IosDuelMode.PLAY
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            VbTextButton("← Geri", onClick = onBack)
            Spacer(Modifier.weight(1f))
            Text(s.duelTitle, style = MaterialTheme.typography.titleMedium, color = c.text)
        }
        Text(s.duelSubtitle, style = MaterialTheme.typography.bodySmall, color = c.dim)

        when (mode) {
            IosDuelMode.SETUP -> {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VbChoicePill(s.duelCreate, selected = setupTab == 0, onClick = { setupTab = 0 })
                    VbChoicePill(s.duelJoin, selected = setupTab == 1, onClick = { setupTab = 1 })
                }
                OutlinedTextField(
                    value = playerName,
                    onValueChange = { playerName = it.take(24) },
                    label = { Text("Adın (isteğe bağlı)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (setupTab == 0) {
                    VbSectionCard {
                        Text("Kaynak", style = MaterialTheme.typography.labelLarge, color = c.dim)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            VbChoicePill("Defterim", selected = selectedPackId == null, onClick = { selectedPackId = null })
                            VbChoicePill(s.duelSourceDict, selected = selectedPackId == -1L, onClick = { selectedPackId = -1L })
                            packs.filter { it.totalCount >= WordDuel.MIN_QUESTIONS }.forEach { ps ->
                                VbChoicePill("${ps.pack.name} (${ps.totalCount})", selected = selectedPackId == ps.pack.id, onClick = { selectedPackId = ps.pack.id })
                            }
                        }
                        if (selectedPackId == -1L) {
                            Text("Zorluk", style = MaterialTheme.typography.labelLarge, color = c.dim)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                        VbPrimaryButton(
                            text = "Düelloyu başlat (10 soru)",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                scope.launch {
                                    val pid = selectedPackId
                                    val (title, pairs) = when (pid) {
                                        null -> "Defter Düellosu" to host.getAllWordsOnce().map { it.word to it.turkish }
                                        -1L -> "Sözlük · ${difficulty.label}" to host.randomDuelWords(difficulty, limit = 40)
                                        else -> {
                                            val name = packs.firstOrNull { it.pack.id == pid }?.pack?.name ?: "Paket Düellosu"
                                            name to host.getPackWordsOnce(pid).map { it.word to it.meaning }
                                        }
                                    }
                                    val traps = HashMap<String, String>()
                                    for ((w, _) in pairs.take(40)) {
                                        val hint = host.lookupTrapHint(w)
                                        if (!hint.isNullOrBlank()) traps[w] = hint
                                    }
                                    val duel = WordDuel.createFromWords(
                                        entries = pairs,
                                        title = title,
                                        creatorName = playerName,
                                        questionCount = WordDuel.DEFAULT_QUESTIONS,
                                        trapProvider = { traps[it] }
                                    )
                                    if (duel == null) host.showToast("Düello için en az 4 farklı kelime gerekiyor.") else startPlaying(duel)
                                }
                            }
                        )
                    }
                } else {
                    VbSectionCard {
                        OutlinedTextField(
                            value = joinCode,
                            onValueChange = { joinCode = it },
                            label = { Text("VBD1|... düello kodu") },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            VbSecondaryButton("Kamera ile tara", onClick = {
                                host.scanQrWithCamera(targetPackId = null) { raw -> joinCode = raw }
                            })
                            VbPrimaryButton("Düelloya başla", onClick = {
                                val parsed = WordDuel.decodeChallenge(joinCode)
                                if (parsed == null) host.showToast("Geçersiz düello kodu.") else startPlaying(parsed)
                            })
                        }
                    }
                }
            }

            IosDuelMode.PLAY -> {
                val ch = activeChallenge
                val q = ch?.questions?.getOrNull(currentQ)
                if (ch != null && q != null) {
                    VbSectionCard {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("${ch.title} · ${currentQ + 1}/${ch.questions.size}", color = c.accentText, style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.weight(1f))
                            Text("Doğru: $correctCount", color = c.ok, style = MaterialTheme.typography.labelLarge)
                        }
                        Text(q.word, style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold), color = c.text)
                        q.options.forEach { opt ->
                            val isCorrect = opt == q.answer
                            val isPicked = pickedOption == opt
                            val bg = when {
                                pickedOption == null -> c.raised
                                isCorrect -> c.ok.copy(alpha = 0.22f)
                                isPicked -> c.bad.copy(alpha = 0.22f)
                                else -> c.raised.copy(alpha = 0.5f)
                            }
                            Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(bg).padding(horizontal = 10.dp, vertical = 4.dp)) {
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
                            VbPrimaryButton(
                                text = if (currentQ + 1 < ch.questions.size) "Sonraki soru" else "Sonucu gör",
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
                                        mode = IosDuelMode.SUMMARY
                                    }
                                }
                            )
                        }
                    }
                }
            }

            IosDuelMode.SUMMARY -> {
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
                    VbSectionCard {
                        Text("${res.correct}/${res.total} doğru · ${res.durationSec} sn", style = MaterialTheme.typography.titleLarge, color = c.text)
                        comparison?.let { cmp ->
                            val winnerLabel = when (cmp.outcome) {
                                DuelOutcome.WIN -> s.duelWinnerBanner.replace("{name}", cmp.myResult.playerName.ifBlank { "1. Oyuncu" })
                                DuelOutcome.LOSS -> s.duelWinnerBanner.replace("{name}", cmp.opponentResult.playerName.ifBlank { "2. Oyuncu" })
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
                                        Text(cmp.myResult.playerName.ifBlank { "1. Oyuncu" }, style = MaterialTheme.typography.labelLarge, color = c.dim)
                                        Text("${cmp.myResult.correct}/${cmp.myResult.total}", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = c.text)
                                        Text("${cmp.myResult.durationSec} sn", style = MaterialTheme.typography.bodySmall, color = c.dim)
                                    }
                                    Text("VS", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black, letterSpacing = 1.sp), color = c.accent)
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(cmp.opponentResult.playerName.ifBlank { "2. Oyuncu" }, style = MaterialTheme.typography.labelLarge, color = c.dim)
                                        Text("${cmp.opponentResult.correct}/${cmp.opponentResult.total}", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = c.text)
                                        Text(if (cmp.opponentResult.durationSec > 0) "${cmp.opponentResult.durationSec} sn" else "—", style = MaterialTheme.typography.bodySmall, color = c.dim)
                                    }
                                }
                            }
                        }
                        if (matrix != null) {
                            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                                val quiet = 4
                                Canvas(modifier = Modifier.fillMaxWidth(0.75f).aspectRatio(1f).background(Color.White)) {
                                    val total = matrix.size + quiet * 2
                                    val cell = size.width / total.toFloat()
                                    drawRect(Color.White)
                                    for (y in 0 until matrix.size) {
                                        for (x in 0 until matrix.size) {
                                            if (matrix.get(x, y)) {
                                                drawRect(
                                                    color = Color.Black,
                                                    topLeft = Offset((x + quiet) * cell, (y + quiet) * cell),
                                                    size = Size(cell + 0.35f, cell + 0.35f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            VbPrimaryButton("Kodu kopyala", onClick = { host.copyToClipboard(sharePayload); host.showToast("Düello kodu kopyalandı.") })
                            VbTextButton("Yeni düello", onClick = { mode = IosDuelMode.SETUP })
                        }
                        if (isCreator) {
                            HorizontalDivider(color = c.line)
                            OutlinedTextField(
                                value = opponentCode,
                                onValueChange = { opponentCode = it },
                                label = { Text("Rakibin VBDR1|... sonuç kodu") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                VbSecondaryButton("Kamera ile tara", onClick = {
                                    host.scanQrWithCamera(targetPackId = null) { raw -> opponentCode = raw }
                                })
                                VbPrimaryButton("Karşılaştır", onClick = {
                                    val opp = WordDuel.decodeResult(opponentCode, expectedDuelId = ch.id)
                                    if (opp == null) host.showToast("Geçersiz sonuç kodu.") else comparison = WordDuel.compare(res, opp)
                                })
                            }
                        }
                    }
                }
            }
        }
    }
}
