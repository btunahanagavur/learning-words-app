package com.snapword.app.data.local

import android.content.Context
import com.snapword.app.data.repository.PackRepository
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.BackupManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Defter geri yüklemeden / taşımadan önce Android'de doğrulanmış güvenlik yedeği alır (son 4 dosya).
 */
object AndroidSafetyBackup {
    private const val KEEP_COUNT = 4

    suspend fun createIfNonEmpty(
        context: Context,
        repository: WordRepository,
        packRepository: PackRepository
    ): File? = withContext(Dispatchers.IO) {
        val words = repository.getAllWordsOnce()
        val packs = packRepository.exportPacksForBackup()
        if (words.isEmpty() && packs.isEmpty()) return@withContext null
        val reviews = repository.getBackupReviewsOnce()
        val payload = BackupManager.exportJson(words = words, reviews = reviews, packs = packs)
        val dir = File(context.filesDir, "safety-backups").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyy-MM-dd-HHmmss", Locale.US).format(Date())
        val target = File(dir, "vocabolt-safety-$stamp.vocabolt")
        val tmp = File(dir, "${target.name}.tmp")
        tmp.writeText(payload, Charsets.UTF_8)
        val verified = BackupManager.parseBackup(tmp.readText(Charsets.UTF_8)).words.size
        if (verified != words.size) {
            tmp.delete()
            return@withContext null
        }
        tmp.renameTo(target)
        dir.listFiles { f -> f.isFile && f.name.startsWith("vocabolt-safety-") && f.name.endsWith(".vocabolt") }
            ?.sortedByDescending { it.name }
            ?.drop(KEEP_COUNT)
            ?.forEach { it.delete() }
        target
    }
}
