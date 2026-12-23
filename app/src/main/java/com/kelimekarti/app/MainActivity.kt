package com.kelimekarti.app

import android.Manifest
import android.app.TimePickerDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var db: VocabDbHelper
    private lateinit var speaker: Speaker
    private lateinit var adapter: WordAdapter

    private lateinit var toolbar: MaterialToolbar
    private lateinit var bannerApiKey: LinearLayout
    private lateinit var tvDueTitle: TextView
    private lateinit var tvStats: TextView
    private lateinit var etSearch: EditText
    private lateinit var btnTagFilter: MaterialButton
    private lateinit var btnSort: MaterialButton
    private lateinit var chipGroupFilter: ChipGroup
    private lateinit var rvWords: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var fabAdd: ExtendedFloatingActionButton

    private var currentFilter = FilterMode.ALL
    private var currentQuery = ""
    private var currentSort = SortMode.RECENT
    private var currentTag = ""
    private var searchJob: Job? = null
    private var pendingReminderSwitch: MaterialSwitch? = null

    private var activeEditDialog: AlertDialog? = null
    private var activeEditExistingId: Long = -1L
    private var activeEditViews: EditDialogViews? = null
    private var activeSettingsDialog: AlertDialog? = null
    private var activeSettingsViews: SettingsDialogViews? = null

    private data class EditDialogViews(
        val etWord: EditText,
        val etTurkish: EditText,
        val etPhonetic: EditText,
        val etPos: EditText,
        val etLevel: EditText,
        val etExampleEn: EditText,
        val etExampleTr: EditText,
        val etSynonyms: EditText,
        val etAntonyms: EditText,
        val etNote: EditText,
        val etTags: EditText
    )

    private data class SettingsDialogViews(
        val etApiKey: EditText,
        val etModel: EditText,
        val swAutoSave: MaterialSwitch,
        val swAutoSpeak: MaterialSwitch,
        val swReminder: MaterialSwitch,
        val chipGroupRate: ChipGroup,
        val chipGroupTheme: ChipGroup,
        var selectedHour: Int
    )

    private val createJsonBackup = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) exportToUri(uri, ExportFormat.JSON) }

    private val createCsvBackup = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> if (uri != null) exportToUri(uri, ExportFormat.CSV) }

    private val createAnkiBackup = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri -> if (uri != null) exportToUri(uri, ExportFormat.ANKI) }

    private val openJsonBackup = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) handleImportUri(uri) }

    private val requestNotifPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            pendingReminderSwitch?.isChecked = false
            Toast.makeText(this, "Bildirim izni verilmediği için hatırlatma kapatıldı.", Toast.LENGTH_LONG).show()
        }
        pendingReminderSwitch = null
    }

    private enum class ExportFormat { JSON, CSV, ANKI }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        db = VocabDbHelper.getInstance(this)
        speaker = Speaker(this)
        currentSort = Prefs.getSortMode(this)
        currentTag = savedInstanceState?.getString(STATE_CURRENT_TAG).orEmpty()

        bindViews()
        updateTagButton()
        setupList()
        setupListeners()
        handleOpenSettingsIntent(intent)
        restoreOpenDialogs(savedInstanceState)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOpenSettingsIntent(intent)
    }

    private fun handleOpenSettingsIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_OPEN_SETTINGS, false) == true) {
            intent.removeExtra(EXTRA_OPEN_SETTINGS)
            showSettingsDialog()
        }
    }

    private fun bindViews() {
        toolbar = findViewById(R.id.toolbar)
        bannerApiKey = findViewById(R.id.bannerApiKey)
        tvDueTitle = findViewById(R.id.tvDueTitle)
        tvStats = findViewById(R.id.tvStats)
        etSearch = findViewById(R.id.etSearch)
        btnTagFilter = findViewById(R.id.btnTagFilter)
        btnSort = findViewById(R.id.btnSort)
        chipGroupFilter = findViewById(R.id.chipGroupFilter)
        rvWords = findViewById(R.id.rvWords)
        tvEmpty = findViewById(R.id.tvEmpty)
        fabAdd = findViewById(R.id.fabAdd)
    }

    private fun setupList() {
        adapter = WordAdapter(
            onToggleLearned = { entry, isLearned ->
                lifecycleScope.launch {
                    withContext(Dispatchers.IO) { db.setLearned(entry.id, isLearned) }
                    WordWidgetProvider.requestUpdate(this@MainActivity)
                    refreshList()
                }
            },
            onClick = { entry -> showEditWordDialog(entry) },
            onLongClick = { entry, anchor -> showWordMenu(entry, anchor) },
            onSpeak = { entry -> speaker.speak(entry.word) }
        )

        rvWords.layoutManager = LinearLayoutManager(this)
        rvWords.adapter = adapter

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = getColor(R.color.danger_text)
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 14f, resources.displayMetrics)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cornerPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 16f, resources.displayMetrics)
        val marginBottomPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 10f, resources.displayMetrics)
        val textPadPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 22f, resources.displayMetrics)

        val swipeCallback = object : ItemTouchHelper.SimpleCallback(
            0,
            ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
        ) {
            override fun onMove(
                rv: RecyclerView,
                vh: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ) = false

            override fun onSwiped(vh: RecyclerView.ViewHolder, direction: Int) {
                val pos = vh.bindingAdapterPosition
                val entry = adapter.itemAt(pos) ?: return
                deleteWithUndo(entry)
            }

            override fun onChildDraw(
                c: Canvas,
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                dX: Float,
                dY: Float,
                actionState: Int,
                isCurrentlyActive: Boolean
            ) {
                if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE && dX != 0f) {
                    val itemView = viewHolder.itemView
                    val top = itemView.top.toFloat()
                    val bottom = itemView.bottom.toFloat() - marginBottomPx
                    val rect = if (dX > 0) {
                        RectF(itemView.left.toFloat(), top, itemView.left + dX, bottom)
                    } else {
                        RectF(itemView.right + dX, top, itemView.right.toFloat(), bottom)
                    }
                    c.drawRoundRect(rect, cornerPx, cornerPx, bgPaint)

                    val label = "Sil"
                    val textWidth = textPaint.measureText(label)
                    val baseline = (top + bottom) / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
                    val textX = if (dX > 0) {
                        itemView.left + textPadPx
                    } else {
                        itemView.right - textPadPx - textWidth
                    }
                    if (kotlin.math.abs(dX) > textWidth + textPadPx * 1.5f) {
                        c.drawText(label, textX, baseline, textPaint)
                    }
                }
                super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
            }
        }
        ItemTouchHelper(swipeCallback).attachToRecyclerView(rvWords)
    }

    private fun setupListeners() {
        toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_quiz -> {
                    openQuiz()
                    true
                }
                R.id.action_stats -> {
                    startActivity(Intent(this, StatsActivity::class.java))
                    true
                }
                R.id.action_story -> {
                    startActivity(Intent(this, StoryActivity::class.java).apply {
                        if (currentTag.isNotBlank()) putExtra(StoryActivity.EXTRA_TAG, currentTag)
                    })
                    true
                }
                R.id.action_backup -> {
                    showBackupDialog()
                    true
                }
                R.id.action_settings -> {
                    showSettingsDialog()
                    true
                }
                else -> false
            }
        }

        bannerApiKey.setOnClickListener { showSettingsDialog() }
        findViewById<View>(R.id.btnDismissBanner).setOnClickListener {
            Prefs.setFreeBannerDismissed(this, true)
            bannerApiKey.visibility = View.GONE
        }

        findViewById<MaterialButton>(R.id.btnFlashcards).setOnClickListener {
            lifecycleScope.launch {
                val stats = withContext(Dispatchers.IO) { db.getStats() }
                if (stats.total == 0) {
                    Toast.makeText(this@MainActivity, "Önce birkaç kelime eklemelisin.", Toast.LENGTH_SHORT).show()
                } else {
                    startActivity(Intent(this@MainActivity, FlashcardActivity::class.java).apply {
                        if (currentTag.isNotBlank()) putExtra(FlashcardActivity.EXTRA_TAG, currentTag)
                    })
                }
            }
        }

        btnTagFilter.setOnClickListener { showTagFilterDialog() }
        btnSort.setOnClickListener { showSortDialog() }
        fabAdd.setOnClickListener { showAddWordDialog() }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                currentQuery = s?.toString().orEmpty()
                searchJob?.cancel()
                searchJob = lifecycleScope.launch {
                    delay(180)
                    refreshList()
                }
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        chipGroupFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            currentFilter = when (checkedIds.firstOrNull()) {
                R.id.chipDue -> FilterMode.DUE
                R.id.chipLearning -> FilterMode.LEARNING
                R.id.chipLearned -> FilterMode.LEARNED
                else -> FilterMode.ALL
            }
            refreshList()
        }
    }

    override fun onResume() {
        super.onResume()
        updateApiBanner()
        refreshList()
    }

    private fun updateApiBanner() {
        val showBanner = Prefs.getApiKey(this).isBlank() && !Prefs.isFreeBannerDismissed(this)
        bannerApiKey.visibility = if (showBanner) View.VISIBLE else View.GONE
    }

    private fun updateTagButton() {
        btnTagFilter.text = if (currentTag.isBlank()) "🏷️ Etiket" else "🏷️ $currentTag"
    }

    private fun refreshList() {
        val filter = currentFilter
        val query = currentQuery
        val sort = currentSort
        val tag = currentTag
        lifecycleScope.launch {
            val (words, stats, streak) = withContext(Dispatchers.IO) {
                Triple(db.getWords(filter, query, sort, tag), db.getStats(), db.currentStreak())
            }
            adapter.submitList(words)
            tvDueTitle.text = when {
                stats.total == 0 -> "İlk kelimeni ekle"
                stats.due > 0 -> "${stats.due} kelime tekrar bekliyor"
                else -> "Bugünkü tekrarlar tamam ✓"
            }
            tvStats.text = "${stats.total} kelime  •  ${stats.learned} öğrenildi  •  🔥 $streak gün"
            tvEmpty.visibility = if (words.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun openQuiz() {
        lifecycleScope.launch {
            val stats = withContext(Dispatchers.IO) { db.getStats() }
            if (stats.total == 0) {
                Toast.makeText(this@MainActivity, "Quiz için önce kelime eklemelisin.", Toast.LENGTH_SHORT).show()
            } else {
                startActivity(Intent(this@MainActivity, QuizActivity::class.java).apply {
                    if (currentTag.isNotBlank()) putExtra(QuizActivity.EXTRA_TAG, currentTag)
                })
            }
        }
    }

    private fun showTagFilterDialog() {
        lifecycleScope.launch {
            val tags = withContext(Dispatchers.IO) { db.getAllTags() }
            if (tags.isEmpty()) {
                Toast.makeText(
                    this@MainActivity,
                    "Henüz etiket yok. Bir kelimeye dokunup düzenleyerek etiket ekleyebilirsin.",
                    Toast.LENGTH_LONG
                ).show()
                return@launch
            }
            val options = arrayOf("Tüm Etiketler") + tags.toTypedArray()
            val checked = if (currentTag.isBlank()) 0 else {
                val idx = tags.indexOfFirst { it.equals(currentTag, ignoreCase = true) }
                if (idx >= 0) idx + 1 else 0
            }
            MaterialAlertDialogBuilder(this@MainActivity)
                .setTitle("Etikete Göre Filtrele")
                .setSingleChoiceItems(options, checked) { dialog, which ->
                    currentTag = if (which == 0) "" else tags[which - 1]
                    updateTagButton()
                    refreshList()
                    dialog.dismiss()
                }
                .setNegativeButton("Kapat", null)
                .show()
        }
    }

    private fun showSortDialog() {
        val modes = SortMode.entries
        val labels = modes.map { it.label }.toTypedArray()
        val checked = modes.indexOf(currentSort).coerceAtLeast(0)
        MaterialAlertDialogBuilder(this)
            .setTitle("Sıralama")
            .setSingleChoiceItems(labels, checked) { dialog, which ->
                currentSort = modes[which]
                Prefs.setSortMode(this, currentSort)
                refreshList()
                dialog.dismiss()
            }
            .setNegativeButton("Kapat", null)
            .show()
    }

    private fun showWordMenu(entry: WordEntry, anchor: View) {
        PopupMenu(this, anchor).apply {
            menu.add(0, 1, 0, "Düzenle")
            menu.add(0, 2, 1, "Sesli Dinle")
            menu.add(0, 3, 2, "Tekrara Al (Bugün)")
            menu.add(0, 4, 3, "Kopyala")
            menu.add(0, 5, 4, "Sil")
            setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    1 -> showEditWordDialog(entry)
                    2 -> speaker.speak(entry.word)
                    3 -> lifecycleScope.launch {
                        withContext(Dispatchers.IO) { db.setLearned(entry.id, false) }
                        WordWidgetProvider.requestUpdate(this@MainActivity)
                        refreshList()
                        Toast.makeText(this@MainActivity, "Tekrar listesine alındı", Toast.LENGTH_SHORT).show()
                    }
                    4 -> {
                        val text = "${entry.word} = ${entry.turkish}" +
                            if (entry.exampleEn.isNotBlank()) "\n${entry.exampleEn}" else ""
                        copyToClipboard("Kelime", text)
                        Toast.makeText(this@MainActivity, "Panoya kopyalandı", Toast.LENGTH_SHORT).show()
                    }
                    5 -> deleteWithUndo(entry)
                }
                true
            }
            show()
        }
    }

    private fun deleteWithUndo(entry: WordEntry) {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { db.deleteWord(entry.id) }
            WordWidgetProvider.requestUpdate(this@MainActivity)
            refreshList()
            Snackbar.make(findViewById(R.id.rootMain), "\"${entry.word}\" silindi", Snackbar.LENGTH_LONG)
                .setAnchorView(fabAdd)
                .setAction("Geri Al") {
                    lifecycleScope.launch {
                        withContext(Dispatchers.IO) { db.restore(entry) }
                        WordWidgetProvider.requestUpdate(this@MainActivity)
                        refreshList()
                    }
                }
                .show()
        }
    }

    private fun showAddWordDialog() {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_add_word, null)
        val etManualWord = view.findViewById<EditText>(R.id.etManualWord)

        MaterialAlertDialogBuilder(this)
            .setTitle("Kelime Ekle")
            .setView(view)
            .setNeutralButton("Elle Ekle") { _, _ ->
                showEditWordDialog(null, prefillWord = etManualWord.text.toString().trim())
            }
            .setNegativeButton("İptal", null)
            .setPositiveButton("Çevir & Kaydet") { _, _ ->
                val word = etManualWord.text.toString().trim()
                if (word.isNotEmpty()) {
                    startActivity(Intent(this, ProcessTextActivity::class.java).apply {
                        putExtra(ProcessTextActivity.EXTRA_WORD, word)
                    })
                }
            }
            .show()
    }

    private fun showEditWordDialog(
        existing: WordEntry?,
        prefillWord: String = "",
        restoredDraft: WordEntry? = null
    ) {
        activeEditDialog?.dismiss()
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_edit_word, null)
        val views = EditDialogViews(
            etWord = view.findViewById(R.id.etEditWord),
            etTurkish = view.findViewById(R.id.etEditTurkish),
            etPhonetic = view.findViewById(R.id.etEditPhonetic),
            etPos = view.findViewById(R.id.etEditPos),
            etLevel = view.findViewById(R.id.etEditLevel),
            etExampleEn = view.findViewById(R.id.etEditExampleEn),
            etExampleTr = view.findViewById(R.id.etEditExampleTr),
            etSynonyms = view.findViewById(R.id.etEditSynonyms),
            etAntonyms = view.findViewById(R.id.etEditAntonyms),
            etNote = view.findViewById(R.id.etEditNote),
            etTags = view.findViewById(R.id.etEditTags)
        )
        val chipGroupTags = view.findViewById<ChipGroup>(R.id.chipGroupTagSuggestions)

        val seed = restoredDraft ?: existing
        if (seed != null) {
            views.etWord.setText(seed.word)
            views.etTurkish.setText(seed.turkish)
            views.etPhonetic.setText(seed.phonetic)
            views.etPos.setText(seed.partOfSpeech)
            views.etLevel.setText(seed.level)
            views.etExampleEn.setText(seed.exampleEn)
            views.etExampleTr.setText(seed.exampleTr)
            views.etSynonyms.setText(seed.synonyms)
            views.etAntonyms.setText(seed.antonyms)
            views.etNote.setText(seed.note)
            views.etTags.setText(seed.tags)
        } else if (prefillWord.isNotEmpty()) {
            views.etWord.setText(prefillWord)
        }

        val quickTags = listOf("Genel", "İş", "Dizi/Film", "YDS/IELTS", "Yazılım", "Günlük")
        for (tag in quickTags) {
            val chip = Chip(this).apply {
                text = tag
                isCheckable = false
                setOnClickListener {
                    val current = views.etTags.text.toString()
                        .split(',')
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .toMutableList()
                    val existingIdx = current.indexOfFirst { it.equals(tag, ignoreCase = true) }
                    if (existingIdx >= 0) current.removeAt(existingIdx) else current.add(tag)
                    val joined = current.joinToString(", ")
                    views.etTags.setText(joined)
                    views.etTags.setSelection(joined.length)
                }
            }
            chipGroupTags.addView(chip)
        }

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(if (existing == null) "Elle Kelime Ekle" else "Kelimeyi Düzenle")
            .setView(view)
            .setNegativeButton("İptal", null)
            .setPositiveButton("Kaydet", null)
            .create()

        activeEditDialog = dialog
        activeEditExistingId = existing?.id ?: -1L
        activeEditViews = views

        dialog.setOnDismissListener {
            if (activeEditDialog === dialog) {
                activeEditDialog = null
                activeEditViews = null
                activeEditExistingId = -1L
            }
        }

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val word = views.etWord.text.toString().trim()
                val turkish = views.etTurkish.text.toString().trim()
                if (word.isEmpty() || turkish.isEmpty()) {
                    Toast.makeText(this, "Kelime ve Türkçe anlam zorunludur.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val levelRaw = views.etLevel.text.toString().trim().uppercase(Locale.ROOT)
                val level = levelRaw.takeIf { it.matches(Regex("[ABC][12]")) }.orEmpty()
                val tagsClean = views.etTags.text.toString()
                    .split(',')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinctBy { it.lowercase(Locale("tr", "TR")) }
                    .joinToString(", ")

                val target = (existing ?: WordEntry(word = word, turkish = turkish, exampleEn = "", exampleTr = "")).copy(
                    word = word,
                    turkish = turkish,
                    phonetic = views.etPhonetic.text.toString().trim(),
                    partOfSpeech = views.etPos.text.toString().trim(),
                    level = level,
                    exampleEn = views.etExampleEn.text.toString().trim(),
                    exampleTr = views.etExampleTr.text.toString().trim(),
                    synonyms = views.etSynonyms.text.toString().trim(),
                    antonyms = views.etAntonyms.text.toString().trim(),
                    note = views.etNote.text.toString().trim(),
                    tags = tagsClean
                )

                lifecycleScope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        if (existing == null) {
                            val dup = db.findByWord(word)
                            if (dup != null) false else {
                                db.upsertWord(target)
                                true
                            }
                        } else {
                            db.updateWordContent(target)
                        }
                    }
                    if (!ok) {
                        Toast.makeText(this@MainActivity, "Bu kelime zaten kayıtlı.", Toast.LENGTH_SHORT).show()
                    } else {
                        WordWidgetProvider.requestUpdate(this@MainActivity)
                        refreshList()
                        dialog.dismiss()
                    }
                }
            }
        }
        dialog.show()
    }

    private fun showBackupDialog() {
        val options = arrayOf(
            "JSON Yedekle (Tam Yedek)",
            "JSON Geri Yükle",
            "Metin / Panodan İçe Aktar",
            "Anki Dışa Aktar (.txt)",
            "CSV Dışa Aktar (.csv)",
            "Panoya Metin Olarak Kopyala"
        )
        val date = LocalDate.now().toString()
        MaterialAlertDialogBuilder(this)
            .setTitle("Yedekle / Geri Yükle")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> createJsonBackup.launch("kelimekarti-yedek-$date.json")
                    1 -> openJsonBackup.launch(arrayOf("application/json", "text/*", "*/*"))
                    2 -> showPlainTextImportDialog()
                    3 -> createAnkiBackup.launch("kelimekarti-anki-$date.txt")
                    4 -> createCsvBackup.launch("kelimekarti-$date.csv")
                    5 -> lifecycleScope.launch {
                        val text = withContext(Dispatchers.IO) {
                            BackupManager.exportPlainText(db.getAllWords())
                        }
                        if (text.isBlank()) {
                            Toast.makeText(this@MainActivity, "Kopyalanacak kelime yok.", Toast.LENGTH_SHORT).show()
                        } else {
                            copyToClipboard("KelimeKartı Yedek", text)
                            Toast.makeText(this@MainActivity, "Tüm kelimeler panoya kopyalandı!", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
            .setNegativeButton("Kapat", null)
            .show()
    }

    private fun showPlainTextImportDialog() {
        val pad = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 18f, resources.displayMetrics).toInt()
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad / 2, pad, pad / 2)
        }
        val info = TextView(this).apply {
            text = "Eski v1 pano yedeğini veya \"kelime = anlam\" biçimindeki satırları yapıştır:"
            setTextColor(getColor(R.color.text_secondary))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        }
        val etInput = EditText(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 180f, resources.displayMetrics).toInt()
            ).apply { topMargin = pad / 2 }
            background = ContextCompat.getDrawable(this@MainActivity, R.drawable.bg_input)
            gravity = android.view.Gravity.TOP or android.view.Gravity.START
            hint = "1. ubiquitous (sıfat) = her yerde bulunan\n   EN: ...\n   TR: ..."
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            setPadding(pad / 2, pad / 2, pad / 2, pad / 2)
            setTextColor(getColor(R.color.text_primary))
            setHintTextColor(getColor(R.color.text_secondary))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        }
        val btnPaste = MaterialButton(
            this,
            null,
            com.google.android.material.R.attr.materialButtonOutlinedStyle
        ).apply {
            text = "Panodan Yapıştır"
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = pad / 2 }
            setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(this@MainActivity)?.toString().orEmpty()
                if (clip.isBlank()) {
                    Toast.makeText(this@MainActivity, "Pano boş.", Toast.LENGTH_SHORT).show()
                } else {
                    etInput.setText(clip)
                }
            }
        }
        container.addView(info)
        container.addView(etInput)
        container.addView(btnPaste)

        MaterialAlertDialogBuilder(this)
            .setTitle("Metin / Panodan İçe Aktar")
            .setView(container)
            .setNegativeButton("İptal", null)
            .setPositiveButton("Devam") { _, _ ->
                val raw = etInput.text.toString()
                val entries = BackupManager.parsePlainText(raw)
                if (entries.isEmpty()) {
                    Toast.makeText(this, "Geçerli kelime satırı bulunamadı.", Toast.LENGTH_LONG).show()
                } else {
                    askImportOverwrite(entries)
                }
            }
            .show()
    }

    private fun exportToUri(uri: Uri, format: ExportFormat) {
        lifecycleScope.launch {
            try {
                val count = withContext(Dispatchers.IO) {
                    val words = db.getAllWords()
                    val content = when (format) {
                        ExportFormat.JSON -> BackupManager.exportJson(words)
                        ExportFormat.CSV -> BackupManager.exportCsv(words)
                        ExportFormat.ANKI -> BackupManager.exportAnkiTsv(words)
                    }
                    contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(content.toByteArray(Charsets.UTF_8))
                    } ?: error("Dosya yazılamadı")
                    words.size
                }
                Toast.makeText(this@MainActivity, "$count kelime dışa aktarıldı.", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Dışa aktarma hatası: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun handleImportUri(uri: Uri) {
        lifecycleScope.launch {
            val entries = try {
                withContext(Dispatchers.IO) {
                    val raw = contentResolver.openInputStream(uri)?.use {
                        it.readBytes().toString(Charsets.UTF_8)
                    } ?: error("Dosya okunamadı")
                    BackupManager.parseJson(raw)
                }
            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Yedek okunamadı: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                return@launch
            }

            if (entries.isEmpty()) {
                Toast.makeText(this@MainActivity, "Yedek dosyasında kelime bulunamadı.", Toast.LENGTH_SHORT).show()
                return@launch
            }
            askImportOverwrite(entries)
        }
    }

    private fun askImportOverwrite(entries: List<WordEntry>) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Yedeği Geri Yükle")
            .setMessage("${entries.size} kelime bulundu. Zaten kayıtlı olan kelimelerle ne yapılsın?")
            .setNegativeButton("İptal", null)
            .setNeutralButton("Sadece yenileri ekle") { _, _ -> runImport(entries, overwrite = false) }
            .setPositiveButton("Mevcutları da güncelle") { _, _ -> runImport(entries, overwrite = true) }
            .show()
    }

    private fun runImport(entries: List<WordEntry>, overwrite: Boolean) {
        lifecycleScope.launch {
            val stats = withContext(Dispatchers.IO) { db.importWords(entries, overwrite) }
            WordWidgetProvider.requestUpdate(this@MainActivity)
            refreshList()
            Toast.makeText(
                this@MainActivity,
                "${stats.added} eklendi, ${stats.updated} güncellendi, ${stats.skipped} atlandı.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun copyToClipboard(label: String, text: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    private fun showSettingsDialog(restored: Bundle? = null) {
        activeSettingsDialog?.dismiss()
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_settings, null)
        val tvLink = view.findViewById<TextView>(R.id.tvGetApiKeyLink)
        val etApiKey = view.findViewById<EditText>(R.id.etApiKey)
        val btnToggleKey = view.findViewById<MaterialButton>(R.id.btnToggleKeyVisibility)
        val etModel = view.findViewById<EditText>(R.id.etModel)
        val chipModelFlash = view.findViewById<Chip>(R.id.chipModelFlash)
        val chipModelLite = view.findViewById<Chip>(R.id.chipModelLite)
        val chipModelPro = view.findViewById<Chip>(R.id.chipModelPro)
        val btnTest = view.findViewById<MaterialButton>(R.id.btnTestConnection)
        val tvTestStatus = view.findViewById<TextView>(R.id.tvTestStatus)
        val chipGroupTheme = view.findViewById<ChipGroup>(R.id.chipGroupTheme)
        val swAutoSave = view.findViewById<MaterialSwitch>(R.id.swAutoSave)
        val swAutoSpeak = view.findViewById<MaterialSwitch>(R.id.swAutoSpeak)
        val chipGroupRate = view.findViewById<ChipGroup>(R.id.chipGroupSpeechRate)
        val swReminder = view.findViewById<MaterialSwitch>(R.id.swReminder)
        val btnReminderTime = view.findViewById<MaterialButton>(R.id.btnReminderTime)

        var keyVisible = false
        btnToggleKey.setOnClickListener {
            val selStart = etApiKey.selectionStart
            val selEnd = etApiKey.selectionEnd
            keyVisible = !keyVisible
            etApiKey.inputType = if (keyVisible) {
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            } else {
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            }
            btnToggleKey.text = if (keyVisible) "Gizle" else "Göster"
            if (selStart >= 0 && selEnd >= 0) {
                etApiKey.setSelection(selStart.coerceAtMost(etApiKey.text.length), selEnd.coerceAtMost(etApiKey.text.length))
            }
        }

        if (restored != null) {
            etApiKey.setText(restored.getString(STATE_SET_KEY, ""))
            etModel.setText(restored.getString(STATE_SET_MODEL, Prefs.DEFAULT_MODEL))
            swAutoSave.isChecked = restored.getBoolean(STATE_SET_AUTO_SAVE, true)
            swAutoSpeak.isChecked = restored.getBoolean(STATE_SET_AUTO_SPEAK, false)
            swReminder.isChecked = restored.getBoolean(STATE_SET_REMINDER, false)
            chipGroupRate.check(restored.getInt(STATE_SET_RATE_CHIP, R.id.chipRateNormal))
            chipGroupTheme.check(restored.getInt(STATE_SET_THEME_CHIP, R.id.chipThemeSystem))
        } else {
            etApiKey.setText(Prefs.getApiKey(this))
            etModel.setText(Prefs.getModel(this))
            swAutoSave.isChecked = Prefs.isAutoSave(this)
            swAutoSpeak.isChecked = Prefs.isAutoSpeak(this)
            swReminder.isChecked = Prefs.isReminderEnabled(this)

            val currentRate = Prefs.getSpeechRate(this)
            when {
                currentRate <= 0.78f -> chipGroupRate.check(R.id.chipRateSlow)
                currentRate >= 1.02f -> chipGroupRate.check(R.id.chipRateFast)
                else -> chipGroupRate.check(R.id.chipRateNormal)
            }

            when (Prefs.getThemeMode(this)) {
                AppCompatDelegate.MODE_NIGHT_NO -> chipGroupTheme.check(R.id.chipThemeLight)
                AppCompatDelegate.MODE_NIGHT_YES -> chipGroupTheme.check(R.id.chipThemeDark)
                else -> chipGroupTheme.check(R.id.chipThemeSystem)
            }
        }

        val stateHolder = SettingsDialogViews(
            etApiKey = etApiKey,
            etModel = etModel,
            swAutoSave = swAutoSave,
            swAutoSpeak = swAutoSpeak,
            swReminder = swReminder,
            chipGroupRate = chipGroupRate,
            chipGroupTheme = chipGroupTheme,
            selectedHour = restored?.getInt(STATE_SET_HOUR, Prefs.getReminderHour(this))
                ?: Prefs.getReminderHour(this)
        )

        fun updateTimeBtn() {
            btnReminderTime.text = String.format(Locale.US, "Hatırlatma saati: %02d:00", stateHolder.selectedHour)
            btnReminderTime.isEnabled = swReminder.isChecked
        }
        updateTimeBtn()

        tvLink.setOnClickListener {
            runCatching {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey")))
            }
        }

        chipModelFlash.setOnClickListener { etModel.setText(Prefs.SUGGESTED_MODELS[0]) }
        chipModelLite.setOnClickListener { etModel.setText(Prefs.SUGGESTED_MODELS[1]) }
        chipModelPro.setOnClickListener { etModel.setText(Prefs.SUGGESTED_MODELS[2]) }

        swReminder.setOnCheckedChangeListener { _, checked ->
            updateTimeBtn()
            if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    this, Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    pendingReminderSwitch = swReminder
                    requestNotifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }

        btnReminderTime.setOnClickListener {
            TimePickerDialog(this, { _, hourOfDay, _ ->
                stateHolder.selectedHour = hourOfDay
                updateTimeBtn()
            }, stateHolder.selectedHour, 0, true).show()
        }

        btnTest.setOnClickListener {
            val key = etApiKey.text.toString()
            val model = etModel.text.toString()
            btnTest.isEnabled = false
            tvTestStatus.visibility = View.VISIBLE
            tvTestStatus.setTextColor(getColor(R.color.text_secondary))
            tvTestStatus.text = "Bağlantı test ediliyor..."

            lifecycleScope.launch {
                try {
                    val displayName = withContext(Dispatchers.IO) {
                        GeminiTranslator.testConnection(key, model)
                    }
                    tvTestStatus.setTextColor(getColor(R.color.success_text))
                    tvTestStatus.text = "Bağlantı başarılı ✓ ($displayName)"
                } catch (e: Exception) {
                    tvTestStatus.setTextColor(getColor(R.color.danger_text))
                    tvTestStatus.text = e.message ?: "Bağlantı başarısız."
                } finally {
                    btnTest.isEnabled = true
                }
            }
        }

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle("Ayarlar")
            .setView(view)
            .setNegativeButton("İptal", null)
            .setPositiveButton("Kaydet") { _, _ ->
                val newKey = etApiKey.text.toString()
                Prefs.setApiKey(this, newKey)
                if (newKey.isBlank()) Prefs.setFreeBannerDismissed(this, false)
                Prefs.setModel(this, etModel.text.toString())
                Prefs.setAutoSave(this, swAutoSave.isChecked)
                Prefs.setAutoSpeak(this, swAutoSpeak.isChecked)
                val rate = when (chipGroupRate.checkedChipId) {
                    R.id.chipRateSlow -> 0.7f
                    R.id.chipRateFast -> 1.1f
                    else -> 0.9f
                }
                Prefs.setSpeechRate(this, rate)
                Prefs.setReminderEnabled(this, swReminder.isChecked)
                Prefs.setReminderHour(this, stateHolder.selectedHour)
                ReminderScheduler.sync(this)

                val newTheme = when (chipGroupTheme.checkedChipId) {
                    R.id.chipThemeLight -> AppCompatDelegate.MODE_NIGHT_NO
                    R.id.chipThemeDark -> AppCompatDelegate.MODE_NIGHT_YES
                    else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                }
                val oldTheme = Prefs.getThemeMode(this)
                Prefs.setThemeMode(this, newTheme)
                updateApiBanner()
                Toast.makeText(this, "Ayarlar kaydedildi", Toast.LENGTH_SHORT).show()
                if (newTheme != oldTheme) {
                    AppCompatDelegate.setDefaultNightMode(newTheme)
                }
            }
            .create()

        activeSettingsDialog = dialog
        activeSettingsViews = stateHolder
        dialog.setOnDismissListener {
            if (activeSettingsDialog === dialog) {
                activeSettingsDialog = null
                activeSettingsViews = null
            }
        }
        dialog.show()
    }

    private fun restoreOpenDialogs(state: Bundle?) {
        if (state == null) return
        if (state.getBoolean(STATE_EDIT_OPEN, false)) {
            val existingId = state.getLong(STATE_EDIT_EXISTING_ID, -1L)
            val draft = WordEntry(
                id = existingId.coerceAtLeast(0L),
                word = state.getString(STATE_EDIT_WORD, ""),
                turkish = state.getString(STATE_EDIT_TURKISH, ""),
                phonetic = state.getString(STATE_EDIT_PHONETIC, ""),
                partOfSpeech = state.getString(STATE_EDIT_POS, ""),
                level = state.getString(STATE_EDIT_LEVEL, ""),
                exampleEn = state.getString(STATE_EDIT_EX_EN, ""),
                exampleTr = state.getString(STATE_EDIT_EX_TR, ""),
                synonyms = state.getString(STATE_EDIT_SYN, ""),
                antonyms = state.getString(STATE_EDIT_ANT, ""),
                note = state.getString(STATE_EDIT_NOTE, ""),
                tags = state.getString(STATE_EDIT_TAGS, "")
            )
            lifecycleScope.launch {
                val existing = if (existingId > 0) {
                    withContext(Dispatchers.IO) { db.getById(existingId) }
                } else null
                showEditWordDialog(existing, restoredDraft = draft)
            }
        } else if (state.getBoolean(STATE_SET_OPEN, false)) {
            showSettingsDialog(restored = state)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_CURRENT_TAG, currentTag)
        val editV = activeEditViews
        if (activeEditDialog?.isShowing == true && editV != null) {
            outState.putBoolean(STATE_EDIT_OPEN, true)
            outState.putLong(STATE_EDIT_EXISTING_ID, activeEditExistingId)
            outState.putString(STATE_EDIT_WORD, editV.etWord.text.toString())
            outState.putString(STATE_EDIT_TURKISH, editV.etTurkish.text.toString())
            outState.putString(STATE_EDIT_PHONETIC, editV.etPhonetic.text.toString())
            outState.putString(STATE_EDIT_POS, editV.etPos.text.toString())
            outState.putString(STATE_EDIT_LEVEL, editV.etLevel.text.toString())
            outState.putString(STATE_EDIT_EX_EN, editV.etExampleEn.text.toString())
            outState.putString(STATE_EDIT_EX_TR, editV.etExampleTr.text.toString())
            outState.putString(STATE_EDIT_SYN, editV.etSynonyms.text.toString())
            outState.putString(STATE_EDIT_ANT, editV.etAntonyms.text.toString())
            outState.putString(STATE_EDIT_NOTE, editV.etNote.text.toString())
            outState.putString(STATE_EDIT_TAGS, editV.etTags.text.toString())
        }
        val setV = activeSettingsViews
        if (activeSettingsDialog?.isShowing == true && setV != null) {
            outState.putBoolean(STATE_SET_OPEN, true)
            outState.putString(STATE_SET_KEY, setV.etApiKey.text.toString())
            outState.putString(STATE_SET_MODEL, setV.etModel.text.toString())
            outState.putBoolean(STATE_SET_AUTO_SAVE, setV.swAutoSave.isChecked)
            outState.putBoolean(STATE_SET_AUTO_SPEAK, setV.swAutoSpeak.isChecked)
            outState.putBoolean(STATE_SET_REMINDER, setV.swReminder.isChecked)
            outState.putInt(STATE_SET_RATE_CHIP, setV.chipGroupRate.checkedChipId)
            outState.putInt(STATE_SET_THEME_CHIP, setV.chipGroupTheme.checkedChipId)
            outState.putInt(STATE_SET_HOUR, setV.selectedHour)
        }
    }

    override fun onDestroy() {
        activeEditDialog?.dismiss()
        activeSettingsDialog?.dismiss()
        speaker.shutdown()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_OPEN_SETTINGS = "extra_open_settings"
        private const val STATE_CURRENT_TAG = "state_current_tag"
        private const val STATE_EDIT_OPEN = "state_edit_open"
        private const val STATE_EDIT_EXISTING_ID = "state_edit_existing_id"
        private const val STATE_EDIT_WORD = "state_edit_word"
        private const val STATE_EDIT_TURKISH = "state_edit_turkish"
        private const val STATE_EDIT_PHONETIC = "state_edit_phonetic"
        private const val STATE_EDIT_POS = "state_edit_pos"
        private const val STATE_EDIT_LEVEL = "state_edit_level"
        private const val STATE_EDIT_EX_EN = "state_edit_ex_en"
        private const val STATE_EDIT_EX_TR = "state_edit_ex_tr"
        private const val STATE_EDIT_SYN = "state_edit_syn"
        private const val STATE_EDIT_ANT = "state_edit_ant"
        private const val STATE_EDIT_NOTE = "state_edit_note"
        private const val STATE_EDIT_TAGS = "state_edit_tags"
        private const val STATE_SET_OPEN = "state_set_open"
        private const val STATE_SET_KEY = "state_set_key"
        private const val STATE_SET_MODEL = "state_set_model"
        private const val STATE_SET_AUTO_SAVE = "state_set_auto_save"
        private const val STATE_SET_AUTO_SPEAK = "state_set_auto_speak"
        private const val STATE_SET_REMINDER = "state_set_reminder"
        private const val STATE_SET_RATE_CHIP = "state_set_rate_chip"
        private const val STATE_SET_THEME_CHIP = "state_set_theme_chip"
        private const val STATE_SET_HOUR = "state_set_hour"
    }
}
