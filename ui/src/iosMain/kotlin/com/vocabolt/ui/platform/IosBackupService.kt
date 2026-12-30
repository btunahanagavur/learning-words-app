package com.vocabolt.ui.platform

import com.snapword.app.data.repository.PackRepository
import com.snapword.app.data.repository.WordRepository
import com.snapword.app.domain.BackupManager
import com.snapword.app.domain.PackTextParser
import com.snapword.app.platform.ioDispatcher
import com.snapword.app.platform.nowMillis
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSData
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.writeToFile
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UISceneActivationStateForegroundActive
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.popoverPresentationController
import platform.UniformTypeIdentifiers.UTTypeData
import platform.UniformTypeIdentifiers.UTTypeJSON
import platform.UniformTypeIdentifiers.UTTypePlainText
import platform.darwin.NSObject
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class, kotlin.time.ExperimentalTime::class)
class IosBackupService(
    private val wordRepository: WordRepository,
    private val packRepository: PackRepository,
    private val prefs: IosPrefsStore
) {
    private var activePickerDelegate: NSObject? = null

    private fun backupDirectory(): String {
        val fm = NSFileManager.defaultManager
        val docs = (fm.URLsForDirectory(NSDocumentDirectory, NSUserDomainMask).firstOrNull() as? NSURL)
            ?.path
            ?.removeSuffix("/")
            ?: return ""
        val dir = "$docs/VocaBolt"
        fm.createDirectoryAtPath(dir, withIntermediateDirectories = true, attributes = null, error = null)
        return dir
    }

    suspend fun buildNotebookVocabolt(): String = withContext(ioDispatcher) {
        val words = wordRepository.getAllWordsOnce()
        val reviews = wordRepository.getBackupReviewsOnce()
        val packs = packRepository.exportPacksForBackup()
        BackupManager.exportJson(words = words, reviews = reviews, packs = packs)
    }

    suspend fun maybeRunWeeklyAutoBackup(): Boolean = withContext(ioDispatcher) {
        val now = nowMillis()
        val last = prefs.settings.value.lastAutoBackupAt
        if (last > 0L && now - last < WEEK_MS) return@withContext false
        runAutoBackupNow()
    }

    suspend fun runAutoBackupNow(): Boolean = withContext(ioDispatcher) {
        runCatching {
            val dir = backupDirectory()
            if (dir.isEmpty()) return@runCatching false
            val words = wordRepository.getAllWordsOnce()
            if (words.isEmpty() && packRepository.getPacksOnce().isEmpty()) return@runCatching false
            val content = buildNotebookVocabolt()
            val today = Instant.fromEpochMilliseconds(nowMillis())
                .toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()
            val target = "$dir/$AUTO_PREFIX$today.vocabolt"
            writeUtf8File(target, content)
            pruneOldAutoBackups(dir)
            prefs.setLastAutoBackupAt(nowMillis())
            true
        }.getOrDefault(false)
    }

    suspend fun takeSafetyBackup(tag: String = "guvenlik"): String? = withContext(ioDispatcher) {
        runCatching {
            val dir = backupDirectory()
            if (dir.isEmpty()) return@runCatching null
            val content = buildNotebookVocabolt()
            val target = "$dir/vocabolt-ios-$tag-${nowMillis()}.vocabolt"
            writeUtf8File(target, content)
            target
        }.getOrNull()
    }

    suspend fun readFileBytes(path: String): ByteArray = withContext(ioDispatcher) {
        val data = NSData.dataWithContentsOfFile(path) ?: error("Dosya okunamadı: $path")
        if (data.length > MAX_IMPORT_BYTES.toULong()) {
            error("Dosya izin verilen 20 MB sınırını aşıyor.")
        }
        val len = data.length.toInt()
        if (len == 0) return@withContext ByteArray(0)
        val out = ByteArray(len)
        out.usePinned { pinned ->
            memcpy(pinned.addressOf(0), data.bytes, data.length)
        }
        out
    }

    suspend fun readFileDecoded(path: String): String = withContext(ioDispatcher) {
        PackTextParser.decodePackBytes(readFileBytes(path))
    }

    suspend fun shareTextAsFile(fileName: String, content: String): Boolean {
        val path = withContext(ioDispatcher) {
            val dir = backupDirectory()
            if (dir.isEmpty()) return@withContext null
            val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val target = "$dir/$safeName"
            writeUtf8File(target, content)
            target
        } ?: return false
        withContext(Dispatchers.Main) {
            presentShareSheet(path)
        }
        return true
    }

    private fun presentShareSheet(filePath: String) {
        val vc = topViewController() ?: return
        val fileUrl = NSURL.fileURLWithPath(filePath)
        val activity = UIActivityViewController(activityItems = listOf(fileUrl), applicationActivities = null)
        activity.popoverPresentationController?.apply {
            sourceView = vc.view
            val w = vc.view.bounds.useContents { size.width }
            val h = vc.view.bounds.useContents { size.height }
            sourceRect = CGRectMake(w / 2.0, h / 2.0, 1.0, 1.0)
            permittedArrowDirections = 0uL
        }
        vc.presentViewController(activity, animated = true, completion = null)
    }

    fun pickDocument(onPicked: (fileName: String, bytes: ByteArray) -> Unit, onError: (String) -> Unit) {
        NSOperationQueue.mainQueue.addOperationWithBlock {
            val vc = topViewController() ?: run {
                onError("Dosya seçici açılamadı.")
                return@addOperationWithBlock
            }
            val delegate = object : NSObject(), UIDocumentPickerDelegateProtocol {
                override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
                    val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL
                    activePickerDelegate = null
                    if (url == null) return
                    val scoped = url.startAccessingSecurityScopedResource()
                    try {
                        val path = url.path ?: return
                        val data = NSData.dataWithContentsOfFile(path) ?: run {
                            onError("Dosya okunamadı.")
                            return
                        }
                        if (data.length > MAX_IMPORT_BYTES.toULong()) {
                            onError("Dosya izin verilen 20 MB sınırını aşıyor.")
                            return
                        }
                        val len = data.length.toInt()
                        val bytes = ByteArray(len)
                        if (len > 0) {
                            bytes.usePinned { pinned ->
                                memcpy(pinned.addressOf(0), data.bytes, data.length)
                            }
                        }
                        onPicked(url.lastPathComponent ?: "liste.txt", bytes)
                    } finally {
                        if (scoped) url.stopAccessingSecurityScopedResource()
                    }
                }

                override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
                    activePickerDelegate = null
                }
            }
            activePickerDelegate = delegate
            val picker = UIDocumentPickerViewController(
                forOpeningContentTypes = listOf(UTTypeJSON, UTTypePlainText, UTTypeData),
                asCopy = true
            )
            picker.delegate = delegate
            vc.presentViewController(picker, animated = true, completion = null)
        }
    }

    private fun topViewController(): UIViewController? {
        val app = UIApplication.sharedApplication
        val scenes = app.connectedScenes.filterIsInstance<UIWindowScene>()
        val activeScene = scenes.firstOrNull { it.activationState == UISceneActivationStateForegroundActive }
            ?: scenes.firstOrNull()
        val sceneKeyWindow = activeScene?.windows
            ?.filterIsInstance<UIWindow>()
            ?.firstOrNull { it.isKeyWindow() }
            ?: activeScene?.windows?.filterIsInstance<UIWindow>()?.firstOrNull()
        val root = (sceneKeyWindow ?: app.keyWindow)?.rootViewController ?: return null
        var current = root
        while (current.presentedViewController != null) {
            current = current.presentedViewController!!
        }
        return current
    }

    private fun writeUtf8File(path: String, content: String) {
        val bytes = content.encodeToByteArray()
        val data = if (bytes.isEmpty()) {
            NSData()
        } else {
            bytes.usePinned { pinned ->
                NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong())
            }
        }
        data.writeToFile(path, atomically = true)
    }

    private fun pruneOldAutoBackups(dir: String) {
        val fm = NSFileManager.defaultManager
        val names = (fm.contentsOfDirectoryAtPath(dir, error = null) as? List<*>)
            ?.filterIsInstance<String>()
            ?.filter { it.startsWith(AUTO_PREFIX) && it.endsWith(".vocabolt") }
            ?.sortedDescending()
            .orEmpty()
        names.drop(4).forEach { oldName ->
            fm.removeItemAtPath("$dir/$oldName", error = null)
        }
    }

    companion object {
        private const val WEEK_MS = 7L * 24 * 60 * 60 * 1000
        private const val AUTO_PREFIX = "vocabolt-ios-otomatik-"
        private const val MAX_IMPORT_BYTES = 20L * 1024L * 1024L
    }
}
