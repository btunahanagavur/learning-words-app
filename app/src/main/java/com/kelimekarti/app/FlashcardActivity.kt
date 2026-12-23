package com.kelimekarti.app

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.progressindicator.LinearProgressIndicator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class FlashcardActivity : AppCompatActivity() {

    private data class UndoRecord(
        val previous: WordEntry,
        val wasAgain: Boolean,
        val wasPractice: Boolean
    )

    private lateinit var db: VocabDbHelper
    private lateinit var speaker: Speaker

    private lateinit var tvProgress: TextView
    private lateinit var tvMode: TextView
    private lateinit var btnUndoCard: MaterialButton
    private lateinit var btnDirection: MaterialButton
    private lateinit var progressBar: LinearProgressIndicator
    private lateinit var tvPrompt: TextView
    private lateinit var btnSpeakFront: View
    private lateinit var tvMeta: TextView
    private lateinit var tvTapHint: TextView
    private lateinit var layoutAnswer: LinearLayout
    private lateinit var tvAnswer: TextView
    private lateinit var btnSpeakAnswer: View
    private lateinit var tvExtra: TextView
    private lateinit var tvExampleEn: TextView
    private lateinit var tvExampleTr: TextView
    private lateinit var tvNote: TextView
    private lateinit var btnShowAnswer: MaterialButton
    private lateinit var layoutSrsButtons: LinearLayout
    private lateinit var btnGradeAgain: MaterialButton
    private lateinit var btnGradeHard: MaterialButton
    private lateinit var btnGradeGood: MaterialButton
    private lateinit var btnGradeEasy: MaterialButton

    private val deck = mutableListOf<WordEntry>()
    private val undoStack = ArrayDeque<UndoRecord>()
    private var initialTotal = 0
    private var completedCount = 0
    private var sessionCorrect = 0
    private var sessionWrong = 0
    private var isRevealed = false
    private var isReverse = false
    private var isPracticeMode = false
    private var activeTag = ""
    private var deckModeLabel = ""
    private var reviewedAny = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_flashcard)

        db = VocabDbHelper.getInstance(this)
        speaker = Speaker(this)
        isReverse = Prefs.isFlashReverse(this)
        activeTag = savedInstanceState?.getString(STATE_TAG)
            ?: intent.getStringExtra(EXTRA_TAG).orEmpty()
        bindViews()

        if (savedInstanceState != null) {
            restoreState(savedInstanceState)
        } else {
            loadDeck()
        }
    }

    private fun bindViews() {
        tvProgress = findViewById(R.id.tvFlashProgress)
        tvMode = findViewById(R.id.tvFlashMode)
        btnUndoCard = findViewById(R.id.btnUndoCard)
        btnDirection = findViewById(R.id.btnDirection)
        progressBar = findViewById(R.id.progressFlash)
        tvPrompt = findViewById(R.id.tvFlashPrompt)
        btnSpeakFront = findViewById(R.id.btnFlashSpeakFront)
        tvMeta = findViewById(R.id.tvFlashMeta)
        tvTapHint = findViewById(R.id.tvTapHint)
        layoutAnswer = findViewById(R.id.layoutFlashAnswer)
        tvAnswer = findViewById(R.id.tvFlashAnswer)
        btnSpeakAnswer = findViewById(R.id.btnFlashSpeakAnswer)
        tvExtra = findViewById(R.id.tvFlashExtra)
        tvExampleEn = findViewById(R.id.tvFlashExampleEn)
        tvExampleTr = findViewById(R.id.tvFlashExampleTr)
        tvNote = findViewById(R.id.tvFlashNote)
        btnShowAnswer = findViewById(R.id.btnShowAnswer)
        layoutSrsButtons = findViewById(R.id.layoutSrsButtons)
        btnGradeAgain = findViewById(R.id.btnGradeAgain)
        btnGradeHard = findViewById(R.id.btnGradeHard)
        btnGradeGood = findViewById(R.id.btnGradeGood)
        btnGradeEasy = findViewById(R.id.btnGradeEasy)

        updateDirectionButton()
        updateUndoButton()

        findViewById<MaterialButton>(R.id.btnBackFlashcard).setOnClickListener { finish() }
        btnUndoCard.setOnClickListener { undoLastGrade() }

        btnDirection.setOnClickListener {
            isReverse = !isReverse
            Prefs.setFlashReverse(this, isReverse)
            updateDirectionButton()
            if (deck.isNotEmpty()) showCurrentCard(keepRevealed = isRevealed, autoSpeak = false)
        }

        findViewById<MaterialButton>(R.id.btnShuffle).setOnClickListener {
            if (deck.size > 1) {
                deck.shuffle()
                showCurrentCard(keepRevealed = false, autoSpeak = true)
                Toast.makeText(this, "Kartlar karıştırıldı", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<MaterialCardView>(R.id.cardFlash).setOnClickListener {
            if (!isRevealed) revealAnswer()
        }
        btnShowAnswer.setOnClickListener { revealAnswer() }

        btnSpeakFront.setOnClickListener {
            deck.firstOrNull()?.let { speaker.speak(it.word) }
        }
        btnSpeakAnswer.setOnClickListener {
            deck.firstOrNull()?.let { speaker.speak(it.word) }
        }
        tvExampleEn.setOnClickListener {
            deck.firstOrNull()?.exampleEn?.let { speaker.speak(it) }
        }

        btnGradeAgain.setOnClickListener { gradeCurrent(Srs.Grade.AGAIN) }
        btnGradeHard.setOnClickListener { gradeCurrent(Srs.Grade.HARD) }
        btnGradeGood.setOnClickListener { gradeCurrent(Srs.Grade.GOOD) }
        btnGradeEasy.setOnClickListener { gradeCurrent(Srs.Grade.EASY) }
    }

    private fun updateDirectionButton() {
        btnDirection.text = if (isReverse) "TR→EN" else "EN→TR"
    }

    private fun updateUndoButton() {
        btnUndoCard.visibility = if (undoStack.isNotEmpty()) View.VISIBLE else View.GONE
        btnUndoCard.isEnabled = undoStack.isNotEmpty()
    }

    private fun loadDeck() {
        lifecycleScope.launch {
            val tagPrefix = if (activeTag.isNotBlank()) "[$activeTag] " else ""
            val triple = withContext(Dispatchers.IO) {
                val due = db.getDueWords(tag = activeTag)
                when {
                    due.isNotEmpty() -> Triple(due.shuffled(), "${tagPrefix}Tekrar zamanı", false)
                    else -> {
                        val learning = db.getWords(FilterMode.LEARNING, tag = activeTag)
                        if (learning.isNotEmpty()) {
                            Triple(learning.shuffled(), "${tagPrefix}Pratik modu (SRS değişmez)", true)
                        } else {
                            val taggedAll = db.getWords(FilterMode.ALL, tag = activeTag)
                            if (taggedAll.isNotEmpty()) {
                                Triple(taggedAll.shuffled(), "${tagPrefix}Pratik modu (SRS değişmez)", true)
                            } else {
                                Triple(db.getAllWords().shuffled(), "Pratik modu (SRS değişmez)", true)
                            }
                        }
                    }
                }
            }

            val loaded = triple.first
            if (loaded.isEmpty()) {
                Toast.makeText(this@FlashcardActivity, "Çalışılacak kelime bulunamadı.", Toast.LENGTH_SHORT).show()
                finish()
                return@launch
            }

            deck.clear()
            undoStack.clear()
            deck.addAll(loaded)
            deckModeLabel = triple.second
            isPracticeMode = triple.third
            initialTotal = deck.size
            completedCount = 0
            sessionCorrect = 0
            sessionWrong = 0
            updateUndoButton()
            showCurrentCard(keepRevealed = false, autoSpeak = true)
        }
    }

    private fun restoreState(state: Bundle) {
        val ids = state.getLongArray(STATE_DECK_IDS)
        if (ids == null || ids.isEmpty()) {
            loadDeck()
            return
        }
        initialTotal = state.getInt(STATE_TOTAL, ids.size)
        completedCount = state.getInt(STATE_COMPLETED, 0)
        sessionCorrect = state.getInt(STATE_CORRECT, 0)
        sessionWrong = state.getInt(STATE_WRONG, 0)
        isRevealed = state.getBoolean(STATE_REVEALED, false)
        isPracticeMode = state.getBoolean(STATE_PRACTICE, false)
        deckModeLabel = state.getString(STATE_MODE_LABEL, "Tekrar zamanı")
        reviewedAny = state.getBoolean(STATE_REVIEWED_ANY, false)

        lifecycleScope.launch {
            val restored = withContext(Dispatchers.IO) {
                ids.toList().mapNotNull { db.getById(it) }
            }
            if (restored.isEmpty()) {
                loadDeck()
                return@launch
            }
            deck.clear()
            deck.addAll(restored)
            updateUndoButton()
            showCurrentCard(keepRevealed = isRevealed, autoSpeak = false)
        }
    }

    private fun showCurrentCard(keepRevealed: Boolean, autoSpeak: Boolean) {
        val item = deck.firstOrNull() ?: return
        isRevealed = keepRevealed

        tvProgress.text = "$completedCount / $initialTotal"
        tvMode.text = deckModeLabel
        progressBar.max = initialTotal.coerceAtLeast(1)
        progressBar.progress = completedCount.coerceAtMost(progressBar.max)

        val metaParts = buildList {
            if (!isReverse && item.phonetic.isNotBlank()) add(item.phonetic)
            if (item.partOfSpeech.isNotBlank()) add(item.partOfSpeech)
            if (item.level.isNotBlank()) add(item.level)
        }
        tvMeta.text = metaParts.joinToString("  •  ")
        tvMeta.visibility = if (metaParts.isNotEmpty()) View.VISIBLE else View.GONE

        if (isReverse) {
            tvPrompt.text = item.turkish
            btnSpeakFront.visibility = View.GONE
            tvAnswer.text = if (item.phonetic.isNotBlank()) "${item.word}\n${item.phonetic}" else item.word
            btnSpeakAnswer.visibility = View.VISIBLE
        } else {
            tvPrompt.text = item.word
            btnSpeakFront.visibility = View.VISIBLE
            tvAnswer.text = item.turkish
            btnSpeakAnswer.visibility = View.GONE
        }

        val extra = WordFormat.extra(item)
        tvExtra.text = extra
        tvExtra.visibility = if (extra.isNotEmpty()) View.VISIBLE else View.GONE

        val hasExample = item.exampleEn.isNotBlank()
        tvExampleEn.text = if (hasExample) "🔊 ${item.exampleEn}" else ""
        tvExampleEn.visibility = if (hasExample) View.VISIBLE else View.GONE
        tvExampleTr.text = item.exampleTr
        tvExampleTr.visibility = if (item.exampleTr.isNotBlank()) View.VISIBLE else View.GONE

        tvNote.text = if (item.note.isNotBlank()) "Not: ${item.note}" else ""
        tvNote.visibility = if (item.note.isNotBlank()) View.VISIBLE else View.GONE

        if (isPracticeMode) {
            btnGradeAgain.text = "${Srs.Grade.AGAIN.label}\nTekrar"
            btnGradeHard.text = "${Srs.Grade.HARD.label}\nPratik"
            btnGradeGood.text = "${Srs.Grade.GOOD.label}\nPratik"
            btnGradeEasy.text = "${Srs.Grade.EASY.label}\nPratik"
        } else {
            btnGradeAgain.text = "${Srs.Grade.AGAIN.label}\n${Srs.preview(item, Srs.Grade.AGAIN)}"
            btnGradeHard.text = "${Srs.Grade.HARD.label}\n${Srs.preview(item, Srs.Grade.HARD)}"
            btnGradeGood.text = "${Srs.Grade.GOOD.label}\n${Srs.preview(item, Srs.Grade.GOOD)}"
            btnGradeEasy.text = "${Srs.Grade.EASY.label}\n${Srs.preview(item, Srs.Grade.EASY)}"
        }

        if (keepRevealed) {
            tvTapHint.visibility = View.GONE
            layoutAnswer.visibility = View.VISIBLE
            btnShowAnswer.visibility = View.GONE
            layoutSrsButtons.visibility = View.VISIBLE
        } else {
            tvTapHint.visibility = View.VISIBLE
            layoutAnswer.visibility = View.GONE
            btnShowAnswer.visibility = View.VISIBLE
            layoutSrsButtons.visibility = View.GONE
        }

        if (autoSpeak && !isReverse && Prefs.isAutoSpeak(this)) {
            speaker.speak(item.word)
        }
    }

    private fun revealAnswer() {
        val item = deck.firstOrNull() ?: return
        isRevealed = true
        tvTapHint.visibility = View.GONE
        layoutAnswer.visibility = View.VISIBLE
        btnShowAnswer.visibility = View.GONE
        layoutSrsButtons.visibility = View.VISIBLE
        if (isReverse && Prefs.isAutoSpeak(this)) {
            speaker.speak(item.word)
        }
    }

    private fun gradeCurrent(grade: Srs.Grade) {
        if (deck.isEmpty()) return
        val current = deck.removeAt(0)
        reviewedAny = true
        val wasAgain = grade == Srs.Grade.AGAIN
        undoStack.addLast(UndoRecord(previous = current, wasAgain = wasAgain, wasPractice = isPracticeMode))

        if (wasAgain) {
            sessionWrong++
        } else {
            sessionCorrect++
            completedCount++
        }
        updateUndoButton()

        setGradeButtonsEnabled(false)
        lifecycleScope.launch {
            val nextEntry = withContext(Dispatchers.IO) {
                if (isPracticeMode) {
                    db.logPracticeReview(current.id, !wasAgain)
                    current
                } else {
                    db.applyReview(current, grade)
                }
            }
            setGradeButtonsEnabled(true)

            if (wasAgain) {
                val insertAt = minOf(3, deck.size)
                deck.add(insertAt, nextEntry)
            }

            if (deck.isEmpty()) {
                tvProgress.text = "$completedCount / $initialTotal"
                progressBar.progress = progressBar.max
                WordWidgetProvider.requestUpdate(this@FlashcardActivity)
                showFinishedDialog()
            } else {
                showCurrentCard(keepRevealed = false, autoSpeak = true)
            }
        }
    }

    private fun undoLastGrade() {
        val record = undoStack.removeLastOrNull() ?: return
        updateUndoButton()

        if (record.wasAgain) {
            sessionWrong = (sessionWrong - 1).coerceAtLeast(0)
            val requeuedIdx = deck.indexOfFirst { it.id == record.previous.id }
            if (requeuedIdx >= 0) deck.removeAt(requeuedIdx)
        } else {
            sessionCorrect = (sessionCorrect - 1).coerceAtLeast(0)
            completedCount = (completedCount - 1).coerceAtLeast(0)
        }

        deck.add(0, record.previous)
        setGradeButtonsEnabled(false)
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                db.restore(record.previous)
                db.deleteLatestReview(record.previous.id)
            }
            setGradeButtonsEnabled(true)
            WordWidgetProvider.requestUpdate(this@FlashcardActivity)
            showCurrentCard(keepRevealed = true, autoSpeak = false)
            Toast.makeText(this@FlashcardActivity, "Son kart geri alındı", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setGradeButtonsEnabled(enabled: Boolean) {
        btnGradeAgain.isEnabled = enabled
        btnGradeHard.isEnabled = enabled
        btnGradeGood.isEnabled = enabled
        btnGradeEasy.isEnabled = enabled
        btnUndoCard.isEnabled = enabled && undoStack.isNotEmpty()
    }

    private fun showFinishedDialog() {
        val totalAnswers = sessionCorrect + sessionWrong
        val accuracy = if (totalAnswers > 0) ((sessionCorrect * 100.0) / totalAnswers).roundToInt() else 0
        val modeNote = if (isPracticeMode) "\n(Pratik modu: SRS aralıkları değişmedi)" else ""
        MaterialAlertDialogBuilder(this)
            .setTitle("Harika!")
            .setMessage(
                "Bu turdaki $initialTotal kelimeyi tamamladın.\n\n" +
                    "Toplam cevap: $totalAnswers\n" +
                    "Başarı oranı: %$accuracy$modeNote"
            )
            .setCancelable(false)
            .setNegativeButton("Ana Sayfa") { _, _ -> finish() }
            .setPositiveButton("Tekrar Çalış") { _, _ -> loadDeck() }
            .show()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLongArray(STATE_DECK_IDS, deck.map { it.id }.toLongArray())
        outState.putInt(STATE_TOTAL, initialTotal)
        outState.putInt(STATE_COMPLETED, completedCount)
        outState.putInt(STATE_CORRECT, sessionCorrect)
        outState.putInt(STATE_WRONG, sessionWrong)
        outState.putBoolean(STATE_REVEALED, isRevealed)
        outState.putBoolean(STATE_PRACTICE, isPracticeMode)
        outState.putString(STATE_TAG, activeTag)
        outState.putString(STATE_MODE_LABEL, deckModeLabel)
        outState.putBoolean(STATE_REVIEWED_ANY, reviewedAny)
    }

    override fun onPause() {
        if (reviewedAny) {
            WordWidgetProvider.requestUpdate(this)
        }
        super.onPause()
    }

    override fun onDestroy() {
        speaker.shutdown()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_TAG = "extra_tag"
        private const val STATE_DECK_IDS = "deck_ids"
        private const val STATE_TOTAL = "total"
        private const val STATE_COMPLETED = "completed"
        private const val STATE_CORRECT = "correct"
        private const val STATE_WRONG = "wrong"
        private const val STATE_REVEALED = "revealed"
        private const val STATE_PRACTICE = "practice"
        private const val STATE_TAG = "tag"
        private const val STATE_MODE_LABEL = "mode_label"
        private const val STATE_REVIEWED_ANY = "reviewed_any"
    }
}
