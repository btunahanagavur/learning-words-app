package com.kelimekarti.app

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.progressindicator.LinearProgressIndicator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class QuizActivity : AppCompatActivity() {

    private enum class QuizMode { EN_TR, TR_EN, TYPING }

    private lateinit var db: VocabDbHelper
    private lateinit var speaker: Speaker

    private lateinit var chipGroupMode: ChipGroup
    private lateinit var tvProgress: TextView
    private lateinit var tvScore: TextView
    private lateinit var progressBar: LinearProgressIndicator
    private lateinit var tvPrompt: TextView
    private lateinit var tvMeta: TextView
    private lateinit var btnSpeak: View
    private lateinit var tvHint: TextView
    private lateinit var layoutChoices: LinearLayout
    private lateinit var choiceButtons: List<MaterialButton>
    private lateinit var layoutTyping: LinearLayout
    private lateinit var etTypingAnswer: EditText
    private lateinit var btnCheckTyping: MaterialButton
    private lateinit var layoutFeedback: LinearLayout
    private lateinit var tvFeedbackTitle: TextView
    private lateinit var tvFeedbackExample: TextView
    private lateinit var btnNext: MaterialButton

    private var allWords: List<WordEntry> = emptyList()
    private val questions = mutableListOf<WordEntry>()
    private var currentChoices: List<Long> = emptyList()
    private var currentIndex = 0
    private var correctCount = 0
    private var wrongCount = 0
    private var answered = false
    private var selectedChoiceIndex = -1
    private var lastTypedText = ""
    private var lastCorrect = false
    private var activeTag = ""
    private var mode = QuizMode.EN_TR
    private var suppressModeChange = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_quiz)

        db = VocabDbHelper.getInstance(this)
        speaker = Speaker(this)
        activeTag = savedInstanceState?.getString(STATE_TAG)
            ?: intent.getStringExtra(EXTRA_TAG).orEmpty()
        bindViews()

        if (savedInstanceState != null) {
            restoreState(savedInstanceState)
        } else {
            startQuiz()
        }
    }

    private fun bindViews() {
        val toolbar = findViewById<MaterialToolbar>(R.id.toolbarQuiz)
        if (activeTag.isNotBlank()) {
            toolbar.title = "${getString(R.string.quiz_title)} • $activeTag"
        }
        toolbar.setNavigationOnClickListener { finish() }

        chipGroupMode = findViewById(R.id.chipGroupQuizMode)
        tvProgress = findViewById(R.id.tvQuizProgress)
        tvScore = findViewById(R.id.tvQuizScore)
        progressBar = findViewById(R.id.progressQuiz)
        tvPrompt = findViewById(R.id.tvQuizPrompt)
        tvMeta = findViewById(R.id.tvQuizMeta)
        btnSpeak = findViewById(R.id.btnQuizSpeak)
        tvHint = findViewById(R.id.tvQuizHint)
        layoutChoices = findViewById(R.id.layoutChoices)
        choiceButtons = listOf(
            findViewById(R.id.btnChoice0),
            findViewById(R.id.btnChoice1),
            findViewById(R.id.btnChoice2),
            findViewById(R.id.btnChoice3)
        )
        layoutTyping = findViewById(R.id.layoutTyping)
        etTypingAnswer = findViewById(R.id.etTypingAnswer)
        btnCheckTyping = findViewById(R.id.btnCheckTyping)
        layoutFeedback = findViewById(R.id.layoutQuizFeedback)
        tvFeedbackTitle = findViewById(R.id.tvQuizFeedbackTitle)
        tvFeedbackExample = findViewById(R.id.tvQuizFeedbackExample)
        btnNext = findViewById(R.id.btnNextQuestion)

        chipGroupMode.setOnCheckedStateChangeListener { _, checkedIds ->
            if (suppressModeChange) return@setOnCheckedStateChangeListener
            val newMode = when (checkedIds.firstOrNull()) {
                R.id.chipModeTrEn -> QuizMode.TR_EN
                R.id.chipModeTyping -> QuizMode.TYPING
                else -> QuizMode.EN_TR
            }
            if (newMode != mode) {
                mode = newMode
                startQuiz()
            }
        }

        btnSpeak.setOnClickListener {
            questions.getOrNull(currentIndex)?.let { speaker.speak(it.word) }
        }

        choiceButtons.forEachIndexed { idx, btn ->
            btn.setOnClickListener { onChoiceSelected(idx) }
        }

        btnCheckTyping.setOnClickListener { checkTypingAnswer() }
        etTypingAnswer.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE && !answered) {
                checkTypingAnswer()
                true
            } else false
        }

        btnNext.setOnClickListener {
            currentIndex++
            if (currentIndex >= questions.size) {
                showSummary()
            } else {
                showQuestion(generateChoices = true)
            }
        }
    }

    private fun checkModeChip(targetMode: QuizMode) {
        val chipId = when (targetMode) {
            QuizMode.TR_EN -> R.id.chipModeTrEn
            QuizMode.TYPING -> R.id.chipModeTyping
            QuizMode.EN_TR -> R.id.chipModeEnTr
        }
        suppressModeChange = true
        chipGroupMode.check(chipId)
        suppressModeChange = false
    }

    private fun startQuiz() {
        lifecycleScope.launch {
            val (loaded, tagged) = withContext(Dispatchers.IO) {
                val all = db.getAllWords()
                val byTag = if (activeTag.isNotBlank()) {
                    all.filter { e -> e.tagList().any { it.equals(activeTag, ignoreCase = true) } }
                } else all
                all to byTag
            }
            if (loaded.isEmpty()) {
                Toast.makeText(this@QuizActivity, "Quiz için önce kelime eklemelisin.", Toast.LENGTH_SHORT).show()
                finish()
                return@launch
            }

            var source = tagged
            if (activeTag.isNotBlank() && mode != QuizMode.TYPING && tagged.size < 2) {
                Toast.makeText(
                    this@QuizActivity,
                    "\"$activeTag\" etiketinde yeterli kelime yok, tüm kelimelerden soruluyor.",
                    Toast.LENGTH_LONG
                ).show()
                source = loaded
            } else if (source.isEmpty()) {
                source = loaded
            }

            if (mode != QuizMode.TYPING && source.size < 2) {
                Toast.makeText(
                    this@QuizActivity,
                    "Çoktan seçmeli quiz için en az 2 kelime gerekli. Yazarak moduna geçildi.",
                    Toast.LENGTH_LONG
                ).show()
                mode = QuizMode.TYPING
                checkModeChip(mode)
            }

            allWords = loaded
            val now = System.currentTimeMillis()
            val prioritized = source.sortedWith(
                compareBy<WordEntry> { it.learned }
                    .thenBy { if (!it.learned && it.dueAt <= now) 0 else 1 }
            )
            val pool = prioritized.take(20).shuffled()
            questions.clear()
            questions.addAll((pool + prioritized.drop(20).shuffled()).take(MAX_QUESTIONS))

            currentIndex = 0
            correctCount = 0
            wrongCount = 0
            showQuestion(generateChoices = true)
        }
    }

    private fun restoreState(state: Bundle) {
        val qIds = state.getLongArray(STATE_QUESTION_IDS)
        if (qIds == null || qIds.isEmpty()) {
            startQuiz()
            return
        }
        mode = runCatching { QuizMode.valueOf(state.getString(STATE_MODE, QuizMode.EN_TR.name)) }
            .getOrDefault(QuizMode.EN_TR)
        checkModeChip(mode)

        currentIndex = state.getInt(STATE_INDEX, 0)
        correctCount = state.getInt(STATE_CORRECT, 0)
        wrongCount = state.getInt(STATE_WRONG, 0)
        val wasAnswered = state.getBoolean(STATE_ANSWERED, false)
        val savedSelectedIdx = state.getInt(STATE_SELECTED_CHOICE, -1)
        val savedTyped = state.getString(STATE_TYPED_TEXT, "")
        val savedLastCorrect = state.getBoolean(STATE_LAST_CORRECT, false)
        val savedChoices = state.getLongArray(STATE_CHOICES)?.toList().orEmpty()

        lifecycleScope.launch {
            val loaded = withContext(Dispatchers.IO) { db.getAllWords() }
            val byId = loaded.associateBy { it.id }
            val restoredQuestions = qIds.toList().mapNotNull { byId[it] }
            if (restoredQuestions.isEmpty()) {
                startQuiz()
                return@launch
            }
            allWords = loaded
            questions.clear()
            questions.addAll(restoredQuestions)
            if (currentIndex >= questions.size) currentIndex = questions.lastIndex
            currentChoices = savedChoices
            showQuestion(generateChoices = savedChoices.isEmpty())

            if (wasAnswered) {
                answered = true
                selectedChoiceIndex = savedSelectedIdx
                lastTypedText = savedTyped
                lastCorrect = savedLastCorrect
                renderRestoredAnswer()
            }
        }
    }

    private fun showQuestion(generateChoices: Boolean) {
        val target = questions.getOrNull(currentIndex) ?: return
        answered = false
        selectedChoiceIndex = -1
        lastTypedText = ""
        lastCorrect = false

        tvProgress.text = "Soru ${currentIndex + 1} / ${questions.size}"
        tvScore.text = "Doğru: $correctCount  •  Yanlış: $wrongCount"
        progressBar.max = questions.size
        progressBar.progress = currentIndex

        layoutFeedback.visibility = View.GONE
        btnNext.visibility = View.GONE
        btnNext.isEnabled = false
        tvHint.visibility = View.GONE

        when (mode) {
            QuizMode.EN_TR -> {
                tvPrompt.text = target.word
                tvMeta.text = WordFormat.meta(target)
                tvMeta.visibility = if (tvMeta.text.isNotEmpty()) View.VISIBLE else View.GONE
                btnSpeak.visibility = View.VISIBLE
                layoutChoices.visibility = View.VISIBLE
                layoutTyping.visibility = View.GONE
                setupChoices(target, generateChoices)
            }
            QuizMode.TR_EN -> {
                tvPrompt.text = target.turkish
                tvMeta.text = listOf(target.partOfSpeech, target.level).filter { it.isNotBlank() }.joinToString("  •  ")
                tvMeta.visibility = if (tvMeta.text.isNotEmpty()) View.VISIBLE else View.GONE
                btnSpeak.visibility = View.GONE
                layoutChoices.visibility = View.VISIBLE
                layoutTyping.visibility = View.GONE
                setupChoices(target, generateChoices)
            }
            QuizMode.TYPING -> {
                tvPrompt.text = target.turkish
                tvMeta.text = listOf(target.partOfSpeech, target.level).filter { it.isNotBlank() }.joinToString("  •  ")
                tvMeta.visibility = if (tvMeta.text.isNotEmpty()) View.VISIBLE else View.GONE
                btnSpeak.visibility = View.GONE
                tvHint.text = buildTypingHint(target.word)
                tvHint.visibility = View.VISIBLE
                layoutChoices.visibility = View.GONE
                layoutTyping.visibility = View.VISIBLE
                etTypingAnswer.setText("")
                etTypingAnswer.isEnabled = true
                btnCheckTyping.isEnabled = true
            }
        }
    }

    private fun setupChoices(target: WordEntry, generate: Boolean) {
        val byId = allWords.associateBy { it.id }
        val options = if (!generate && currentChoices.isNotEmpty()) {
            currentChoices.mapNotNull { byId[it] }
        } else {
            val distractors = allWords
                .filter { it.id != target.id }
                .distinctBy { if (mode == QuizMode.EN_TR) it.turkish.lowercase() else it.word.lowercase() }
                .shuffled()
                .take(3)
            (distractors + target).shuffled().also { list ->
                currentChoices = list.map { it.id }
            }
        }

        val defaultBg = ColorStateList.valueOf(getColor(R.color.bg_card))
        val defaultText = getColor(R.color.text_primary)
        val defaultStroke = ColorStateList.valueOf(getColor(R.color.divider_color))

        choiceButtons.forEachIndexed { idx, btn ->
            val opt = options.getOrNull(idx)
            if (opt == null) {
                btn.visibility = View.GONE
            } else {
                btn.visibility = View.VISIBLE
                btn.isEnabled = true
                btn.text = if (mode == QuizMode.EN_TR) opt.turkish else opt.word
                btn.backgroundTintList = defaultBg
                btn.setTextColor(defaultText)
                btn.strokeColor = defaultStroke
            }
        }
    }

    private fun applyChoiceFeedbackColors(targetId: Long, chosenIdx: Int, isCorrect: Boolean) {
        val correctIdx = currentChoices.indexOf(targetId)
        choiceButtons.forEachIndexed { idx, btn ->
            btn.isEnabled = false
            when {
                idx == correctIdx -> {
                    btn.backgroundTintList = ColorStateList.valueOf(getColor(R.color.success_bg))
                    btn.setTextColor(getColor(R.color.success_text))
                    btn.strokeColor = ColorStateList.valueOf(getColor(R.color.success_text))
                }
                idx == chosenIdx && !isCorrect -> {
                    btn.backgroundTintList = ColorStateList.valueOf(getColor(R.color.danger_bg))
                    btn.setTextColor(getColor(R.color.danger_text))
                    btn.strokeColor = ColorStateList.valueOf(getColor(R.color.danger_text))
                }
            }
        }
    }

    private fun renderRestoredAnswer() {
        val target = questions.getOrNull(currentIndex) ?: return
        if (mode == QuizMode.TYPING) {
            etTypingAnswer.setText(lastTypedText)
            etTypingAnswer.isEnabled = false
            btnCheckTyping.isEnabled = false
            showFeedbackUi(target, lastCorrect, "Doğru cevap: ${target.word}")
        } else {
            applyChoiceFeedbackColors(target.id, selectedChoiceIndex, lastCorrect)
            showFeedbackUi(target, lastCorrect, "${target.word} = ${target.turkish}")
        }
    }

    private fun onChoiceSelected(index: Int) {
        if (answered) return
        val target = questions.getOrNull(currentIndex) ?: return
        val selectedId = currentChoices.getOrNull(index) ?: return
        answered = true
        selectedChoiceIndex = index
        val isCorrect = selectedId == target.id
        lastCorrect = isCorrect

        applyChoiceFeedbackColors(target.id, index, isCorrect)
        recordAnswer(target, isCorrect, "${target.word} = ${target.turkish}")
    }

    private fun checkTypingAnswer() {
        if (answered) return
        val target = questions.getOrNull(currentIndex) ?: return
        val input = etTypingAnswer.text.toString().trim().replace(Regex("\\s+"), " ")
        if (input.isEmpty()) {
            Toast.makeText(this, "Bir cevap yaz.", Toast.LENGTH_SHORT).show()
            return
        }
        answered = true
        lastTypedText = input
        etTypingAnswer.isEnabled = false
        btnCheckTyping.isEnabled = false
        val expected = target.word.trim().replace(Regex("\\s+"), " ")
        val isCorrect = input.equals(expected, ignoreCase = true)
        lastCorrect = isCorrect
        recordAnswer(target, isCorrect, "Doğru cevap: ${target.word}")
    }

    private fun recordAnswer(target: WordEntry, isCorrect: Boolean, revealText: String) {
        if (isCorrect) correctCount++ else wrongCount++
        showFeedbackUi(target, isCorrect, revealText)

        lifecycleScope.launch(Dispatchers.IO) {
            db.logQuizAnswer(target.id, isCorrect)
        }
    }

    private fun showFeedbackUi(target: WordEntry, isCorrect: Boolean, revealText: String) {
        tvScore.text = "Doğru: $correctCount  •  Yanlış: $wrongCount"
        progressBar.progress = currentIndex + 1

        if (mode != QuizMode.EN_TR) btnSpeak.visibility = View.VISIBLE

        layoutFeedback.visibility = View.VISIBLE
        if (isCorrect) {
            tvFeedbackTitle.setTextColor(getColor(R.color.success_text))
            tvFeedbackTitle.text = "Doğru ✓  $revealText"
        } else {
            tvFeedbackTitle.setTextColor(getColor(R.color.danger_text))
            tvFeedbackTitle.text = "Yanlış ✗  $revealText"
        }
        val example = listOf(target.exampleEn, target.exampleTr).filter { it.isNotBlank() }.joinToString("\n")
        tvFeedbackExample.text = example
        tvFeedbackExample.visibility = if (example.isNotEmpty()) View.VISIBLE else View.GONE

        btnNext.visibility = View.VISIBLE
        btnNext.isEnabled = true
        btnNext.text = if (currentIndex == questions.lastIndex) "Sonucu Gör" else "Sonraki →"
    }

    private fun buildTypingHint(word: String): String {
        val trimmed = word.trim()
        val lettersOnly = trimmed.count { it.isLetter() }
        val chars = trimmed.toCharArray()
        val masked = buildString {
            chars.forEachIndexed { i, ch ->
                when {
                    !ch.isLetter() -> append(ch)
                    i == 0 || (chars.size > 3 && i == chars.lastIndex) -> append(ch)
                    else -> append('_')
                }
                if (i != chars.lastIndex) append(' ')
            }
        }
        return "İpucu: $masked ($lettersOnly harf)"
    }

    private fun showSummary() {
        val total = correctCount + wrongCount
        val accuracy = if (total > 0) ((correctCount * 100.0) / total).roundToInt() else 0
        MaterialAlertDialogBuilder(this)
            .setTitle("Quiz Bitti!")
            .setMessage(
                "Doğru: $correctCount / $total\n" +
                    "Yanlış: $wrongCount\n" +
                    "Başarı oranı: %$accuracy"
            )
            .setCancelable(false)
            .setNegativeButton("Ana Sayfa") { _, _ -> finish() }
            .setPositiveButton("Yeni Quiz") { _, _ -> startQuiz() }
            .show()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLongArray(STATE_QUESTION_IDS, questions.map { it.id }.toLongArray())
        outState.putLongArray(STATE_CHOICES, currentChoices.toLongArray())
        outState.putString(STATE_MODE, mode.name)
        outState.putString(STATE_TAG, activeTag)
        outState.putInt(STATE_INDEX, currentIndex)
        outState.putInt(STATE_CORRECT, correctCount)
        outState.putInt(STATE_WRONG, wrongCount)
        outState.putBoolean(STATE_ANSWERED, answered)
        outState.putInt(STATE_SELECTED_CHOICE, selectedChoiceIndex)
        outState.putString(STATE_TYPED_TEXT, if (answered) lastTypedText else etTypingAnswer.text.toString())
        outState.putBoolean(STATE_LAST_CORRECT, lastCorrect)
    }

    override fun onDestroy() {
        speaker.shutdown()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_TAG = "extra_tag"
        private const val MAX_QUESTIONS = 10
        private const val STATE_QUESTION_IDS = "quiz_q_ids"
        private const val STATE_CHOICES = "quiz_choices"
        private const val STATE_MODE = "quiz_mode"
        private const val STATE_TAG = "quiz_tag"
        private const val STATE_INDEX = "quiz_index"
        private const val STATE_CORRECT = "quiz_correct"
        private const val STATE_WRONG = "quiz_wrong"
        private const val STATE_ANSWERED = "quiz_answered"
        private const val STATE_SELECTED_CHOICE = "quiz_selected_choice"
        private const val STATE_TYPED_TEXT = "quiz_typed_text"
        private const val STATE_LAST_CORRECT = "quiz_last_correct"
    }
}
