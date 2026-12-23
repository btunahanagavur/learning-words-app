package com.kelimekarti.app

import android.Manifest
import android.app.TimePickerDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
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
    private lateinit var btnSort: MaterialButton
    private lateinit var chipGroupFilter: ChipGroup
    private lateinit var rvWords: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var fabAdd: ExtendedFloatingActionButton

    private var currentFilter = FilterMode.ALL
    private var currentQuery = ""
    private var currentSort = SortMode.RECENT
    private var searchJob: Job? = null
    private var pendingReminderSwitch: MaterialSwitch? = null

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

        bindViews()
        setupList()
        setupListeners()
        handleOpenSettingsIntent(intent)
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

        findViewById<MaterialButton>(R.id.btnFlashcards).setOnClickListener {
            lifecycleScope.launch {
                val stats = withContext(Dispatchers.IO) { db.getStats() }
                if (stats.total == 0) {
                    Toast.makeText(this@MainActivity, "Önce birkaç kelime eklemelisin.", Toast.LENGTH_SHORT).show()
                } else {
                    startActivity(Intent(this@MainActivity, FlashcardActivity::class.java))
                }
            }
        }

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
        bannerApiKey.visibility = if (Prefs.getApiKey(this).isNotBlank()) View.GONE else View.VISIBLE
    }

    private fun refreshList() {
        val filter = currentFilter
        val query = currentQuery
        val sort = currentSort
        lifecycleScope.launch {
            val (words, stats, streak) = withContext(Dispatchers.IO) {
                Triple(db.getWords(filter, query, sort), db.getStats(), db.currentStreak())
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
                startActivity(Intent(this@MainActivity, QuizActivity::class.java))
            }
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

    private fun showEditWordDialog(existing: WordEntry?, prefillWord: String = "") {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_edit_word, null)
        val etWord = view.findViewById<EditText>(R.id.etEditWord)
        val etTurkish = view.findViewById<EditText>(R.id.etEditTurkish)
        val etPhonetic = view.findViewById<EditText>(R.id.etEditPhonetic)
        val etPos = view.findViewById<EditText>(R.id.etEditPos)
        val etLevel = view.findViewById<EditText>(R.id.etEditLevel)
        val etExampleEn = view.findViewById<EditText>(R.id.etEditExampleEn)
        val etExampleTr = view.findViewById<EditText>(R.id.etEditExampleTr)
        val etSynonyms = view.findViewById<EditText>(R.id.etEditSynonyms)
        val etAntonyms = view.findViewById<EditText>(R.id.etEditAntonyms)
        val etNote = view.findViewById<EditText>(R.id.etEditNote)

        if (existing != null) {
            etWord.setText(existing.word)
            etTurkish.setText(existing.turkish)
            etPhonetic.setText(existing.phonetic)
            etPos.setText(existing.partOfSpeech)
            etLevel.setText(existing.level)
            etExampleEn.setText(existing.exampleEn)
            etExampleTr.setText(existing.exampleTr)
            etSynonyms.setText(existing.synonyms)
            etAntonyms.setText(existing.antonyms)
            etNote.setText(existing.note)
        } else if (prefillWord.isNotEmpty()) {
            etWord.setText(prefillWord)
        }

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(if (existing == null) "Elle Kelime Ekle" else "Kelimeyi Düzenle")
            .setView(view)
            .setNegativeButton("İptal", null)
            .setPositiveButton("Kaydet", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val word = etWord.text.toString().trim()
                val turkish = etTurkish.text.toString().trim()
                if (word.isEmpty() || turkish.isEmpty()) {
                    Toast.makeText(this, "Kelime ve Türkçe anlam zorunludur.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val levelRaw = etLevel.text.toString().trim().uppercase(Locale.ROOT)
                val level = levelRaw.takeIf { it.matches(Regex("[ABC][12]")) }.orEmpty()

                val target = (existing ?: WordEntry(word = word, turkish = turkish, exampleEn = "", exampleTr = "")).copy(
                    word = word,
                    turkish = turkish,
                    phonetic = etPhonetic.text.toString().trim(),
                    partOfSpeech = etPos.text.toString().trim(),
                    level = level,
                    exampleEn = etExampleEn.text.toString().trim(),
                    exampleTr = etExampleTr.text.toString().trim(),
                    synonyms = etSynonyms.text.toString().trim(),
                    antonyms = etAntonyms.text.toString().trim(),
                    note = etNote.text.toString().trim()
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
                    2 -> createAnkiBackup.launch("kelimekarti-anki-$date.txt")
                    3 -> createCsvBackup.launch("kelimekarti-$date.csv")
                    4 -> lifecycleScope.launch {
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

            MaterialAlertDialogBuilder(this@MainActivity)
                .setTitle("Yedeği Geri Yükle")
                .setMessage("Dosyada ${entries.size} kelime bulundu. Zaten kayıtlı olan kelimelerle ne yapılsın?")
                .setNegativeButton("İptal", null)
                .setNeutralButton("Sadece yenileri ekle") { _, _ -> runImport(entries, overwrite = false) }
                .setPositiveButton("Mevcutları da güncelle") { _, _ -> runImport(entries, overwrite = true) }
                .show()
        }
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

    private fun showSettingsDialog() {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_settings, null)
        val tvLink = view.findViewById<TextView>(R.id.tvGetApiKeyLink)
        val etApiKey = view.findViewById<EditText>(R.id.etApiKey)
        val etModel = view.findViewById<EditText>(R.id.etModel)
        val chipModelFlash = view.findViewById<Chip>(R.id.chipModelFlash)
        val chipModelLite = view.findViewById<Chip>(R.id.chipModelLite)
        val chipModelPro = view.findViewById<Chip>(R.id.chipModelPro)
        val btnTest = view.findViewById<MaterialButton>(R.id.btnTestConnection)
        val tvTestStatus = view.findViewById<TextView>(R.id.tvTestStatus)
        val swAutoSave = view.findViewById<MaterialSwitch>(R.id.swAutoSave)
        val swAutoSpeak = view.findViewById<MaterialSwitch>(R.id.swAutoSpeak)
        val chipGroupRate = view.findViewById<ChipGroup>(R.id.chipGroupSpeechRate)
        val swReminder = view.findViewById<MaterialSwitch>(R.id.swReminder)
        val btnReminderTime = view.findViewById<MaterialButton>(R.id.btnReminderTime)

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

        var selectedHour = Prefs.getReminderHour(this)
        fun updateTimeBtn() {
            btnReminderTime.text = String.format(Locale.US, "Hatırlatma saati: %02d:00", selectedHour)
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
                selectedHour = hourOfDay
                updateTimeBtn()
            }, selectedHour, 0, true).show()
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

        MaterialAlertDialogBuilder(this)
            .setTitle("Ayarlar")
            .setView(view)
            .setNegativeButton("İptal", null)
            .setPositiveButton("Kaydet") { _, _ ->
                Prefs.setApiKey(this, etApiKey.text.toString())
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
                Prefs.setReminderHour(this, selectedHour)
                ReminderScheduler.sync(this)
                updateApiBanner()
                Toast.makeText(this, "Ayarlar kaydedildi", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    override fun onDestroy() {
        speaker.shutdown()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_OPEN_SETTINGS = "extra_open_settings"
    }
}
