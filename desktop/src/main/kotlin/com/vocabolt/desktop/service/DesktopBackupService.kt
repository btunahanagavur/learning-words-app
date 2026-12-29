package com.vocabolt.desktop.service

import com.snapword.app.data.repository.PackRepository
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.BackupManager
import com.snapword.app.domain.ImportStats
import com.snapword.app.domain.VocaboltFile
import com.snapword.app.domain.readAtMost
import com.vocabolt.desktop.data.DesktopPrefsStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class DesktopBackupService(
    private val repository: WordRepository,
    private val prefs: DesktopPrefsStore,
    private val safetyBackupDir: File,
    private val clock: () -> Long = System::currentTimeMillis,
    private val packRepository: PackRepository? = null
) {
    private var periodicJob: Job? = null

    fun startPeriodicScheduler(scope: CoroutineScope) {
        if (periodicJob?.isActive == true) return
        periodicJob = scope.launch(Dispatchers.IO) {
            delay(30_000L)
            while (isActive) {
                runCatching { runAutoBackupIfDue() }
                delay(CHECK_INTERVAL_MS)
            }
        }
    }

    fun stop() {
        periodicJob?.cancel()
        periodicJob = null
    }

    suspend fun exportJsonToFile(target: File): Int = withContext(Dispatchers.IO) {
        val words = repository.getAllWordsOnce()
        val reviews = repository.getBackupReviewsOnce()
        val packs = packRepository?.exportPacksForBackup().orEmpty()
        val content = BackupManager.exportJson(words, reviews, now = clock(), packs = packs)
        writeAtomic(target, content)
        words.size
    }

    suspend fun exportCsvToFile(target: File): Int = withContext(Dispatchers.IO) {
        val words = repository.getAllWordsOnce()
        writeAtomic(target, BackupManager.exportCsv(words))
        words.size
    }

    suspend fun exportAnkiToFile(target: File): Int = withContext(Dispatchers.IO) {
        val words = repository.getAllWordsOnce()
        writeAtomic(target, BackupManager.exportAnkiTsv(words))
        words.size
    }

    /** İçe aktarmadan önce mevcut defterin doğrulanmış güvenlik yedeğini alır. */
    suspend fun importBackupFromFile(source: File): Pair<ImportStats, File?> = withContext(Dispatchers.IO) {
        val raw = source.readAtMost(BackupManager.MAX_BACKUP_BYTES)
        val parsed = BackupManager.parseBackup(raw.decodeToString(), now = clock())
        val safetyFile = createSafetyBackupIfNonEmpty()
        val stats = repository.importBackup(parsed)
        if (parsed.packs.isNotEmpty()) {
            packRepository?.importPacksFromBackup(parsed.packs)
        }
        stats to safetyFile
    }

    suspend fun importNotebookBackup(parsed: com.snapword.app.domain.ParsedBackup): Pair<ImportStats, File?> =
        withContext(Dispatchers.IO) {
            val safetyFile = createSafetyBackupIfNonEmpty()
            val stats = repository.importBackup(parsed)
            if (parsed.packs.isNotEmpty()) {
                packRepository?.importPacksFromBackup(parsed.packs)
            }
            stats to safetyFile
        }

    suspend fun runAutoBackupIfDue(): Boolean {
        val s = prefs.settings.value
        val folderPath = s.backupFolder.trim()
        if (folderPath.isEmpty()) return false
        val due = s.lastBackupAt == 0L || (clock() - s.lastBackupAt) >= WEEK_MS
        if (!due) return false
        return runAutoBackupNow()
    }

    suspend fun runAutoBackupNow(): Boolean = withContext(Dispatchers.IO) {
        val folderPath = prefs.settings.value.backupFolder.trim()
        if (folderPath.isEmpty()) return@withContext false
        val folder = File(folderPath)
        if (!folder.exists() && !folder.mkdirs()) {
            prefs.setBackupError("Yedek klasörüne erişilemiyor. Klasörü yeniden seç.")
            return@withContext false
        }
        try {
            val words = repository.getAllWordsOnce()
            val packs = packRepository?.exportPacksForBackup().orEmpty()
            if (words.isEmpty() && packs.isEmpty()) return@withContext false
            val reviews = repository.getBackupReviewsOnce()
            val payload = BackupManager.exportJson(words, reviews, now = clock(), packs = packs)
            writeVerifiedBackup(folder, AUTO_PREFIX, AUTO_NAME_REGEX, payload, words.size)
            prefs.setBackupSuccess(clock())
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            prefs.setBackupError("Son yedek alınamadı. Klasörü ve boş alanı kontrol et.")
            false
        }
    }

    suspend fun createSafetyBackupIfNonEmpty(): File? {
        val words = repository.getAllWordsOnce()
        val packs = packRepository?.exportPacksForBackup().orEmpty()
        if (words.isEmpty() && packs.isEmpty()) return null
        safetyBackupDir.mkdirs()
        val reviews = repository.getBackupReviewsOnce()
        val payload = BackupManager.exportJson(words, reviews, now = clock(), packs = packs)
        return writeVerifiedBackup(safetyBackupDir, SAFETY_PREFIX, SAFETY_NAME_REGEX, payload, words.size)
    }

    private fun writeVerifiedBackup(
        folder: File,
        prefix: String,
        nameRegex: Regex,
        json: String,
        expectedWords: Int
    ): File {
        val stamp = LocalDateTime.now().format(STAMP_FORMAT)
        var target = File(folder, "$prefix$stamp.json")
        var suffix = 1
        while (target.exists()) {
            target = File(folder, "$prefix$stamp-${"%02d".format(suffix)}.json")
            suffix++
        }
        val tmp = File(folder, "${target.name}.tmp")
        try {
            tmp.writeText(json, Charsets.UTF_8)
            val verified = BackupManager.parseBackup(tmp.readText(Charsets.UTF_8)).words.size
            if (verified != expectedWords) {
                throw IOException("Yedek doğrulanamadı.")
            }
            moveReplace(tmp, target)
        } catch (e: Exception) {
            runCatching { tmp.delete() }
            runCatching { target.delete() }
            throw e
        }
        runCatching {
            folder.listFiles { f -> f.isFile && nameRegex.matches(f.name) }
                ?.sortedByDescending { it.name.removeSuffix(".json") }
                ?.drop(KEEP_COUNT)
                ?.forEach { it.delete() }
        }
        return target
    }

    private fun writeAtomic(target: File, content: String) {
        target.parentFile?.mkdirs()
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(content, Charsets.UTF_8)
        moveReplace(tmp, target)
    }

    private fun moveReplace(src: File, dst: File) {
        try {
            Files.move(src.toPath(), dst.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } catch (_: Exception) {
            Files.move(src.toPath(), dst.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    companion object {
        const val AUTO_PREFIX = "vocabolt-pc-otomatik-"
        private const val SAFETY_PREFIX = "vocabolt-onceki-"
        private const val KEEP_COUNT = 4
        private const val WEEK_MS = 7L * 24 * 60 * 60 * 1000
        private const val CHECK_INTERVAL_MS = 60L * 60 * 1000
        private val STAMP_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss", Locale.US)
        private val AUTO_NAME_REGEX = Regex("vocabolt-pc-otomatik-\\d{4}-\\d{2}-\\d{2}-\\d{6}(?:-\\d+)?\\.json")
        private val SAFETY_NAME_REGEX = Regex("vocabolt-onceki-\\d{4}-\\d{2}-\\d{2}-\\d{6}(?:-\\d+)?\\.json")
    }
}
