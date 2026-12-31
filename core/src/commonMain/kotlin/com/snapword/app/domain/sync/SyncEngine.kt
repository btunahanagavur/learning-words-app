package com.snapword.app.domain.sync

import com.snapword.app.platform.nowMillis
import kotlin.math.abs

data class RemoteFileInfo(
    val id: String,
    val name: String,
    val md5Checksum: String = "",
    val modifiedTime: String = "",
    val size: Long = 0L
)

data class DriveListResult(
    val files: List<RemoteFileInfo>,
    val serverTimeMillis: Long? = null
)

data class ConnectedDeviceInfo(
    val fileId: String,
    val deviceId: String,
    val modifiedTime: String,
    val size: Long,
    val isCurrentDevice: Boolean
)

interface DriveAppDataPort {
    suspend fun listFiles(): DriveListResult
    suspend fun downloadBytes(fileId: String, maxBytes: Long = DEFAULT_MAX_GZIP_BYTES): ByteArray
    suspend fun uploadBytes(
        existingFileId: String?,
        fileName: String,
        contentType: String,
        bytes: ByteArray
    ): RemoteFileInfo
    suspend fun deleteFile(fileId: String)
}

sealed interface SyncOutcome {
    data class Success(
        val deviceCount: Int,
        val localBefore: Int,
        val mergedWords: Int,
        val downloadedFiles: Int,
        val skippedFiles: Int,
        val uploadedBytes: Int,
        val updatedChecksums: Map<String, String>
    ) : SyncOutcome

    data class ClockSkew(val deviceMillis: Long, val serverMillis: Long) : SyncOutcome
    data class UpdateRequired(val foundFormat: Int) : SyncOutcome
    data class NeedsFirstSyncConfirm(
        val localWordCount: Int,
        val remoteWordCount: Int,
        val mergedWordCount: Int,
        val remoteDeviceCount: Int
    ) : SyncOutcome

    data class NeedsLargeDeleteConfirm(
        val localWordCount: Int,
        val deleteCount: Int,
        val remainingCount: Int
    ) : SyncOutcome

    data class Error(val message: String) : SyncOutcome
}

class SyncEngine(
    private val port: DriveAppDataPort,
    private val exportLocalDoc: suspend () -> SyncDocument,
    private val applyMerged: suspend (MergedSyncState) -> Unit,
    private val onBeforeFirstSyncBackup: suspend () -> Unit = {},
    private val clock: () -> Long = { nowMillis() }
) {
    suspend fun sync(
        deviceId: String,
        cachedChecksums: Map<String, String>,
        firstSyncConfirmed: Boolean,
        confirmFirstSync: Boolean = false,
        confirmLargeDelete: Boolean = false,
        forceFullDownload: Boolean = false
    ): SyncOutcome {
        val safeId = sanitizeDeviceId(deviceId)
        val ownName = fileNameFor(safeId)

        val listed = runCatching { port.listFiles() }
            .getOrElse { return SyncOutcome.Error(it.message ?: "Drive dosyaları okunamadı.") }

        val deviceNow = clock()
        val serverNow = listed.serverTimeMillis
        if (serverNow != null && abs(deviceNow - serverNow) > MAX_CLOCK_SKEW_MS) {
            return SyncOutcome.ClockSkew(deviceMillis = deviceNow, serverMillis = serverNow)
        }

        val syncFiles = listed.files.filter { isSyncFileName(it.name) }
        val ownFile = syncFiles.firstOrNull { it.name == ownName }
        val newChecksums = LinkedHashMap<String, String>()
        val remoteDocs = ArrayList<SyncDocument>()
        var downloaded = 0
        var skipped = 0

        for (file in syncFiles) {
            val isOwn = file.name == ownName
            if (isOwn && !forceFullDownload) {
                if (file.md5Checksum.isNotBlank()) newChecksums[file.id] = file.md5Checksum
                continue
            }
            val unchanged = !forceFullDownload &&
                file.md5Checksum.isNotBlank() &&
                cachedChecksums[file.id] == file.md5Checksum
            if (unchanged) {
                newChecksums[file.id] = file.md5Checksum
                skipped++
                continue
            }
            val gzBytes = runCatching { port.downloadBytes(file.id, DEFAULT_MAX_GZIP_BYTES) }
                .getOrElse { return SyncOutcome.Error(it.message ?: "Bulut dosyası indirilemedi.") }
            val jsonText = runCatching {
                GzipCodec.decompress(gzBytes, DEFAULT_MAX_GZIP_BYTES).decodeToString()
            }.getOrElse {
                return SyncOutcome.Error(it.message ?: "Bulut dosyası açılamadı.")
            }
            when (val decoded = SyncPayload.decodeJson(jsonText)) {
                is SyncDecodeResult.UpdateRequired -> return SyncOutcome.UpdateRequired(decoded.foundFormat)
                SyncDecodeResult.Invalid -> return SyncOutcome.Error("Geçersiz eşitleme dosyası: ${file.name}")
                is SyncDecodeResult.Ok -> {
                    remoteDocs += decoded.doc
                    downloaded++
                    if (file.md5Checksum.isNotBlank()) newChecksums[file.id] = file.md5Checksum
                }
            }
        }

        val localDoc = exportLocalDoc()
        val localLiveByKey = localDoc.words
            .map { it.toSyncWord() }
            .associateBy { it.key }
        val localLiveCount = localLiveByKey.values.count { !it.isDeleted }
        val remoteMergedWords = if (remoteDocs.isEmpty()) {
            emptyMap()
        } else {
            SyncMerge.mergeAll(remoteDocs.map { doc -> doc.words.map { it.toSyncWord() } })
        }
        val remoteLiveCount = remoteMergedWords.values.count { !it.isDeleted }
        val merged = SyncPayload.mergeDocuments(localDoc, remoteDocs)
        val mergedLiveCount = merged.words.values.count { !it.isDeleted }

        if (!firstSyncConfirmed && !confirmFirstSync && (localLiveCount > 0 || remoteLiveCount > 0)) {
            return SyncOutcome.NeedsFirstSyncConfirm(
                localWordCount = localLiveCount,
                remoteWordCount = remoteLiveCount,
                mergedWordCount = mergedLiveCount,
                remoteDeviceCount = remoteDocs.size
            )
        }

        val deletedFromLocal = localLiveByKey.entries.count { (k, localWord) ->
            !localWord.isDeleted && merged.words[k]?.isDeleted == true
        }
        if (!confirmLargeDelete && localLiveCount > 0 && deletedFromLocal * 100 > localLiveCount * 30) {
            return SyncOutcome.NeedsLargeDeleteConfirm(
                localWordCount = localLiveCount,
                deleteCount = deletedFromLocal,
                remainingCount = (localLiveCount - deletedFromLocal).coerceAtLeast(0)
            )
        }

        if (!firstSyncConfirmed) {
            runCatching { onBeforeFirstSyncBackup() }
        }

        if (remoteDocs.isNotEmpty()) {
            applyMerged(merged)
        }

        val postMergeDoc = exportLocalDoc().copy(
            deviceId = safeId,
            exportedAt = clock()
        )
        // İçerik son yüklemeden beri aynıysa dosyayı yeniden yükleme, diğer cihaz da boşuna indirmesin
        val contentHash = com.snapword.app.domain.Sha256.hex(
            SyncPayload.encodeJson(postMergeDoc.copy(exportedAt = 0L)).encodeToByteArray()
        )
        if (ownFile != null && cachedChecksums[CONTENT_HASH_KEY] == contentHash) {
            newChecksums[CONTENT_HASH_KEY] = contentHash
            return SyncOutcome.Success(
                deviceCount = (syncFiles.map { extractDeviceId(it.name) } + safeId).distinct().size,
                localBefore = localLiveCount,
                mergedWords = postMergeDoc.words.count { !it.toSyncWord().isDeleted },
                downloadedFiles = downloaded,
                skippedFiles = skipped,
                uploadedBytes = 0,
                updatedChecksums = newChecksums
            )
        }
        val payloadBytes = GzipCodec.compress(SyncPayload.encodeJson(postMergeDoc).encodeToByteArray())
        val uploaded = runCatching {
            port.uploadBytes(
                existingFileId = ownFile?.id,
                fileName = ownName,
                contentType = "application/gzip",
                bytes = payloadBytes
            )
        }.getOrElse {
            return SyncOutcome.Error(it.message ?: "Eşitleme dosyası yüklenemedi.")
        }
        if (uploaded.md5Checksum.isNotBlank()) {
            newChecksums[uploaded.id] = uploaded.md5Checksum
        }
        newChecksums[CONTENT_HASH_KEY] = contentHash

        val deviceIds = syncFiles.mapTo(HashSet()) { extractDeviceId(it.name) }
        deviceIds += safeId

        return SyncOutcome.Success(
            deviceCount = deviceIds.size,
            localBefore = localLiveCount,
            mergedWords = postMergeDoc.words.count { !it.toSyncWord().isDeleted },
            downloadedFiles = downloaded,
            skippedFiles = skipped,
            uploadedBytes = payloadBytes.size,
            updatedChecksums = newChecksums
        )
    }

    suspend fun listConnectedDevices(currentDeviceId: String): List<ConnectedDeviceInfo> {
        val safeId = sanitizeDeviceId(currentDeviceId)
        val listed = port.listFiles()
        return listed.files
            .filter { isSyncFileName(it.name) }
            .map { file ->
                val id = extractDeviceId(file.name)
                ConnectedDeviceInfo(
                    fileId = file.id,
                    deviceId = id,
                    modifiedTime = file.modifiedTime,
                    size = file.size,
                    isCurrentDevice = id == safeId
                )
            }
            .sortedWith(compareByDescending<ConnectedDeviceInfo> { it.isCurrentDevice }.thenByDescending { it.modifiedTime })
    }

    suspend fun deleteAllCloudData(): Int {
        val listed = port.listFiles()
        val syncFiles = listed.files.filter { isSyncFileName(it.name) }
        var deleted = 0
        for (file in syncFiles) {
            port.deleteFile(file.id)
            deleted++
        }
        return deleted
    }

    companion object {
        const val MAX_CLOCK_SKEW_MS: Long = 5L * 60L * 1_000L
        private const val CONTENT_HASH_KEY = "#content"
        const val FILE_PREFIX = "vocabolt-"
        const val FILE_SUFFIX = ".json.gz"

        fun sanitizeDeviceId(raw: String): String {
            val cleaned = raw.trim().filter { it.isLetterOrDigit() || it == '-' || it == '_' }
            return cleaned.take(48).ifEmpty { "device" }
        }

        fun fileNameFor(deviceId: String): String =
            "$FILE_PREFIX${sanitizeDeviceId(deviceId)}$FILE_SUFFIX"

        fun isSyncFileName(name: String): Boolean =
            name.startsWith(FILE_PREFIX) && name.endsWith(FILE_SUFFIX) && name.length > FILE_PREFIX.length + FILE_SUFFIX.length

        fun extractDeviceId(name: String): String =
            name.removePrefix(FILE_PREFIX).removeSuffix(FILE_SUFFIX)
    }
}
