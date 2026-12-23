package com.kelimekarti.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext

class ProcessTextActivity : AppCompatActivity() {

    private lateinit var db: VocabDbHelper
    private lateinit var speaker: Speaker

    private lateinit var tvPopupWord: TextView
    private lateinit var tvPopupMeta: TextView
    private lateinit var tvSavedBadge: TextView
    private lateinit var layoutLoading: LinearLayout
    private lateinit var layoutResult: LinearLayout
    private lateinit var layoutError: LinearLayout
    private lateinit var tvPopupTurkish: TextView
    private lateinit var tvPopupExtra: TextView
    private lateinit var tvExampleLabel: TextView
    private lateinit var tvPopupExampleEn: TextView
    private lateinit var tvPopupExampleTr: TextView
    private lateinit var tvLocalHint: TextView
    private lateinit var tvErrorMessage: TextView
    private lateinit var btnUndoSave: MaterialButton
    private lateinit var btnRefresh: MaterialButton
    private lateinit var btnOpenSettings: MaterialButton

    private var currentWord: String = ""
    /** Ekranda gösterilen sonuç */
    private var shownEntry: WordEntry? = null
    /** Sonucun kaynağı ("Gemini AI", "Ücretsiz Sözlük" vb.) */
    private var sourceLabel: String = ""
    /** Bu popup oturumunda yapılan kayıt (Geri Al için). null = henüz kaydedilmedi. */
    private var saveResult: UpsertResult? = null
    private var job: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_process_text)

        db = VocabDbHelper.getInstance(this)
        speaker = Speaker(this)
        bindViews()

        currentWord = GeminiTranslator.sanitizeInput(extractSelectedText(intent))
        if (currentWord.isEmpty()) {
            Toast.makeText(this, "Seçili metin bulunamadı", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        tvPopupWord.text = currentWord

        // Ekran döndürme vb. sonrası yeniden çeviri yapma / sayacı tekrar artırma
        val restoredSource = savedInstanceState?.getString(STATE_SOURCE_LABEL, "").orEmpty()
        val restoredId = savedInstanceState?.getLong(STATE_SAVED_ID, -1L) ?: -1L
        if (restoredId > 0) {
            val entry = db.getById(restoredId)
            if (entry != null) {
                val wasExisting = savedInstanceState?.getBoolean(STATE_WAS_EXISTING, true) ?: true
                saveResult = UpsertResult(restoredId, entry.lookupCount, wasExisting, null)
                sourceLabel = restoredSource
                showResult(entry, fromLocal = false, customHint = restoredSource.takeIf { it.isNotBlank() && it != "Gemini AI" })
                return
            }
        }
        val restoredUnsaved = savedInstanceState?.let { restoreUnsavedEntry(it) }
        if (restoredUnsaved != null) {
            sourceLabel = restoredSource
            showResult(restoredUnsaved, fromLocal = false, customHint = restoredSource.takeIf { it.isNotBlank() && it != "Gemini AI" })
            return
        }
        startLookup(forceRemote = false)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val newWord = GeminiTranslator.sanitizeInput(extractSelectedText(intent))
        if (newWord.isEmpty()) {
            Toast.makeText(this, "Seçili metin bulunamadı", Toast.LENGTH_SHORT).show()
            return
        }
        job?.cancel()
        currentWord = newWord
        shownEntry = null
        saveResult = null
        sourceLabel = ""
        tvPopupWord.text = currentWord
        startLookup(forceRemote = false)
    }

    private fun bindViews() {
        tvPopupWord = findViewById(R.id.tvPopupWord)
        tvPopupMeta = findViewById(R.id.tvPopupMeta)
        tvSavedBadge = findViewById(R.id.tvSavedBadge)
        layoutLoading = findViewById(R.id.layoutLoading)
        layoutResult = findViewById(R.id.layoutResult)
        layoutError = findViewById(R.id.layoutError)
        tvPopupTurkish = findViewById(R.id.tvPopupTurkish)
        tvPopupExtra = findViewById(R.id.tvPopupExtra)
        tvExampleLabel = findViewById(R.id.tvExampleLabel)
        tvPopupExampleEn = findViewById(R.id.tvPopupExampleEn)
        tvPopupExampleTr = findViewById(R.id.tvPopupExampleTr)
        tvLocalHint = findViewById(R.id.tvLocalHint)
        tvErrorMessage = findViewById(R.id.tvErrorMessage)
        btnUndoSave = findViewById(R.id.btnUndoSave)
        btnRefresh = findViewById(R.id.btnRefresh)
        btnOpenSettings = findViewById(R.id.btnOpenSettingsFromPopup)

        findViewById<View>(R.id.popupBackdrop).setOnClickListener { finish() }
        findViewById<View>(R.id.popupCard).setOnClickListener { /* açık kalsın */ }
        findViewById<MaterialButton>(R.id.btnClosePopup).setOnClickListener { finish() }
        findViewById<View>(R.id.btnSpeak).setOnClickListener {
            speaker.speak(shownEntry?.word ?: currentWord)
        }
        tvPopupExampleEn.setOnClickListener { shownEntry?.exampleEn?.let { speaker.speak(it) } }
        btnUndoSave.setOnClickListener { onUndoOrSave() }
        btnRefresh.setOnClickListener { startLookup(forceRemote = true) }
        findViewById<MaterialButton>(R.id.btnRetry).setOnClickListener { startLookup(forceRemote = false) }
        btnOpenSettings.setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_OPEN_SETTINGS, true)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            })
            finish()
        }
    }

    private fun extractSelectedText(intent: Intent?): String {
        if (intent == null) return ""
        return when (intent.action) {
            Intent.ACTION_PROCESS_TEXT ->
                intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString().orEmpty()
            Intent.ACTION_SEND ->
                intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString().orEmpty()
            else ->
                intent.getStringExtra(EXTRA_WORD).orEmpty()
        }
    }

    /**
     * 1) Kelime defterde varsa anında yerelden göster (internet/kota gerekmez).
     * 2) Yoksa ya da "Yenile" dendiyse TranslationEngine (Gemini AI veya Ücretsiz Sözlük) çağır.
     */
    private fun startLookup(forceRemote: Boolean) {
        job?.cancel()
        val hadShownEntry = shownEntry != null
        showLoading(keepPrevious = forceRemote && hadShownEntry)
        val autoSave = Prefs.isAutoSave(this)
        val apiKey = Prefs.getApiKey(this)
        val model = Prefs.getModel(this)

        job = lifecycleScope.launch {
            try {
                if (!forceRemote) {
                    val local = withContext(Dispatchers.IO) { db.findByWord(currentWord) }
                    if (local != null) {
                        val result = if (autoSave && saveResult == null) {
                            withContext(Dispatchers.IO) { db.registerLookup(local.id) }
                        } else saveResult
                        saveResult = result ?: saveResult
                        val fresh = withContext(Dispatchers.IO) { db.getById(local.id) } ?: local
                        sourceLabel = ""
                        showResult(fresh, fromLocal = true)
                        return@launch
                    }
                }

                val output = runInterruptible(Dispatchers.IO) {
                    TranslationEngine.translate(currentWord, apiKey, model)
                }
                val translated = output.entry
                sourceLabel = output.sourceLabel
                val sourceHint = if (output.usedFreeMode) {
                    "Kaynak: ${output.sourceLabel}"
                } else null

                val previousResult = saveResult
                if (forceRemote && previousResult != null) {
                    val existing = withContext(Dispatchers.IO) {
                        db.findByWord(translated.word) ?: db.getById(previousResult.id)
                    }
                    if (existing != null) {
                        val updated = existing.copy(
                            phonetic = translated.phonetic.ifBlank { existing.phonetic },
                            partOfSpeech = translated.partOfSpeech.ifBlank { existing.partOfSpeech },
                            turkish = translated.turkish,
                            exampleEn = translated.exampleEn.ifBlank { existing.exampleEn },
                            exampleTr = translated.exampleTr.ifBlank { existing.exampleTr },
                            synonyms = translated.synonyms.ifBlank { existing.synonyms },
                            antonyms = translated.antonyms.ifBlank { existing.antonyms },
                            level = translated.level.ifBlank { existing.level }
                        )
                        withContext(Dispatchers.IO) { db.updateWordContent(updated) }
                        WordWidgetProvider.requestUpdate(this@ProcessTextActivity)
                        showResult(updated, fromLocal = false, customHint = sourceHint)
                        return@launch
                    }
                }

                if (autoSave || previousResult != null) {
                    val saved = withContext(Dispatchers.IO) { db.upsertWord(translated, overwriteContent = forceRemote) }
                    if (saveResult == null) saveResult = saved
                    val fresh = withContext(Dispatchers.IO) { db.getById(saved.id) } ?: translated
                    WordWidgetProvider.requestUpdate(this@ProcessTextActivity)
                    showResult(fresh, fromLocal = false, customHint = sourceHint)
                } else {
                    showResult(translated, fromLocal = false, customHint = sourceHint)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: GeminiTranslator.TranslationException) {
                handleError(e.message ?: "Bir hata oluştu.", e.isConfigError, keepExisting = forceRemote && hadShownEntry)
            } catch (e: Exception) {
                handleError(e.localizedMessage ?: "Bir hata oluştu.", false, keepExisting = forceRemote && hadShownEntry)
            }
        }
    }

    private fun handleError(message: String, isConfigError: Boolean, keepExisting: Boolean) {
        if (keepExisting && shownEntry != null) {
            layoutLoading.visibility = View.GONE
            layoutError.visibility = View.GONE
            layoutResult.visibility = View.VISIBLE
            btnRefresh.isEnabled = true
            Toast.makeText(this, "Yenilenemedi: $message", Toast.LENGTH_LONG).show()
            return
        }
        showError(message, isConfigError)
    }

    private fun onUndoOrSave() {
        val result = saveResult
        val entry = shownEntry ?: return
        if (result == null) {
            lifecycleScope.launch {
                val saved = withContext(Dispatchers.IO) { db.upsertWord(entry) }
                saveResult = saved
                val fresh = withContext(Dispatchers.IO) { db.getById(saved.id) } ?: entry
                WordWidgetProvider.requestUpdate(this@ProcessTextActivity)
                showResult(fresh, fromLocal = false, customHint = sourceLabel.takeIf { it.isNotBlank() && it != "Gemini AI" }?.let { "Kaynak: $it" })
                Toast.makeText(this@ProcessTextActivity, "Kaydedildi", Toast.LENGTH_SHORT).show()
            }
            return
        }
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                val prev = result.previous
                if (!result.wasExisting) {
                    db.deleteWord(result.id)
                } else if (prev != null) {
                    db.restore(prev)
                }
            }
            WordWidgetProvider.requestUpdate(this@ProcessTextActivity)
            Toast.makeText(
                this@ProcessTextActivity,
                if (result.wasExisting) "Değişiklik geri alındı" else "Kayıt silindi",
                Toast.LENGTH_SHORT
            ).show()
            finish()
        }
    }

    private fun showLoading(keepPrevious: Boolean) {
        layoutLoading.visibility = View.VISIBLE
        layoutError.visibility = View.GONE
        if (keepPrevious) {
            btnRefresh.isEnabled = false
        } else {
            layoutResult.visibility = View.GONE
            tvSavedBadge.visibility = View.GONE
            tvPopupMeta.visibility = View.GONE
        }
    }

    private fun showResult(entry: WordEntry, fromLocal: Boolean, customHint: String? = null) {
        if (isFinishing || isDestroyed) return
        val firstShow = shownEntry == null
        shownEntry = entry
        btnRefresh.isEnabled = true
        layoutLoading.visibility = View.GONE
        layoutError.visibility = View.GONE
        layoutResult.visibility = View.VISIBLE

        tvPopupWord.text = entry.word
        val meta = WordFormat.meta(entry)
        tvPopupMeta.text = meta
        tvPopupMeta.visibility = if (meta.isNotEmpty()) View.VISIBLE else View.GONE

        val extra = WordFormat.extra(entry)
        tvPopupExtra.text = extra
        tvPopupExtra.visibility = if (extra.isNotEmpty()) View.VISIBLE else View.GONE

        tvPopupTurkish.text = entry.turkish
        tvPopupExampleEn.text = entry.exampleEn
        tvPopupExampleTr.text = entry.exampleTr
        val hasExample = entry.exampleEn.isNotBlank()
        tvExampleLabel.visibility = if (hasExample) View.VISIBLE else View.GONE
        tvPopupExampleEn.visibility = if (hasExample) View.VISIBLE else View.GONE
        tvPopupExampleTr.visibility = if (entry.exampleTr.isNotBlank()) View.VISIBLE else View.GONE

        when {
            fromLocal -> {
                tvLocalHint.text = "Defterindeki kayıt gösteriliyor (internetsiz). Güncel çeviri için Yenile'ye dokun."
                tvLocalHint.visibility = View.VISIBLE
            }
            !customHint.isNullOrBlank() -> {
                tvLocalHint.text = customHint
                tvLocalHint.visibility = View.VISIBLE
            }
            else -> tvLocalHint.visibility = View.GONE
        }
        btnRefresh.visibility = View.VISIBLE

        val result = saveResult
        if (result != null) {
            tvSavedBadge.text = if (result.wasExisting) "Kayıtlı (${entry.lookupCount}x)" else "Kaydedildi ✓"
            tvSavedBadge.visibility = View.VISIBLE
            btnUndoSave.isEnabled = true
            btnUndoSave.text = "Geri Al"
            btnUndoSave.setTextColor(getColor(R.color.danger_text))
            btnUndoSave.visibility = if (result.previous != null || !result.wasExisting) View.VISIBLE else View.GONE
        } else {
            tvSavedBadge.visibility = View.GONE
            btnUndoSave.text = if (entry.id > 0) "Zaten kayıtlı" else "Kaydet"
            btnUndoSave.isEnabled = entry.id <= 0
            btnUndoSave.setTextColor(getColor(R.color.accent_primary))
            btnUndoSave.visibility = View.VISIBLE
        }

        if (firstShow && Prefs.isAutoSpeak(this)) speaker.speak(entry.word)
    }

    private fun showError(message: String, isConfigError: Boolean) {
        if (isFinishing || isDestroyed) return
        btnRefresh.isEnabled = true
        layoutLoading.visibility = View.GONE
        layoutResult.visibility = View.GONE
        layoutError.visibility = View.VISIBLE
        tvErrorMessage.text = message
        btnOpenSettings.visibility = if (isConfigError) View.VISIBLE else View.GONE
    }

    private fun restoreUnsavedEntry(state: Bundle): WordEntry? {
        val word = state.getString(STATE_UNSAVED_WORD) ?: return null
        val turkish = state.getString(STATE_UNSAVED_TURKISH) ?: return null
        return WordEntry(
            id = state.getLong(STATE_UNSAVED_ID, 0L),
            word = word,
            phonetic = state.getString(STATE_UNSAVED_PHONETIC, ""),
            partOfSpeech = state.getString(STATE_UNSAVED_POS, ""),
            turkish = turkish,
            exampleEn = state.getString(STATE_UNSAVED_EX_EN, ""),
            exampleTr = state.getString(STATE_UNSAVED_EX_TR, ""),
            synonyms = state.getString(STATE_UNSAVED_SYN, ""),
            antonyms = state.getString(STATE_UNSAVED_ANT, ""),
            level = state.getString(STATE_UNSAVED_LEVEL, ""),
            tags = state.getString(STATE_UNSAVED_TAGS, "")
        )
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_SOURCE_LABEL, sourceLabel)
        val saved = saveResult
        if (saved != null) {
            outState.putLong(STATE_SAVED_ID, saved.id)
            outState.putBoolean(STATE_WAS_EXISTING, saved.wasExisting)
        } else {
            shownEntry?.let { e ->
                outState.putLong(STATE_UNSAVED_ID, e.id)
                outState.putString(STATE_UNSAVED_WORD, e.word)
                outState.putString(STATE_UNSAVED_PHONETIC, e.phonetic)
                outState.putString(STATE_UNSAVED_POS, e.partOfSpeech)
                outState.putString(STATE_UNSAVED_TURKISH, e.turkish)
                outState.putString(STATE_UNSAVED_EX_EN, e.exampleEn)
                outState.putString(STATE_UNSAVED_EX_TR, e.exampleTr)
                outState.putString(STATE_UNSAVED_SYN, e.synonyms)
                outState.putString(STATE_UNSAVED_ANT, e.antonyms)
                outState.putString(STATE_UNSAVED_LEVEL, e.level)
                outState.putString(STATE_UNSAVED_TAGS, e.tags)
            }
        }
    }

    override fun onDestroy() {
        speaker.shutdown()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_WORD = "extra_word"
        private const val STATE_SAVED_ID = "state_saved_id"
        private const val STATE_WAS_EXISTING = "state_was_existing"
        private const val STATE_SOURCE_LABEL = "state_source_label"
        private const val STATE_UNSAVED_ID = "state_unsaved_id"
        private const val STATE_UNSAVED_WORD = "state_unsaved_word"
        private const val STATE_UNSAVED_PHONETIC = "state_unsaved_phonetic"
        private const val STATE_UNSAVED_POS = "state_unsaved_pos"
        private const val STATE_UNSAVED_TURKISH = "state_unsaved_turkish"
        private const val STATE_UNSAVED_EX_EN = "state_unsaved_ex_en"
        private const val STATE_UNSAVED_EX_TR = "state_unsaved_ex_tr"
        private const val STATE_UNSAVED_SYN = "state_unsaved_syn"
        private const val STATE_UNSAVED_ANT = "state_unsaved_ant"
        private const val STATE_UNSAVED_LEVEL = "state_unsaved_level"
        private const val STATE_UNSAVED_TAGS = "state_unsaved_tags"
    }
}
