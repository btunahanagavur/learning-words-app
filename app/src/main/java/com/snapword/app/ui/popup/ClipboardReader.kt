package com.snapword.app.ui.popup

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build

data class ClipboardMeta(
    val hasSafeText: Boolean,
    val timestamp: Long = 0L
)

/**
 * Gizlilik dostu pano okuyucu (P1-9, P1-12):
 * - peekMeta() yalnızca primaryClipDescription inceler; Android 12+ panodan yapıştırma uyarısını tetiklemez.
 * - readText() yalnızca kullanıcı dokunduğunda veya Quick Settings Tile açıldığında çalışır.
 */
object ClipboardReader {
    fun peekMeta(context: Context): ClipboardMeta = runCatching {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return@runCatching ClipboardMeta(false)
        val desc = cm.primaryClipDescription ?: return@runCatching ClipboardMeta(false)
        val hasTextMime = desc.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) ||
            desc.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML)
        if (!hasTextMime) return@runCatching ClipboardMeta(false)
        val isSensitive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            desc.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false) == true
        } else {
            false
        }
        val ts = desc.timestamp
        ClipboardMeta(hasSafeText = !isSensitive, timestamp = ts)
    }.getOrDefault(ClipboardMeta(false))

    fun readText(context: Context): String = runCatching {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return@runCatching ""
        val desc = cm.primaryClipDescription
        if (desc != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (desc.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false) == true) {
                return@runCatching ""
            }
        }
        val clip = cm.primaryClip ?: return@runCatching ""
        if (clip.itemCount <= 0) return@runCatching ""
        val item = clip.getItemAt(0)
        // Avoid blocking main thread on remote content:// URIs
        val direct = item.text?.toString()?.trim()
        if (!direct.isNullOrEmpty()) return@runCatching direct
        if (item.uri != null) return@runCatching ""
        item.coerceToText(context)?.toString()?.trim().orEmpty()
    }.getOrDefault("")
}
