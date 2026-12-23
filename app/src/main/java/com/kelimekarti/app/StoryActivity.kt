package com.kelimekarti.app

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import java.util.regex.Pattern

class StoryActivity : AppCompatActivity() {

    private lateinit var db: VocabDbHelper
    private lateinit var speaker: Speaker

    private lateinit var cardNoKey: MaterialCardView
    private lateinit var chipGroupSource: ChipGroup
    private lateinit var chipGroupLevel: ChipGroup
    private lateinit var btnGenerate: MaterialButton
    private lateinit var layoutLoading: LinearLayout
    private lateinit var layoutError: MaterialCardView
    private lateinit var tvError: TextView
    private lateinit var cardResult: MaterialCardView
    private lateinit var tvTitle: TextView
    private lateinit var btnSpeak: MaterialButton
    private lateinit var chipGroupWords: ChipGroup
    private lateinit var tvStoryEn: TextView
    private lateinit var btnToggleTr: MaterialButton
    private lateinit var tvStoryTr: TextView

    private var activeTag = ""
    private var currentTitle = ""
    private var currentStoryEn = ""
    private var currentStoryTr = ""
    private var targetWordIds = longArrayOf()
    private var targetEntries: List<WordEntry> = emptyList()
    private var showTr = false
    private var isSpeakingUi = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_story)

        db = VocabDbHelper.getInstance(this)
        speaker = Speaker(this)
        activeTag = savedInstanceState?.getString(STATE_TAG)
            ?: intent.getStringExtra(EXTRA_TAG).orEmpty()

        bindViews()
        updateNoKeyBanner()

        if (savedInstanceState != null) {
            restoreState(savedInstanceState)
        }
    }

    private fun bindViews() {
        val toolbar = findViewById<MaterialToolbar>(R.id.toolbarStory)
        if (activeTag.isNotBlank()) {
            toolbar.title = "${getString(R.string.story_title)} • $activeTag"
        }
        toolbar.setNavigationOnClickListener { finish() }

        cardNoKey = findViewById(R.id.cardStoryNoKey)
        chipGroupSource = findViewById(R.id.chipGroupStorySource)
        chipGroupLevel = findViewById(R.id.chipGroupStoryLevel)
        btnGenerate = findViewById(R.id.btnGenerateStory)
        layoutLoading = findViewById(R.id.layoutStoryLoading)
        layoutError = findViewById(R.id.layoutStoryError)
        tvError = findViewById(R.id.tvStoryError)
        cardResult = findViewById(R.id.cardStoryResult)
        tvTitle = findViewById(R.id.tvStoryTitle)
        btnSpeak = findViewById(R.id.btnStorySpeak)
        chipGroupWords = findViewById(R.id.chipGroupStoryWords)
        tvStoryEn = findViewById(R.id.tvStoryEn)
        btnToggleTr = findViewById(R.id.btnToggleStoryTr)
        tvStoryTr = findViewById(R.id.tvStoryTr)

        findViewById<MaterialButton>(R.id.btnStoryOpenSettings).setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_OPEN_SETTINGS, true)
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            })
            finish()
        }

        btnGenerate.setOnClickListener { generate() }
        findViewById<MaterialButton>(R.id.btnStoryRetry).setOnClickListener { generate() }

        btnSpeak.setOnClickListener {
            if (isSpeakingUi || speaker.isSpeaking()) {
                speaker.stop()
                isSpeakingUi = false
                btnSpeak.text = "🔊 Dinle"
            } else if (currentStoryEn.isNotBlank()) {
                speaker.speak(currentStoryEn)
                isSpeakingUi = true
                btnSpeak.text = "⏹ Durdur"
            }
        }

        btnToggleTr.setOnClickListener {
            showTr = !showTr
            updateTrVisibility()
        }
    }

    override fun onResume() {
        super.onResume()
        updateNoKeyBanner()
    }

    private fun updateNoKeyBanner() {
        val hasKey = Prefs.getApiKey(this).isNotBlank()
        cardNoKey.visibility = if (hasKey) View.GONE else View.VISIBLE
        btnGenerate.isEnabled = hasKey
    }

    private fun selectedLevel(): String = when (chipGroupLevel.checkedChipId) {
        R.id.chipLevelA2 -> "A2"
        R.id.chipLevelB2 -> "B2"
        R.id.chipLevelC1 -> "C1"
        else -> "B1"
    }

    private fun generate() {
        val apiKey = Prefs.getApiKey(this)
        if (apiKey.isBlank()) {
            updateNoKeyBanner()
            return
        }
        val model = Prefs.getModel(this)
        val level = selectedLevel()
        val sourceId = chipGroupSource.checkedChipId

        layoutLoading.visibility = View.VISIBLE
        layoutError.visibility = View.GONE
        cardResult.visibility = View.GONE
        btnGenerate.isEnabled = false
        speaker.stop()
        isSpeakingUi = false
        btnSpeak.text = "🔊 Dinle"

        lifecycleScope.launch {
            try {
                val chosen = withContext(Dispatchers.IO) {
                    val primary = when (sourceId) {
                        R.id.chipSourceLearning -> db.getWords(FilterMode.LEARNING, tag = activeTag)
                        R.id.chipSourceRandom -> db.getWords(FilterMode.ALL, tag = activeTag)
                        else -> db.getDueWords(tag = activeTag)
                    }
                    val fallbackPool = when {
                        primary.size >= 2 -> primary
                        else -> {
                            val taggedAll = db.getWords(FilterMode.ALL, tag = activeTag)
                            if (taggedAll.size >= 2) taggedAll else db.getAllWords()
                        }
                    }
                    fallbackPool.shuffled().take(MAX_STORY_WORDS)
                }

                if (chosen.size < 2) {
                    throw GeminiTranslator.TranslationException("Hikâye üretmek için defterinde en az 2 kelime olmalı.")
                }

                val result = runInterruptible(Dispatchers.IO) {
                    GeminiTranslator.generateStory(chosen, level, apiKey, model)
                }

                targetEntries = chosen
                targetWordIds = chosen.map { it.id }.toLongArray()
                currentTitle = result.title
                currentStoryEn = result.storyEn
                currentStoryTr = result.storyTr
                showTr = false
                renderStory()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                layoutLoading.visibility = View.GONE
                layoutError.visibility = View.VISIBLE
                tvError.text = e.message ?: "Hikâye üretilemedi."
            } finally {
                btnGenerate.isEnabled = Prefs.getApiKey(this@StoryActivity).isNotBlank()
            }
        }
    }

    private fun restoreState(state: Bundle) {
        val story = state.getString(STATE_STORY_EN).orEmpty()
        if (story.isBlank()) return
        currentTitle = state.getString(STATE_TITLE, "Mini Hikâye")
        currentStoryEn = story
        currentStoryTr = state.getString(STATE_STORY_TR, "")
        showTr = state.getBoolean(STATE_SHOW_TR, false)
        targetWordIds = state.getLongArray(STATE_WORD_IDS) ?: longArrayOf()

        lifecycleScope.launch {
            targetEntries = withContext(Dispatchers.IO) {
                targetWordIds.toList().mapNotNull { db.getById(it) }
            }
            renderStory()
        }
    }

    private fun renderStory() {
        layoutLoading.visibility = View.GONE
        layoutError.visibility = View.GONE
        cardResult.visibility = View.VISIBLE

        tvTitle.text = currentTitle
        tvStoryEn.text = highlightWords(currentStoryEn, targetEntries.map { it.word })
        tvStoryTr.text = currentStoryTr
        updateTrVisibility()

        chipGroupWords.removeAllViews()
        for (entry in targetEntries) {
            val chip = Chip(this).apply {
                text = "🔊 ${entry.word}"
                isCheckable = false
                setOnClickListener {
                    speaker.speak(entry.word)
                    Toast.makeText(this@StoryActivity, "${entry.word}: ${entry.turkish}", Toast.LENGTH_SHORT).show()
                }
            }
            chipGroupWords.addView(chip)
        }
    }

    private fun updateTrVisibility() {
        tvStoryTr.visibility = if (showTr && currentStoryTr.isNotBlank()) View.VISIBLE else View.GONE
        btnToggleTr.visibility = if (currentStoryTr.isNotBlank()) View.VISIBLE else View.GONE
        btnToggleTr.text = if (showTr) "Türkçe Çeviriyi Gizle" else "Türkçe Çeviriyi Göster"
    }

    private fun highlightWords(text: String, words: List<String>): CharSequence {
        if (words.isEmpty()) return text
        val spannable = SpannableString(text)
        val color = getColor(R.color.accent_primary)
        for (raw in words) {
            val w = raw.trim()
            if (w.length < 2) continue
            val regex = "\\b${Pattern.quote(w)}(?:s|es|ed|ing|d)?\\b"
            val matcher = Pattern.compile(regex, Pattern.CASE_INSENSITIVE).matcher(text)
            while (matcher.find()) {
                spannable.setSpan(
                    StyleSpan(Typeface.BOLD),
                    matcher.start(),
                    matcher.end(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                spannable.setSpan(
                    ForegroundColorSpan(color),
                    matcher.start(),
                    matcher.end(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }
        return spannable
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_TAG, activeTag)
        outState.putString(STATE_TITLE, currentTitle)
        outState.putString(STATE_STORY_EN, currentStoryEn)
        outState.putString(STATE_STORY_TR, currentStoryTr)
        outState.putBoolean(STATE_SHOW_TR, showTr)
        outState.putLongArray(STATE_WORD_IDS, targetWordIds)
    }

    override fun onDestroy() {
        speaker.shutdown()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_TAG = "extra_tag"
        private const val MAX_STORY_WORDS = 7
        private const val STATE_TAG = "story_tag"
        private const val STATE_TITLE = "story_title"
        private const val STATE_STORY_EN = "story_en"
        private const val STATE_STORY_TR = "story_tr"
        private const val STATE_SHOW_TR = "story_show_tr"
        private const val STATE_WORD_IDS = "story_word_ids"
    }
}
